package com.example.carbon_emission.controller;

import com.example.carbon_emission.dto.LoginRequest;
import com.example.carbon_emission.dto.RegisterRequest;
import com.example.carbon_emission.dto.GoogleLoginRequest;
import com.example.carbon_emission.dto.OrganizationRegisterRequest;
import com.example.carbon_emission.dto.ChangePasswordRequest;

import com.example.carbon_emission.service.AuthService;
import com.example.carbon_emission.service.OrganizationService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:5173")
public class AuthController {

    private final AuthService authService;
    private final OrganizationService organizationService;

    public AuthController(
            AuthService authService,
            OrganizationService organizationService) {

        this.authService = authService;
        this.organizationService = organizationService;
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

    @PostMapping("/organization/register")
    public ResponseEntity<?> registerOrganization(
            @Valid @RequestBody
            OrganizationRegisterRequest request) {

        try {

            organizationService.registerOrganization(request);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Organization registered successfully. "
                            + "Please sign in."
                    )
            );

        } catch (RuntimeException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "Unable to register organization. "
                            + "Check the supplied details."
                    ));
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

            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }
}