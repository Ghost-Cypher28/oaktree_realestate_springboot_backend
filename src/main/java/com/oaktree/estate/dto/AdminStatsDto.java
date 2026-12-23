package com.oaktree.estate.dto;

import java.util.List;

public record AdminStatsDto(
        long totalProperties,
        long pendingProperties,
        long approvedProperties,
        long rejectedProperties,
        long propertiesForSale,
        long propertiesForRent,
        long totalAccounts,
        long totalAgents,
        long totalUsers,
        long totalPosts,
        long totalReviews,
        long totalConsultations,
        long totalMessages,
        long totalSubscribers,
        List<PropertyCardDto> pendingList
) {
}
