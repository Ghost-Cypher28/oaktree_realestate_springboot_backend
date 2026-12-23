package com.oaktree.estate.dto;

import java.time.LocalDate;
import java.util.List;

public record AccountDto(
        Long id,
        String firstName,
        String lastName,
        String name,
        String username,
        String email,
        String phone,
        String avatarUrl,
        String description,
        LocalDate dob,
        boolean featured,
        int credits,
        boolean enabled,
        List<String> roles,
        long propertiesCount,
        String createdAt
) {
}
