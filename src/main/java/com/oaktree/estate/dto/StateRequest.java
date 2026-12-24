package com.oaktree.estate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StateRequest(
        @NotBlank(message = "State name is required")
        @Size(max = 150, message = "State name must be 150 characters or fewer")
        String name,
        @Size(max = 20, message = "Abbreviation must be 20 characters or fewer")
        String abbreviation,
        @NotNull(message = "Country is required")
        Long countryId
) {
}
