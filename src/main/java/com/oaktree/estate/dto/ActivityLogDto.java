package com.oaktree.estate.dto;

public record ActivityLogDto(
        Long id,
        Long actorId,
        String actorName,
        String action,
        String description,
        String createdAt
) {
}
