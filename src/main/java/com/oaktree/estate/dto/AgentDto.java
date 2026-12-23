package com.oaktree.estate.dto;

import java.util.List;

public record AgentDto(
        Long id,
        String name,
        String username,
        String email,
        String phone,
        String avatarUrl,
        String description,
        boolean featured,
        long propertiesCount,
        List<String> roles,
        String createdAt
) {
}
