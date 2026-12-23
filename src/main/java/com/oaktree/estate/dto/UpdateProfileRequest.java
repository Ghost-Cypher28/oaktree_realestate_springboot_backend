package com.oaktree.estate.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record UpdateProfileRequest(
        @NotBlank(message = "First name is required") String firstName,
        @NotBlank(message = "Last name is required") String lastName,
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{3,30}$", message = "Username must be 3-30 letters, numbers, dots, dashes or underscores")
        String username,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
        String phone,
        String description,
        String avatarUrl,
        LocalDate dob
) {
}
