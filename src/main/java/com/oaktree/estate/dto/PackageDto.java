package com.oaktree.estate.dto;

import java.math.BigDecimal;
import java.util.List;

public record PackageDto(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String currency,
        int credits,
        Integer discount,
        Integer durationDays,
        boolean defaultPackage,
        boolean featured,
        List<String> features
) {
}
