package com.oaktree.estate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ModerationRequest(
        @NotBlank(message = "Moderation status is required")
        @Pattern(regexp = "pending|approved|rejected", message = "Moderation must be pending, approved or rejected")
        String moderation,
        Boolean featured,
        Boolean published
) {
}
