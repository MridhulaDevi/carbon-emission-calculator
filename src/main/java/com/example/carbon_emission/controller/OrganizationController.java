package com.example.carbon_emission.controller;

import com.example.carbon_emission.dto.EmployeeRequest;
import com.example.carbon_emission.entity.Organization;
import com.example.carbon_emission.service.OrganizationService;
import com.example.carbon_emission.service.OrganizationDashboardService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/organization")
@CrossOrigin(origins = "http://localhost:5173")
public class OrganizationController {

    private final OrganizationService organizationService;
    private final OrganizationDashboardService dashboardService;

    public OrganizationController(
            OrganizationService organizationService,
            OrganizationDashboardService dashboardService) {

        this.organizationService = organizationService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(
            Principal principal) {

        try {

            Organization organization =
                    organizationService.getOrganization(
                            principal.getName()
                    );

            return ResponseEntity.ok(organization);

        } catch (RuntimeException e) {

            return error("Unable to load organization profile");
        }
    }

    @PostMapping("/employees")
    public ResponseEntity<?> addEmployee(
            Principal principal,
            @Valid @RequestBody EmployeeRequest request) {

        try {

            organizationService.addEmployee(
                    principal.getName(),
                    request
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Employee added successfully. "
                            + "Temporary password sent by email."
                    )
            );

        } catch (org.springframework.mail.MailException e) {

            return ResponseEntity.status(503).body(
                    Map.of(
                            "message",
                            "Unable to send invitation email. "
                            + "Please try again."
                    )
            );

        } catch (RuntimeException e) {

            return error(
                    "Unable to add employee. "
                    + "Check email, employee ID and details."
            );
        }
    }

    @GetMapping("/employees")
    public ResponseEntity<?> getEmployees(
            Principal principal) {

        try {

            return ResponseEntity.ok(
                    organizationService.getEmployees(
                            principal.getName()
                    )
            );

        } catch (RuntimeException e) {

            return error("Unable to load employees");
        }
    }

    @PutMapping("/employees/{id}")
    public ResponseEntity<?> updateEmployee(
            Principal principal,
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request) {

        try {

            organizationService.updateEmployee(
                    principal.getName(),
                    id,
                    request
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Employee updated successfully"
                    )
            );

        } catch (RuntimeException e) {

            return error(
                    "Unable to update employee. "
                    + "Check employee details."
            );
        }
    }

    @DeleteMapping("/employees/{id}")
    public ResponseEntity<?> deactivateEmployee(
            Principal principal,
            @PathVariable Long id) {

        try {

            organizationService.deactivateEmployee(
                    principal.getName(),
                    id
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Employee deactivated successfully"
                    )
            );

        } catch (RuntimeException e) {

            return error("Unable to deactivate employee");
        }
    }

    @PostMapping("/employees/{id}/resend-invitation")
    public ResponseEntity<?> resendInvitation(
            Principal principal,
            @PathVariable Long id) {

        try {

            organizationService.resendInvitation(
                    principal.getName(),
                    id
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "New temporary password sent successfully"
                    )
            );

        } catch (org.springframework.mail.MailException e) {

            return ResponseEntity.status(503).body(
                    Map.of(
                            "message",
                            "Unable to send invitation email"
                    )
            );

        } catch (RuntimeException e) {

            return error(
                    "Unable to resend invitation. "
                    + "Check employee account status."
            );
        }
    }

    @GetMapping({
            "/dashboard",
            "/analytics",
            "/reports"
    })
    public ResponseEntity<?> getDashboard(
            Principal principal,

            @RequestParam(required = false)
            String month,

            @RequestParam(required = false)
            String department,

            @RequestParam(required = false)
            String category) {

        try {

            return ResponseEntity.ok(
                    dashboardService.getDashboard(
                            principal.getName(),
                            month,
                            department,
                            category
                    )
            );

        } catch (RuntimeException e) {

            return error(
                    "Unable to load organization analytics"
            );
        }
    }

    private ResponseEntity<?> error(String message) {

        return ResponseEntity.badRequest()
                .body(Map.of("message", message));
    }
}