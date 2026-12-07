package com.example.carbon_emission.controller;

import com.example.carbon_emission.dto.LoginRequest;
import com.example.carbon_emission.dto.RegisterRequest;
import com.example.carbon_emission.dto.GoogleLoginRequest;
import com.example.carbon_emission.dto.OrganizationRegisterRequest;
import com.example.carbon_emission.dto.ChangePasswordRequest;

import com.example.carbon_emission.service.AuthService;
import com.example.carbon_emission.service.OrganizationApplicationService;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final OrganizationApplicationService applicationService;

    public AuthController(
            AuthService authService,
            OrganizationApplicationService applicationService) {

        this.authService = authService;
        this.applicationService = applicationService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request) {

        try {

            authService.register(request);

            return ResponseEntity.ok(
                    "Registration successful. Please sign in."
            );

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    @PostMapping(
            value = "/organization/register",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> registerOrganization(

            @Valid @RequestPart("details")
            OrganizationRegisterRequest request,

            @RequestParam("documentType")
            String documentType,

            @RequestPart("document")
            MultipartFile document) {

        try {

            applicationService.submitApplication(
                    request,
                    documentType,
                    document
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Application submitted successfully. "
                            + "Please wait for administrator approval.",
                            "status",
                            "PENDING"
                    )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request) {

        try {

            String token = authService.login(request);

            return ResponseEntity.ok(token);

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    @PostMapping("/google")
    public ResponseEntity<?> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request) {

        try {

            String token = authService.googleLogin(
                    request.getCredential()
            );

            return ResponseEntity.ok(token);

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    @PostMapping("/change-temporary-password")
    public ResponseEntity<?> changeTemporaryPassword(
            Principal principal,
            @Valid @RequestBody ChangePasswordRequest request) {

        try {

            authService.changeTemporaryPassword(
                    principal.getName(),
                    request
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Password changed successfully. "
                            + "Please sign in again."
                    )
            );

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }
}