package com.oaktree.estate.dto;

public record StateAdminDto(
        Long id,
        String name,
        String abbreviation,
        Long countryId,
        String countryName,
        String countryCode,
        long citiesCount,
        long propertiesCount,
        String createdAt,
        String updatedAt,
        String createdBy,
        String updatedBy
) {
}
