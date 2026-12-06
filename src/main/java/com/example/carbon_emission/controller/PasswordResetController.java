package com.example.carbon_emission.controller;

import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.UserRepository;
import com.example.carbon_emission.dto.OtpService;
import com.example.carbon_emission.dto.EmailService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:5173")
public class PasswordResetController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final EmailService emailService;

    public PasswordResetController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            OtpService otpService,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.emailService = emailService;
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");

        if (email == null || email.isBlank()) {

            return error("Please enter your email ID.");
        }

        User user = userRepository
                .findByEmailIgnoreCase(email.trim())
                .orElse(null);

        if (user == null) {

            return error("Email ID is not registered.");
        }

        if (!user.isActive()) {

            return error("Your account is inactive.");
        }

        if (user.isMustChangePassword()) {

            return error(
                    "Please contact your organization head "
                    + "to resend your temporary password."
            );
        }

        String otp;

        try {

            otp = otpService.generateOtp(user.getEmail());

        } catch (RuntimeException e) {

            return error(e.getMessage());
        }

        try {

            emailService.sendOtp(
                    user.getEmail(),
                    user.getName(),
                    otp
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Verification code sent to your email."
                    )
            );

        } catch (Exception e) {

            otpService.removeOtp(user.getEmail(), otp);

            return ResponseEntity.status(503).body(
                    Map.of(
                            "message",
                            "Unable to send verification email. "
                            + "Please try again."
                    )
            );
        }
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");
        String otp = request.get("otp");

        if (email == null || email.isBlank()
                || otp == null
                || !otp.matches("[0-9]{6}")) {

            return error(
                    "Please enter a valid 6-digit OTP."
            );
        }

        User user = userRepository
                .findByEmailIgnoreCase(email.trim())
                .orElse(null);

        if (user == null
                || !user.isActive()
                || user.isMustChangePassword()) {

            return error(
                    "Password recovery is unavailable "
                    + "for this account."
            );
        }

        try {

            String resetToken = otpService.verifyOtp(
                    user.getEmail(), otp
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "OTP verified successfully.",
                            "resetToken",
                            resetToken
                    )
            );

        } catch (RuntimeException e) {

            return error(e.getMessage());
        }
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");
        String resetToken = request.get("resetToken");
        String newPassword = request.get("newPassword");
        String confirmPassword = request.get("confirmPassword");

        if (email == null || email.isBlank()
                || resetToken == null
                || resetToken.isBlank()) {

            return error(
                    "Please complete OTP verification first."
            );
        }

        if (newPassword == null
                || newPassword.length() < 6) {

            return error(
                    "Password must contain at least 6 characters."
            );
        }

        if (!newPassword.equals(confirmPassword)) {

            return error("Passwords do not match.");
        }

        if (newPassword.getBytes(
                StandardCharsets.UTF_8).length > 72) {

            return error("Password is too long.");
        }

        User user = userRepository
                .findByEmailIgnoreCase(email.trim())
                .orElse(null);

        if (user == null) {

            return error("Email ID is not registered.");
        }

        if (!user.isActive()) {

            return error("Your account is inactive.");
        }

        if (user.isMustChangePassword()) {

            return error(
                    "Please contact your organization head "
                    + "to resend your temporary password."
            );
        }

        if (!otpService.consumeResetToken(
                user.getEmail(), resetToken)) {

            return error(
                    "Verification expired or invalid. "
                    + "Please restart password recovery."
            );
        }

        user.setPassword(
                passwordEncoder.encode(newPassword)
        );

        userRepository.save(user);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Password reset successfully. "
                        + "Please sign in."
                )
        );
    }

    private ResponseEntity<?> error(String message) {

        return ResponseEntity.badRequest()
                .body(Map.of("message", message));
    }
}