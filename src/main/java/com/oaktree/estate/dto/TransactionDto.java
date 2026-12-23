package com.oaktree.estate.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionDto(
        Long id,
        String packageName,
        BigDecimal amount,
        int credits,
        String status,
        LocalDateTime createdAt
) {
}
