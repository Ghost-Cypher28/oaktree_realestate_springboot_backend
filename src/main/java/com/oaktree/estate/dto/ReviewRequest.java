package com.oaktree.estate.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ReviewRequest(
        @NotNull @Min(1) @Max(5) Integer star,
        @Min(1) @Max(5) Integer service,
        @Min(1) @Max(5) Integer value,
        @Min(1) @Max(5) Integer location,
        @Min(1) @Max(5) Integer cleanliness,
        @NotBlank(message = "Review content is required") String content
) {
}
