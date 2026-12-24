package com.oaktree.estate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PageUpsertRequest(
        @NotBlank(message = "Page title is required")
        @Size(max = 200, message = "Page title must be 200 characters or fewer")
        String title,
        @Size(max = 120, message = "Slug must be 120 characters or fewer")
        String slug,
        @Size(max = 500, message = "Description must be 500 characters or fewer")
        String description,
        @Size(max = 100000, message = "Content is too long")
        String content,
        @Size(max = 500, message = "Image URL must be 500 characters or fewer")
        String imageUrl,
        @Size(max = 60, message = "Template name is too long")
        String template,
        Boolean published
) {
}
