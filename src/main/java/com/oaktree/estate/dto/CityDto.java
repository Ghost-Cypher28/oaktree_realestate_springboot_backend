package com.oaktree.estate.dto;

import java.math.BigDecimal;

public record CityDto(
        Long id,
        String name,
        String slug,
        String imageUrl,
        Long stateId,
        String stateName,
        String stateAbbreviation,
        Long countryId,
        String countryName,
        String countryCode,
        BigDecimal latitude,
        BigDecimal longitude,
        long propertiesCount,
        boolean featured,
        String createdAt,
        String updatedAt,
        String createdBy,
        String updatedBy
) {
}
