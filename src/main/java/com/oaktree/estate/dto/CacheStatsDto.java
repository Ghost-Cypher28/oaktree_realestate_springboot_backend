package com.oaktree.estate.dto;

import java.util.List;

public record CacheStatsDto(
        List<CacheEntryDto> caches,
        long totalEntries
) {
    public record CacheEntryDto(String name, long entries) {
    }
}
