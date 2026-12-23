package com.oaktree.estate.dto;

public record ReviewDto(
        Long id,
        Long accountId,
        int star,
        Integer service,
        Integer value,
        Integer location,
        Integer cleanliness,
        String content,
        String authorName,
        String authorAvatar,
        String createdAt
) {
}
