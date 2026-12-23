package com.oaktree.estate.dto;

public record PostCategoryDto(Long id, String name, String slug, String description, long postsCount) {
}
