package com.oaktree.estate.dto;

public record AdminPageDto(
        Long id,
        String slug,
        String title,
        String description,
        String content,
        String imageUrl,
        String template,
        boolean published,
        String createdAt,
        String updatedAt
) {
}
