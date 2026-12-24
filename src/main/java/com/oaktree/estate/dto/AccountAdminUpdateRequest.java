package com.oaktree.estate.dto;

import jakarta.validation.constraints.Min;

import java.util.List;

public record AccountAdminUpdateRequest(
        List<String> roles,
        @Min(value = 0, message = "Credits cannot be negative")
        Integer credits,
        Boolean featured,
        Boolean enabled
) {
}
