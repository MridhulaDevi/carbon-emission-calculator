package com.example.carbon_emission.service;

import com.example.carbon_emission.dto.OrganizationRegisterRequest;
import com.example.carbon_emission.dto.EmployeeRequest;
import com.example.carbon_emission.entity.Organization;
import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.OrganizationRepository;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrganizationEmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    public OrganizationService(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            OrganizationEmailService emailService) {

        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public void registerOrganization(
            OrganizationRegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException(
                    "Email is already registered"
            );
        }

        if (organizationRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException(
                    "Organization is already registered"
            );
        }

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new RuntimeException("Password is too long");
        }

        Organization organization = new Organization();

        organization.setName(request.organizationName().trim());
        organization.setIndustry(request.industry().trim());
        organization.setEmail(email);
        organization.setContactNumber(request.contactNumber());

        organization = organizationRepository.save(organization);

        User head = new User();

        head.setName(request.headName().trim());
        head.setEmail(email);

        head.setPassword(
                passwordEncoder.encode(request.password())
        );

        head.setRole("ORG_HEAD");
        head.setOrganization(organization);
        head.setActive(true);
        head.setMustChangePassword(false);

        userRepository.save(head);
    }

    @Transactional(readOnly = true)
    public Organization getOrganization(String email) {

        User head = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!"ORG_HEAD".equals(head.getRole())
                || !head.isActive()
                || head.isMustChangePassword()
                || head.getOrganization() == null) {

            throw new RuntimeException("Access denied");
        }

        return head.getOrganization();
    }

    @Transactional
    public User addEmployee(
            String headEmail,
            EmployeeRequest request) {

        Organization organization = getOrganization(headEmail);

        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new RuntimeException(
                    "Email is already registered"
            );
        }

        String employeeCode = request.employeeCode().trim();

        if (userRepository.existsByOrganization_IdAndEmployeeCode(
                organization.getId(), employeeCode)) {

            throw new RuntimeException(
                    "Employee ID already exists"
            );
        }

        String temporaryPassword = generateTemporaryPassword();

        User employee = new User();

        employee.setName(request.name().trim());
        employee.setEmail(email);

        employee.setPassword(
                passwordEncoder.encode(temporaryPassword)
        );

        employee.setRole("EMPLOYEE");
        employee.setOrganization(organization);
        employee.setEmployeeCode(employeeCode);
        employee.setDepartment(request.department().trim());
        employee.setDesignation(request.designation().trim());
        employee.setGender(request.gender());
        employee.setAge(request.age());

        employee.setActive(true);
        employee.setMustChangePassword(true);

        employee.setTemporaryPasswordExpiry(
                LocalDateTime.now().plusHours(24)
        );

        employee = userRepository.saveAndFlush(employee);

        emailService.sendEmployeeInvitation(
                employee.getEmail(),
                employee.getName(),
                organization.getName(),
                temporaryPassword
        );

        return employee;
    }

    @Transactional(readOnly = true)
    public List<User> getEmployees(String headEmail) {

        Organization organization = getOrganization(headEmail);

        return userRepository.findByOrganization_IdAndRole(
                organization.getId(),
                "EMPLOYEE"
        );
    }

    @Transactional
    public User updateEmployee(
            String headEmail,
            Long employeeId,
            EmployeeRequest request) {

        Organization organization = getOrganization(headEmail);

        User employee = userRepository
                .findByIdAndOrganization_IdAndRole(
                        employeeId,
                        organization.getId(),
                        "EMPLOYEE"
                )
                .orElseThrow(() ->
                        new RuntimeException("Employee not found"));

        if (!employee.getEmail().equalsIgnoreCase(
                request.email().trim())) {

            throw new RuntimeException(
                    "Employee login email cannot be changed here"
            );
        }

        String employeeCode = request.employeeCode().trim();

        if (!employeeCode.equals(employee.getEmployeeCode())
                && userRepository
                .existsByOrganization_IdAndEmployeeCode(
                        organization.getId(), employeeCode)) {

            throw new RuntimeException(
                    "Employee ID already exists"
            );
        }

        employee.setName(request.name().trim());
        employee.setEmployeeCode(employeeCode);
        employee.setDepartment(request.department().trim());
        employee.setDesignation(request.designation().trim());
        employee.setGender(request.gender());
        employee.setAge(request.age());

        return userRepository.save(employee);
    }

    @Transactional
    public void deactivateEmployee(
            String headEmail,
            Long employeeId) {

        Organization organization = getOrganization(headEmail);

        User employee = userRepository
                .findByIdAndOrganization_IdAndRole(
                        employeeId,
                        organization.getId(),
                        "EMPLOYEE"
                )
                .orElseThrow(() ->
                        new RuntimeException("Employee not found"));

        employee.setActive(false);

        userRepository.save(employee);
    }

    @Transactional
    public void resendInvitation(
            String headEmail,
            Long employeeId) {

        Organization organization = getOrganization(headEmail);

        User employee = userRepository
                .findByIdAndOrganization_IdAndRole(
                        employeeId,
                        organization.getId(),
                        "EMPLOYEE"
                )
                .orElseThrow(() ->
                        new RuntimeException("Employee not found"));

        if (!employee.isActive()) {
            throw new RuntimeException(
                    "Employee account is inactive"
            );
        }

        if (!employee.isMustChangePassword()) {
            throw new RuntimeException(
                    "Employee has already activated their account"
            );
        }

        String temporaryPassword = generateTemporaryPassword();

        employee.setPassword(
                passwordEncoder.encode(temporaryPassword)
        );

        employee.setTemporaryPasswordExpiry(
                LocalDateTime.now().plusHours(24)
        );

        userRepository.saveAndFlush(employee);

        emailService.sendEmployeeInvitation(
                employee.getEmail(),
                employee.getName(),
                organization.getName(),
                temporaryPassword
        );
    }

    private String generateTemporaryPassword() {

        byte[] bytes = new byte[18];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }
}