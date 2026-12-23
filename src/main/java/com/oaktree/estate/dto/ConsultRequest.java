package com.oaktree.estate.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ConsultRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") String email,
        String phone,
        String subject,
        @NotBlank(message = "Message is required") String message,
        Long propertyId,
        Long agentId
) {
}
