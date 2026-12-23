package com.oaktree.estate.dto;

import java.math.BigDecimal;
import java.util.List;

public record HomeResponse(
        HeroDto hero,
        StatsDto stats,
        List<PropertyCardDto> featuredProperties,
        List<CityDto> featuredCities,
        List<AgentDto> featuredAgents,
        List<TestimonialDto> testimonials,
        List<PackageDto> packages,
        List<PostCardDto> latestPosts,
        List<StepDto> steps,
        List<PropertyTypeDto> propertyTypes,
        List<CategoryDto> categories
) {

    public record HeroDto(String eyebrow, String title, String subtitle, String image, List<String> highlights) {
    }

    public record StatsDto(
            long totalProperties,
            long propertiesForSale,
            long propertiesForRent,
            long totalAgents,
            long happyClients,
            long totalCities,
            BigDecimal averageSalePrice
    ) {
    }

    public record StepDto(int number, String icon, String title, String description) {
    }
}
