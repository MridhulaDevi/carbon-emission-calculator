package com.example.carbon_emission.dto;

import jakarta.validation.constraints.*;

public record EmployeeRequest(

        @NotBlank
        String name,

        @NotBlank
        @Email
        String email,

        @NotBlank
        String employeeCode,

        @NotBlank
        String department,

        @NotBlank
        String designation,

        String gender,

        @Min(18)
        @Max(100)
        Integer age

) {
}