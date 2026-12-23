package com.oaktree.estate.dto;

import java.util.List;

public record PostDetailDto(
        Long id,
        String title,
        String slug,
        String description,
        String content,
        String imageUrl,
        PostCategoryDto category,
        String authorName,
        String authorAvatar,
        String authorDescription,
        String createdAt,
        boolean featured,
        List<PostCardDto> related
) {
}
