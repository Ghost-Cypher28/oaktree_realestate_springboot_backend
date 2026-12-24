package com.oaktree.estate.service;

import com.oaktree.estate.domain.Account;
import com.oaktree.estate.domain.ActivityLog;
import com.oaktree.estate.dto.ActivityLogDto;
import com.oaktree.estate.dto.PageResponse;
import com.oaktree.estate.repository.AccountRepository;
import com.oaktree.estate.repository.ActivityLogRepository;
import com.oaktree.estate.security.AccountPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ActivityLogService {

    private static final int MAX_DESCRIPTION = 1000;

    private final ActivityLogRepository repository;
    private final AccountRepository accountRepository;

    public ActivityLogService(ActivityLogRepository repository, AccountRepository accountRepository) {
        this.repository = repository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public void log(String action, String description) {
        Long actorId = null;
        String actorName = "System";
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
            actorId = principal.getId();
            actorName = accountRepository.findById(principal.getId())
                    .map(Account::getName)
                    .filter(name -> !name.isBlank())
                    .orElse(principal.getUsername());
        }
        String text = description == null ? "" : description.trim();
        if (text.length() > MAX_DESCRIPTION) {
            text = text.substring(0, MAX_DESCRIPTION - 1) + "…";
        }
        repository.save(ActivityLog.builder()
                .actorId(actorId)
                .actorName(actorName)
                .action(action)
                .description(text)
                .createdAt(LocalDateTime.now())
                .build());
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityLogDto> list(int page, int perPage) {
        int normalizedPage = Math.max(1, page);
        int normalizedPerPage = Math.min(100, Math.max(1, perPage));
        Page<ActivityLog> result = repository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(normalizedPage - 1, normalizedPerPage));
        return PageResponse.of(result.getContent().stream()
                        .map(entry -> new ActivityLogDto(
                                entry.getId(),
                                entry.getActorId(),
                                entry.getActorName(),
                                entry.getAction(),
                                entry.getDescription(),
                                entry.getCreatedAt() == null ? null : entry.getCreatedAt().toString()))
                        .toList(),
                normalizedPage, normalizedPerPage, result.getTotalElements());
    }
}
