package com.oaktree.estate.dto;

public record ConsultationDto(
        Long id,
        String name,
        String email,
        String phone,
        String subject,
        String message,
        Long propertyId,
        String propertyName,
        Long agentId,
        String agentName,
        String createdAt
) {
}
