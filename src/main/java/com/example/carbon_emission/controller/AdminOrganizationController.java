package com.example.carbon_emission.controller;

import com.example.carbon_emission.service.OrganizationApplicationService;
import com.example.carbon_emission.service.AdminOrganizationService;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/organizations")
public class AdminOrganizationController {

    private final OrganizationApplicationService applicationService;
    private final AdminOrganizationService adminService;

    public AdminOrganizationController(
            OrganizationApplicationService applicationService,
            AdminOrganizationService adminService) {

        this.applicationService = applicationService;
        this.adminService = adminService;
    }

    @GetMapping("/applications")
    public ResponseEntity<?> getApplications() {

        return ResponseEntity.ok(
                applicationService.getApplications());
    }

    @GetMapping("/applications/{id}/document")
    public ResponseEntity<?> getDocument(
            @PathVariable Long id) {

        try {

            Map<String, Object> document =
                    applicationService.getDocument(id);

            byte[] data =
                    (byte[]) document.get("document_data");

            String fileName =
                    (String) document.get("document_name");

            String contentType =
                    (String) document.get("document_content_type");

            return ResponseEntity.ok()
                    .contentType(
                            MediaType.parseMediaType(contentType))
                    .contentLength(data.length)
                    .cacheControl(CacheControl.noStore())
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.inline()
                                    .filename(fileName)
                                    .build()
                                    .toString()
                    )
                    .header("X-Content-Type-Options", "nosniff")
                    .header("Content-Security-Policy",
                            "sandbox; default-src 'none'")
                    .body(data);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.notFound().build();
        }
    }

    @PatchMapping("/applications/{id}/approve")
    public ResponseEntity<?> approveApplication(
            @PathVariable Long id,
            Principal principal) {

        try {

            applicationService.approveApplication(
                    id,
                    principal.getName()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Organization approved successfully. "
                            + "Organization login is now enabled."
                    )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage()));
        }
    }

    @PatchMapping("/applications/{id}/reject")
    public ResponseEntity<?> rejectApplication(
            @PathVariable Long id,
            @RequestBody Map<String, String> request,
            Principal principal) {

        try {

            applicationService.rejectApplication(
                    id,
                    request.get("reason"),
                    principal.getName()
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Organization application rejected"
                    )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/analytics")
    public ResponseEntity<?> getAnalytics(
            @RequestParam(required = false) String month) {

        try {

            return ResponseEntity.ok(
                    adminService.getAnalytics(month));

        } catch (java.time.DateTimeException e) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", "Invalid month"));
        }
    }
}