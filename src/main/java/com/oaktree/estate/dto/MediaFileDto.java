package com.oaktree.estate.dto;

public record MediaFileDto(
        Long id,
        String name,
        String originalName,
        String url,
        String mimeType,
        String extension,
        long size,
        Long folderId,
        String folderName,
        String createdAt,
        String updatedAt
) {
}
