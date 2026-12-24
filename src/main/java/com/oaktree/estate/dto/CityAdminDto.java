package com.oaktree.estate.dto;

import java.math.BigDecimal;

public record CityAdminDto(
        Long id,
        String name,
        String slug,
        Long stateId,
        String stateName,
        String stateAbbreviation,
        Long countryId,
        String countryName,
        String countryCode,
        BigDecimal latitude,
        BigDecimal longitude,
        String imageUrl,
        boolean featured,
        long propertiesCount,
        String createdAt,
        String updatedAt,
        String createdBy,
        String updatedBy
) {
}
