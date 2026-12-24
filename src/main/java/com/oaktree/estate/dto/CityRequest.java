package com.oaktree.estate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CityRequest(
        @NotBlank(message = "City name is required")
        @Size(max = 150, message = "City name must be 150 characters or fewer")
        String name,
        @Size(max = 160, message = "Slug must be 160 characters or fewer")
        String slug,
        @NotNull(message = "State is required")
        Long stateId,
        BigDecimal latitude,
        BigDecimal longitude,
        @Size(max = 480, message = "Image URL must be 480 characters or fewer")
        String imageUrl,
        Boolean featured
) {
}
