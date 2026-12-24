package com.oaktree.estate.dto;

import java.math.BigDecimal;
import java.util.List;

public record PropertyDetailDto(
        Long id,
        String name,
        String slug,
        String description,
        String content,
        String space,
        List<String> images,
        BigDecimal price,
        String period,
        String label,
        String location,
        String address,
        PropertyTypeDto type,
        CategoryDto category,
        CityDto city,
        Integer bedrooms,
        Integer bathrooms,
        Integer floors,
        Integer square,
        Integer yearBuilt,
        BigDecimal latitude,
        BigDecimal longitude,
        String videoUrl,
        String mapEmbed,
        boolean featured,
        boolean canInvest,
        boolean published,
        String moderation,
        BigDecimal rating,
        int reviewCount,
        int viewCount,
        AgentDto author,
        List<FeatureDto> features,
        List<ReviewDto> reviews,
        String createdAt,
        String updatedAt,
        String createdBy,
        String updatedBy
) {
}
