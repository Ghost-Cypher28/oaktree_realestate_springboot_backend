package com.oaktree.estate.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.dto.BackupDto;
import com.oaktree.estate.dto.CacheStatsDto;
import com.oaktree.estate.dto.SystemInfoDto;
import com.oaktree.estate.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class PlatformService {

    private static final String APP_NAME = "OakTree Estates API";
    private static final String APP_VERSION = "1.0.0";

    private final CacheManager cacheManager;
    private final DataSource dataSource;
    private final ObjectMapper objectMapper;
    private final SettingsService settingsService;
    private final PageService pageService;
    private final MediaService mediaService;
    private final ActivityLogService activityLog;
    private final DtoMapper mapper;
    private final PropertyRepository propertyRepository;
    private final AccountRepository accountRepository;
    private final PageRepository pageRepository;
    private final MediaFileRepository mediaFileRepository;
    private final MediaFolderRepository mediaFolderRepository;
    private final PackagePlanRepository packagePlanRepository;
    private final Path backupDir;
    private final String apiBaseUrl;
    private final String corsOrigins;
    private final long jwtExpirationMs;

    public PlatformService(CacheManager cacheManager,
                           DataSource dataSource,
                           ObjectMapper objectMapper,
                           SettingsService settingsService,
                           PageService pageService,
                           MediaService mediaService,
                           ActivityLogService activityLog,
                           DtoMapper mapper,
                           PropertyRepository propertyRepository,
                           AccountRepository accountRepository,
                           PageRepository pageRepository,
                           MediaFileRepository mediaFileRepository,
                           MediaFolderRepository mediaFolderRepository,
                           PackagePlanRepository packagePlanRepository,
                           @Value("${app.backup-dir:./backups}") String backupDir,
                           @Value("${app.api-base-url:http://localhost:8080}") String apiBaseUrl,
                           @Value("${app.cors.allowed-origins:http://localhost:3000}") String corsOrigins,
                           @Value("${app.jwt.expiration-ms:604800000}") long jwtExpirationMs) {
        this.cacheManager = cacheManager;
        this.dataSource = dataSource;
        this.objectMapper = objectMapper;
        this.settingsService = settingsService;
        this.pageService = pageService;
        this.mediaService = mediaService;
        this.activityLog = activityLog;
        this.mapper = mapper;
        this.propertyRepository = propertyRepository;
        this.accountRepository = accountRepository;
        this.pageRepository = pageRepository;
        this.mediaFileRepository = mediaFileRepository;
        this.mediaFolderRepository = mediaFolderRepository;
        this.packagePlanRepository = packagePlanRepository;
        this.backupDir = Paths.get(backupDir).toAbsolutePath().normalize();
        this.apiBaseUrl = apiBaseUrl;
        this.corsOrigins = corsOrigins;
        this.jwtExpirationMs = jwtExpirationMs;
    }

    @Transactional(readOnly = true)
    public SystemInfoDto systemInfo() {
        Runtime runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        long maxMb = runtime.maxMemory() / (1024 * 1024);
        long uptimeSeconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000;

        String dbProduct = "Unknown";
        String dbVersion = "Unknown";
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData meta = connection.getMetaData();
            dbProduct = meta.getDatabaseProductName();
            dbVersion = meta.getDatabaseProductVersion();
        } catch (Exception ignored) {
            /* database metadata is best-effort only */
        }

        double storageMb = Math.round((mediaService.storageBytes() / (1024.0 * 1024.0)) * 100.0) / 100.0;

        return new SystemInfoDto(
                APP_NAME,
                APP_VERSION,
                System.getProperty("java.version", "Unknown"),
                System.getProperty("os.name", "Unknown"),
                System.getProperty("os.version", "Unknown"),
                System.getProperty("os.arch", "Unknown"),
                runtime.availableProcessors(),
                usedMb,
                maxMb,
                uptimeSeconds,
                dbProduct,
                dbVersion,
                LocalDateTime.now().toString(),
                apiBaseUrl,
                corsOrigins,
                jwtExpirationMs / 3_600_000L,
                propertyRepository.count(),
                accountRepository.count(),
                pageRepository.count(),
                mediaFileRepository.count(),
                mediaFolderRepository.count(),
                storageMb
        );
    }

    private List<CacheStatsDto.CacheEntryDto> cacheEntries() {
        List<CacheStatsDto.CacheEntryDto> entries = new ArrayList<>();
        for (String name : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(name);
            long size = 0;
            if (cache instanceof ConcurrentMapCache mapCache) {
                size = mapCache.getNativeCache().size();
            }
            entries.add(new CacheStatsDto.CacheEntryDto(name, size));
        }
        return entries;
    }

    @Transactional(readOnly = true)
    public CacheStatsDto cacheStats() {
        List<CacheStatsDto.CacheEntryDto> entries = cacheEntries();
        long total = entries.stream().mapToLong(CacheStatsDto.CacheEntryDto::entries).sum();
        return new CacheStatsDto(entries, total);
    }

    @Transactional
    public CacheStatsDto clearCache() {
        List<String> cleared = new ArrayList<>();
        for (String name : cacheManager.getCacheNames()) {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
                cleared.add(name);
            }
        }
        activityLog.log("cache.cleared", cleared.isEmpty()
                ? "Cleared application cache (no active caches)"
                : "Cleared application cache: " + String.join(", ", cleared));
        return cacheStats();
    }

    private BackupDto toBackupDto(Path path) {
        try {
            return new BackupDto(
                    path.getFileName().toString(),
                    Files.size(path),
                    Instant.ofEpochMilli(Files.getLastModifiedTime(path).toMillis()).toString()
            );
        } catch (IOException e) {
            return new BackupDto(path.getFileName().toString(), 0, null);
        }
    }

    public List<BackupDto> backups() {
        if (!Files.isDirectory(backupDir)) {
            return List.of();
        }
        try (Stream<Path> paths = Files.list(backupDir)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted(Comparator.comparingLong(PlatformService::lastModified).reversed())
                    .map(this::toBackupDto)
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            return 0L;
        }
    }

    @Transactional(readOnly = true)
    public BackupDto createBackup() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("generatedAt", LocalDateTime.now().toString());
        snapshot.put("version", APP_VERSION);
        snapshot.put("settings", settingsService.raw());
        snapshot.put("pages", pageService.adminList());
        snapshot.put("properties", propertyRepository.findAll().stream().map(mapper::card).toList());
        snapshot.put("accounts", accountRepository.findAll().stream()
                .map(account -> mapper.account(account, propertyRepository.countByAuthorId(account.getId())))
                .toList());
        snapshot.put("packages", packagePlanRepository.findAll().stream().map(mapper::pkg).toList());

        try {
            Files.createDirectories(backupDir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            String name = "backup-" + stamp + ".json";
            int suffix = 2;
            while (Files.exists(backupDir.resolve(name))) {
                name = "backup-" + stamp + "-" + suffix++ + ".json";
            }
            Path target = backupDir.resolve(name);
            byte[] payload = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(snapshot);
            Files.write(target, payload);
            activityLog.log("backup.created", "Created backup " + name);
            return toBackupDto(target);
        } catch (IOException e) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to write the backup file.");
        }
    }

    public Path resolveBackup(String name) {
        if (name == null || !name.matches("[A-Za-z0-9._-]+\\.json") || name.contains("..")) {
            throw ApiException.badRequest("Invalid backup file name.");
        }
        Path file = backupDir.resolve(name).normalize();
        if (!file.startsWith(backupDir) || !Files.isRegularFile(file)) {
            throw ApiException.notFound("Backup not found.");
        }
        return file;
    }

    public void deleteBackup(String name) {
        Path file = resolveBackup(name);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to delete the backup file.");
        }
        activityLog.log("backup.deleted", "Deleted backup " + name);
    }
}
