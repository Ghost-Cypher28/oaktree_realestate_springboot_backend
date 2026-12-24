package com.oaktree.estate.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record PropertyRequest(
        @NotBlank(message = "Property name is required") @Size(max = 255) String name,
        @NotBlank(message = "Description is required") @Size(max = 2000) String description,
        String content,
        @Size(max = 10000) String space,
        @NotNull(message = "Category is required") Long categoryId,
        @NotNull(message = "Property type is required") Long typeId,
        Long countryId,
        Long stateId,
        @NotNull(message = "City is required") Long cityId,
        @NotBlank(message = "Address is required") String address,
        String location,
        @NotNull(message = "Price is required") @DecimalMin(value = "0", message = "Price must be positive") BigDecimal price,
        String period,
        @Min(0) Integer bedrooms,
        @Min(0) Integer bathrooms,
        @Min(0) Integer floors,
        @Min(0) Integer square,
        Integer yearBuilt,
        BigDecimal latitude,
        BigDecimal longitude,
        String label,
        String videoUrl,
        String mapEmbed,
        List<String> images,
        List<String> featureSlugs,
        Boolean featured,
        Boolean canInvest,
        Boolean published
) {
}
