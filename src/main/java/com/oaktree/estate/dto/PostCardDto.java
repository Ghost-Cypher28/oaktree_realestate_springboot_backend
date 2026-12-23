package com.oaktree.estate.dto;

public record PostCardDto(
        Long id,
        String title,
        String slug,
        String description,
        String imageUrl,
        String categoryName,
        String categorySlug,
        String authorName,
        String authorAvatar,
        String createdAt,
        boolean featured
) {
}
