package com.oaktree.estate.dto;

public record MediaFolderDto(
        Long id,
        String name,
        String slug,
        long filesCount,
        String createdAt
) {
}
