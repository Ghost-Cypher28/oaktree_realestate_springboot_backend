package com.oaktree.estate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CountryRequest(
        @NotBlank(message = "Country name is required")
        @Size(max = 150, message = "Country name must be 150 characters or fewer")
        String name,
        @Size(max = 150, message = "Nationality must be 150 characters or fewer")
        String nationality,
        @Size(max = 10, message = "Country code must be 10 characters or fewer")
        String code,
        @Size(max = 10, message = "Dial code must be 10 characters or fewer")
        String dialCode,
        Boolean featured
) {
}
