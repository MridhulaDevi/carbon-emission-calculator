package com.example.carbon_emission.service;

import com.example.carbon_emission.dto.OrganizationRegisterRequest;
import com.example.carbon_emission.entity.Organization;
import com.example.carbon_emission.entity.User;
import com.example.carbon_emission.repository.OrganizationRepository;
import com.example.carbon_emission.repository.UserRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class OrganizationApplicationService {

    private final JdbcTemplate jdbc;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrganizationEmailService organizationEmailService;
    private final EmailAfterCommitService emailAfterCommitService;
    private final NotificationEventService notificationEventService;

    public OrganizationApplicationService(
            JdbcTemplate jdbc,
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            OrganizationEmailService organizationEmailService,
            EmailAfterCommitService emailAfterCommitService,
            NotificationEventService notificationEventService) {

        this.jdbc = jdbc;
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.organizationEmailService = organizationEmailService;
        this.emailAfterCommitService = emailAfterCommitService;
        this.notificationEventService = notificationEventService;
    }

    @Transactional
    public void submitApplication(
            OrganizationRegisterRequest request,
            String documentType,
            MultipartFile document) {

        String email = request.email()
                .trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)
                || organizationRepository.existsByEmailIgnoreCase(email)) {

            throw new IllegalArgumentException(
                    "Email is already registered");
        }

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Password is too long");
        }

        if (documentType == null
                || documentType.isBlank()
                || documentType.length() > 100) {

            throw new IllegalArgumentException(
                    "Select a valid legal document type");
        }

        if (document == null || document.isEmpty()) {

            throw new IllegalArgumentException(
                    "Legal document is required");
        }

        if (document.getSize() > 5 * 1024 * 1024) {

            throw new IllegalArgumentException(
                    "Document must not exceed 5 MB");
        }

        byte[] data;

        try {

            data = document.getBytes();

        } catch (IOException e) {

            throw new IllegalArgumentException(
                    "Unable to read uploaded document");
        }

        String contentType = detectContentType(data);

        String fileName = document.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {

            fileName = "organization-proof";
        }

        fileName = fileName.replace('\\', '/');

        fileName = fileName.substring(
                fileName.lastIndexOf('/') + 1);

        fileName = fileName.replaceAll(
                "[^a-zA-Z0-9._-]", "_");

        if (fileName.length() > 200) {

            fileName = fileName.substring(0, 200);
        }

        String extension = switch (contentType) {

            case "application/pdf" -> ".pdf";

            case "image/png" -> ".png";

            default -> ".jpg";
        };

        if (!fileName.toLowerCase(Locale.ROOT)
                .endsWith(extension)) {

            fileName = fileName + extension;
        }

        int inserted = jdbc.update("""
                INSERT INTO organization_applications
                (
                    organization_name,
                    industry,
                    head_name,
                    email,
                    contact_number,
                    password_hash,
                    document_type,
                    document_name,
                    document_content_type,
                    document_data,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')
                ON CONFLICT (email) DO NOTHING
                """,

                request.organizationName().trim(),
                request.industry().trim(),
                request.headName().trim(),
                email,
                request.contactNumber(),
                passwordEncoder.encode(request.password()),
                documentType.trim(),
                fileName,
                contentType,
                data
        );

        if (inserted == 0) {

            throw new IllegalArgumentException(
                    "An application already exists for this email. "
                    + "Please contact the administrator.");
        }

        notificationEventService.organizationRequested(
                email,
                request.organizationName().trim(),
                request.headName().trim()
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getApplications() {

        return jdbc.queryForList("""
                SELECT
                    id,
                    organization_name AS "organizationName",
                    industry,
                    head_name AS "headName",
                    email,
                    contact_number AS "contactNumber",
                    document_type AS "documentType",
                    document_name AS "documentName",
                    document_content_type AS "documentContentType",
                    status,
                    rejection_reason AS "rejectionReason",
                    submitted_at AS "submittedAt",
                    reviewed_at AS "reviewedAt",
                    reviewed_by AS "reviewedBy",
                    organization_id AS "organizationId"
                FROM organization_applications
                ORDER BY
                    CASE WHEN status = 'PENDING'
                         THEN 0 ELSE 1 END,
                    submitted_at DESC
                """);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDocument(Long id) {

        return jdbc.queryForList("""
                SELECT document_name,
                       document_content_type,
                       document_data
                FROM organization_applications
                WHERE id = ?
                """, id)

                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Document not found"));
    }

    @Transactional
    public void approveApplication(
            Long id,
            String adminEmail) {

        Map<String, Object> application =
                getPendingApplication(id);

        String email =
                (String) application.get("email");

        String headName =
                (String) application.get("head_name");

        String organizationName =
                (String) application.get("organization_name");

        if (userRepository.existsByEmailIgnoreCase(email)
                || organizationRepository.existsByEmailIgnoreCase(email)) {

            throw new IllegalArgumentException(
                    "Email is already associated with an account");
        }

        Organization organization = new Organization();

        organization.setName(organizationName);

        organization.setIndustry(
                (String) application.get("industry"));

        organization.setEmail(email);

        organization.setContactNumber(
                (String) application.get("contact_number"));

        organization = organizationRepository
                .saveAndFlush(organization);

        User head = new User();

        head.setName(headName);
        head.setEmail(email);

        head.setPassword(
                (String) application.get("password_hash"));

        head.setRole("ORG_HEAD");
        head.setOrganization(organization);
        head.setActive(true);
        head.setMustChangePassword(false);

        userRepository.saveAndFlush(head);

        jdbc.update("""
                UPDATE organization_applications
                SET status = 'APPROVED',
                    organization_id = ?,
                    reviewed_at = CURRENT_TIMESTAMP,
                    reviewed_by = ?,
                    password_hash = NULL,
                    rejection_reason = NULL
                WHERE id = ?
                """,

                organization.getId(),
                adminEmail,
                id
        );

        notificationEventService.organizationApproved(
                id,
                head,
                organizationName
        );

        emailAfterCommitService.send(() ->

                organizationEmailService.sendOrganizationApproval(
                        email,
                        headName,
                        organizationName
                )
        );
    }

    @Transactional
    public void rejectApplication(
            Long id,
            String reason,
            String adminEmail) {

        if (reason == null || reason.isBlank()
                || reason.length() > 1000) {

            throw new IllegalArgumentException(
                    "Enter a valid rejection reason");
        }

        Map<String, Object> application =
                getPendingApplication(id);

        String email =
                (String) application.get("email");

        String headName =
                (String) application.get("head_name");

        String organizationName =
                (String) application.get("organization_name");

        String rejectionReason = reason.trim();

        jdbc.update("""
                UPDATE organization_applications
                SET status = 'REJECTED',
                    rejection_reason = ?,
                    reviewed_at = CURRENT_TIMESTAMP,
                    reviewed_by = ?,
                    password_hash = NULL
                WHERE id = ?
                """,

                rejectionReason,
                adminEmail,
                id
        );

        notificationEventService.organizationRejected(
                id,
                organizationName
        );

        emailAfterCommitService.send(() ->

                organizationEmailService.sendOrganizationRejection(
                        email,
                        headName,
                        organizationName,
                        rejectionReason
                )
        );
    }

    private Map<String, Object> getPendingApplication(Long id) {

        Map<String, Object> application =
                jdbc.queryForList("""
                        SELECT *
                        FROM organization_applications
                        WHERE id = ?
                        FOR UPDATE
                        """, id)

                        .stream()
                        .findFirst()
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Application not found"));

        if (!"PENDING".equals(application.get("status"))) {

            throw new IllegalArgumentException(
                    "Application has already been reviewed");
        }

        return application;
    }

    @Transactional(readOnly = true)
    public String getApplicationStatus(String email) {

        return jdbc.queryForList("""
                SELECT status
                FROM organization_applications
                WHERE LOWER(email) = LOWER(?)
                """, email)

                .stream()
                .findFirst()
                .map(row -> (String) row.get("status"))
                .orElse(null);
    }

    private String detectContentType(byte[] data) {

        if (data.length >= 5
                && data[0] == '%'
                && data[1] == 'P'
                && data[2] == 'D'
                && data[3] == 'F'
                && data[4] == '-') {

            return "application/pdf";
        }

        if (data.length >= 8
                && (data[0] & 255) == 137
                && data[1] == 'P'
                && data[2] == 'N'
                && data[3] == 'G'
                && data[4] == 13
                && data[5] == 10
                && data[6] == 26
                && data[7] == 10) {

            return "image/png";
        }

        if (data.length >= 3
                && (data[0] & 255) == 255
                && (data[1] & 255) == 216
                && (data[2] & 255) == 255) {

            return "image/jpeg";
        }

        throw new IllegalArgumentException(
                "Only valid PDF, JPG and PNG documents are accepted");
    }
}