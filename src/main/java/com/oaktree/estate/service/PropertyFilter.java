package com.oaktree.estate.service;

import java.math.BigDecimal;
import java.util.List;

public record PropertyFilter(
        String keyword,
        String type,
        String category,
        String city,
        String state,
        String country,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Integer bedrooms,
        Integer bathrooms,
        Integer minSquare,
        Integer maxSquare,
        List<String> features,
        List<Long> ids,
        Boolean featured,
        Boolean canInvest,
        String author,
        String sort,
        int page,
        int perPage
) {
}
