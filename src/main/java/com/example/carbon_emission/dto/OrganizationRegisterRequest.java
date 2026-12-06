package com.example.carbon_emission.dto;

import jakarta.validation.constraints.*;

public record OrganizationRegisterRequest(

        @NotBlank
        String organizationName,

        @NotBlank
        String industry,

        @NotBlank
        String headName,

        @NotBlank
        @Email
        String email,

        String contactNumber,

        @NotBlank
        @Size(min = 8, max = 64)
        String password

) {
}