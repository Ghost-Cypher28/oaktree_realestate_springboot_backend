package com.oaktree.estate.web;

import com.oaktree.estate.domain.Consultation;
import com.oaktree.estate.domain.ContactMessage;
import com.oaktree.estate.domain.NewsletterSubscriber;
import com.oaktree.estate.dto.*;
import com.oaktree.estate.security.AccountPrincipal;
import com.oaktree.estate.service.ActivityLogService;
import com.oaktree.estate.service.AdminService;
import com.oaktree.estate.service.PlatformService;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final PlatformService platformService;
    private final ActivityLogService activityLogService;

    public AdminController(AdminService adminService,
                           PlatformService platformService,
                           ActivityLogService activityLogService) {
        this.adminService = adminService;
        this.platformService = platformService;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/stats")
    public AdminStatsDto stats() {
        return adminService.stats();
    }

    @GetMapping("/properties")
    public PageResponse<PropertyCardDto> properties(
            @RequestParam(required = false) String moderation,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "12") int perPage
    ) {
        return adminService.properties(moderation, keyword, sort, page, perPage);
    }

    @PatchMapping("/properties/{id}/moderation")
    public PropertyCardDto moderate(@PathVariable Long id, @Valid @RequestBody ModerationRequest request) {
        return adminService.moderate(id, request);
    }

    @GetMapping("/accounts")
    public List<AccountDto> accounts() {
        return adminService.accounts();
    }

    @PutMapping("/accounts/{id}")
    public AccountDto updateAccount(@PathVariable Long id,
                                    @AuthenticationPrincipal AccountPrincipal principal,
                                    @Valid @RequestBody AccountAdminUpdateRequest request) {
        return adminService.updateAccount(id, request, principal.getId());
    }

    @GetMapping("/settings")
    public Map<String, String> settings() {
        return adminService.settings();
    }

    @PutMapping("/settings")
    public Map<String, String> updateSettings(@RequestBody Map<String, String> values) {
        return adminService.updateSettings(values);
    }

    @GetMapping("/messages")
    public List<ContactMessage> messages() {
        return adminService.messages();
    }

    @GetMapping("/consultations")
    public List<ConsultationDto> consultations() {
        return adminService.consultations();
    }

    @GetMapping("/subscribers")
    public List<NewsletterSubscriber> subscribers() {
        return adminService.subscribers();
    }

    @GetMapping("/platform/system")
    public SystemInfoDto systemInfo() {
        return platformService.systemInfo();
    }

    @GetMapping("/platform/cache")
    public CacheStatsDto cacheStats() {
        return platformService.cacheStats();
    }

    @PostMapping("/platform/cache/clear")
    public CacheStatsDto clearCache() {
        return platformService.clearCache();
    }

    @GetMapping("/platform/logs")
    public PageResponse<ActivityLogDto> logs(
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "20") int perPage
    ) {
        return activityLogService.list(page, perPage);
    }

    @GetMapping("/platform/backups")
    public List<BackupDto> backups() {
        return platformService.backups();
    }

    @PostMapping("/platform/backups")
    public BackupDto createBackup() {
        return platformService.createBackup();
    }

    @GetMapping("/platform/backups/{name}/download")
    public ResponseEntity<Resource> downloadBackup(@PathVariable String name) {
        Path path = platformService.resolveBackup(name);
        Resource resource = new FileSystemResource(path);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + path.getFileName() + "\"")
                .body(resource);
    }

    @DeleteMapping("/platform/backups/{name}")
    public ResponseEntity<Void> deleteBackup(@PathVariable String name) {
        platformService.deleteBackup(name);
        return ResponseEntity.noContent().build();
    }
}
