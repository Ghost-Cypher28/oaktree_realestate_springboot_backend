package com.oaktree.estate.dto;

public record SystemInfoDto(
        String appName,
        String appVersion,
        String javaVersion,
        String osName,
        String osVersion,
        String osArch,
        int processors,
        long memoryUsedMb,
        long memoryMaxMb,
        long uptimeSeconds,
        String dbProduct,
        String dbVersion,
        String serverTime,
        String apiBaseUrl,
        String corsOrigins,
        long jwtExpiryHours,
        long propertiesCount,
        long accountsCount,
        long pagesCount,
        long mediaFilesCount,
        long mediaFoldersCount,
        double mediaStorageMb
) {
}
