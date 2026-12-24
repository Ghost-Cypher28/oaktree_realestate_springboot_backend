package com.oaktree.estate.dto;

import jakarta.validation.constraints.NotNull;

public record PublishRequest(
        @NotNull(message = "Published state is required")
        Boolean published
) {
}
