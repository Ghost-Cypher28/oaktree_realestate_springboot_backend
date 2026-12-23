package com.oaktree.estate.dto;

import java.math.BigDecimal;
import java.util.List;

public record PropertyCardDto(
        Long id,
        String name,
        String slug,
        String image,
        List<String> images,
        BigDecimal price,
        String period,
        String label,
        String typeName,
        String typeCode,
        String categoryName,
        String categorySlug,
        Long categoryId,
        Long cityId,
        Long typeId,
        String cityName,
        String citySlug,
        String stateName,
        String stateAbbreviation,
        String address,
        Integer bedrooms,
        Integer bathrooms,
        Integer floors,
        Integer square,
        Integer yearBuilt,
        BigDecimal rating,
        int reviewCount,
        boolean featured,
        boolean canInvest,
        boolean published,
        String moderation,
        Long authorId,
        String authorName,
        String authorUsername,
        String authorAvatar,
        String createdAt
) {
}
