package com.oaktree.estate.dto;

public record TestimonialDto(
        Long id,
        String name,
        String position,
        String company,
        String content,
        String avatarUrl,
        int star
) {
}
