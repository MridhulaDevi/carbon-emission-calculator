package com.example.carbon_emission.dto;

import jakarta.validation.constraints.*;

public record ChangePasswordRequest(

        @NotBlank
        String currentPassword,

        @NotBlank
        @Size(min = 8, max = 64)
        String newPassword,

        @NotBlank
        String confirmPassword

) {
}