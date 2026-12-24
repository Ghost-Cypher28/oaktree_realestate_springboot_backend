package com.oaktree.estate.dto;

public record CountryAdminDto(
        Long id,
        String name,
        String nationality,
        String code,
        String dialCode,
        boolean featured,
        long statesCount,
        long citiesCount,
        String createdAt,
        String updatedAt,
        String createdBy,
        String updatedBy
) {
}
