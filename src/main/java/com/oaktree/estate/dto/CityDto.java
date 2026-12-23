package com.oaktree.estate.dto;

import java.math.BigDecimal;

public record CityDto(
        Long id,
        String name,
        String slug,
        String imageUrl,
        String stateName,
        String stateAbbreviation,
        String countryName,
        BigDecimal latitude,
        BigDecimal longitude,
        long propertiesCount,
        boolean featured
) {
}
