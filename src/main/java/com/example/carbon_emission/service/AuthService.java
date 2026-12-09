package com.example.carbon_emission.service;

import com.example.carbon_emission.dto.LoginRequest;
import com.example.carbon_emission.dto.RegisterRequest;
import com.example.carbon_emission.dto.ChangePasswordRequest;
import com.example.carbon_emission.dto.EmailService;

import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.UserRepository;
import com.example.carbon_emission.security.JwtUtil;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final OrganizationApplicationService applicationService;
    private final EmailService emailService;
    private final EmailAfterCommitService emailAfterCommitService;
    private final NotificationEventService notificationEventService;

    @Value("${google.client.id}")
    private String googleClientId;

    public AuthService(
            UserRepository userRepository,
            JwtUtil jwtUtil,
            OrganizationApplicationService applicationService,
            EmailService emailService,
            EmailAfterCommitService emailAfterCommitService,
            NotificationEventService notificationEventService) {

        this.userRepository = userRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
        this.jwtUtil = jwtUtil;
        this.applicationService = applicationService;
        this.emailService = emailService;
        this.emailAfterCommitService = emailAfterCommitService;
        this.notificationEventService = notificationEventService;
    }

    @Transactional
    public User register(RegisterRequest request) {

        String email = request.getEmail()
                .trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {

            throw new RuntimeException(
                    "Email already registered");
        }

        checkApplication(email);

        validatePasswordLength(request.getPassword());

        User user = new User();

        user.setName(request.getName());
        user.setEmail(email);

        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        user.setGender(request.getGender());
        user.setAge(request.getAge());
        user.setRole("USER");
        user.setActive(true);
        user.setMustChangePassword(false);

        User savedUser = userRepository.saveAndFlush(user);

        sendWelcomeNotification(savedUser);

        return savedUser;
    }

    @Transactional(readOnly = true)
    public String login(LoginRequest request) {

        String email = request.getEmail()
                .trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElse(null);

        if (user == null) {

            throw new RuntimeException(
                    "Invalid email or password. "
                    + "Organization applicants must wait "
                    + "for administrator approval."
            );
        }

        validatePasswordLength(request.getPassword());

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new RuntimeException(
                    "Invalid email or password");
        }

        if (!user.isActive()) {

            throw new RuntimeException(
                    "Your account has been deactivated");
        }

        String loginType = request.getLoginType();

        if (loginType == null || loginType.isBlank()) {
            loginType = "individual";
        }

        String role = user.getRole();

        boolean organizationRole =
                "ORG_HEAD".equals(role)
                || "EMPLOYEE".equals(role);

        boolean individualRole =
                "USER".equals(role)
                || "ADMIN".equals(role);

        if ("organization".equalsIgnoreCase(loginType)) {

            if (!organizationRole) {

                throw new RuntimeException(
                        "Please select Individual login");
            }

            if (user.getOrganization() == null) {

                throw new RuntimeException(
                        "Organization account is not configured");
            }

        } else if ("individual".equalsIgnoreCase(loginType)) {

            if (!individualRole) {

                throw new RuntimeException(
                        "Please select Organization login");
            }

        } else {

            throw new RuntimeException(
                    "Invalid login type");
        }

        if (user.isMustChangePassword()) {

            if (user.getTemporaryPasswordExpiry() == null
                    || !user.getTemporaryPasswordExpiry()
                    .isAfter(LocalDateTime.now())) {

                throw new RuntimeException(
                        "Temporary password expired. "
                        + "Please contact your organization head "
                        + "for a new invitation."
                );
            }

            return jwtUtil.generateToken(
                    user.getEmail(),
                    "PASSWORD_CHANGE_REQUIRED"
            );
        }

        return jwtUtil.generateToken(
                user.getEmail(),
                user.getRole()
        );
    }

    @Transactional
    public void changeTemporaryPassword(
            String email,
            ChangePasswordRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!user.isActive()) {

            throw new RuntimeException(
                    "Account is inactive");
        }

        if (!user.isMustChangePassword()) {

            throw new RuntimeException(
                    "Temporary password change is not required");
        }

        if (user.getTemporaryPasswordExpiry() == null
                || !user.getTemporaryPasswordExpiry()
                .isAfter(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Temporary password has expired");
        }

        validatePasswordLength(request.currentPassword());
        validatePasswordLength(request.newPassword());

        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPassword())) {

            throw new RuntimeException(
                    "Current password is incorrect");
        }

        if (!request.newPassword().equals(
                request.confirmPassword())) {

            throw new RuntimeException(
                    "Passwords do not match");
        }

        if (request.newPassword().length() < 8) {

            throw new RuntimeException(
                    "Password must contain at least 8 characters");
        }

        if (passwordEncoder.matches(
                request.newPassword(),
                user.getPassword())) {

            throw new RuntimeException(
                    "New password must be different "
                    + "from the temporary password"
            );
        }

        user.setPassword(
                passwordEncoder.encode(request.newPassword())
        );

        user.setMustChangePassword(false);
        user.setTemporaryPasswordExpiry(null);

        userRepository.saveAndFlush(user);

        if ("EMPLOYEE".equals(user.getRole())) {

            notificationEventService.employeeActivated(user);
        }
    }

    @Transactional
    public String googleLogin(String credential) {

        if (credential == null || credential.isBlank()) {

            throw new RuntimeException(
                    "Google credential is required");
        }

        GoogleIdToken idToken;

        try {

            GoogleIdTokenVerifier verifier =
                    new GoogleIdTokenVerifier.Builder(
                            new NetHttpTransport(),
                            GsonFactory.getDefaultInstance()
                    )
                    .setAudience(
                            Collections.singletonList(
                                    googleClientId.trim()
                            )
                    )
                    .build();

            idToken = verifier.verify(credential.trim());

        } catch (Exception e) {

            throw new RuntimeException(
                    "Unable to verify Google credentials");
        }

        if (idToken == null) {

            throw new RuntimeException(
                    "Invalid Google credential");
        }

        GoogleIdToken.Payload payload = idToken.getPayload();

        if (!Boolean.TRUE.equals(payload.getEmailVerified())) {

            throw new RuntimeException(
                    "Google email is not verified");
        }

        String email = payload.getEmail();

        if (email == null || email.isBlank()) {

            throw new RuntimeException(
                    "Google email is unavailable");
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        String name = (String) payload.get("name");
        String hostedDomain = (String) payload.get("hd");

        if (!email.endsWith("@gmail.com")
                && (hostedDomain == null
                || hostedDomain.isBlank())) {

            throw new RuntimeException(
                    "Please use a Gmail or Google Workspace account");
        }

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElse(null);

        if (user == null) {

            checkApplication(email);

            user = new User();

            user.setName(
                    name != null && !name.isBlank()
                            ? name
                            : email.split("@")[0]
            );

            user.setEmail(email);

            user.setPassword(
                    passwordEncoder.encode(
                            UUID.randomUUID().toString()
                    )
            );

            user.setGender(null);
            user.setAge(null);
            user.setRole("USER");
            user.setActive(true);
            user.setMustChangePassword(false);

            user = userRepository.saveAndFlush(user);

            sendWelcomeNotification(user);
        }

        if (!user.isActive()) {

            throw new RuntimeException(
                    "Your account has been deactivated");
        }

        if (user.isMustChangePassword()) {

            throw new RuntimeException(
                    "Please sign in using your temporary password");
        }

        if (!"USER".equals(user.getRole())) {

            throw new RuntimeException(
                    "Please use your existing login method");
        }

        return jwtUtil.generateToken(
                user.getEmail(),
                user.getRole()
        );
    }

    private void sendWelcomeNotification(User user) {

        if (!"USER".equals(user.getRole())) {
            return;
        }

        notificationEventService.userRegistered(user);

        String email = user.getEmail();
        String name = user.getName();

        emailAfterCommitService.send(() ->
                emailService.sendWelcomeEmail(email, name)
        );
    }

    private void checkApplication(String email) {

        String status =
                applicationService.getApplicationStatus(email);

        if ("PENDING".equals(status)
                || "REJECTED".equals(status)) {

            throw new RuntimeException(
                    "This email is associated with an organization "
                    + "application. Please contact the administrator."
            );
        }
    }

    private void validatePasswordLength(String password) {

        if (password == null
                || password.getBytes(
                        StandardCharsets.UTF_8).length > 72) {

            throw new RuntimeException(
                    "Invalid password length");
        }
    }
}