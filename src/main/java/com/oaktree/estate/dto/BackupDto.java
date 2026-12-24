package com.oaktree.estate.dto;

public record BackupDto(
        String name,
        long sizeBytes,
        String createdAt
) {
}
