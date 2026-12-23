package com.oaktree.estate.dto;

import java.util.List;

public record PageResponse<T>(List<T> data, int page, int perPage, long total, int lastPage, boolean hasMore) {

    public static <T> PageResponse<T> of(List<T> data, int page, int perPage, long total) {
        int lastPage = perPage <= 0 ? 1 : (int) Math.max(1, Math.ceil((double) total / perPage));
        return new PageResponse<>(data, page, perPage, total, lastPage, page < lastPage);
    }
}
