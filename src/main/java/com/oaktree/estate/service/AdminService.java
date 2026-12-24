package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.domain.*;
import com.oaktree.estate.dto.*;
import com.oaktree.estate.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AdminService {

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "AGENT", "USER");

    private final PropertyRepository propertyRepository;
    private final AccountRepository accountRepository;
    private final PostRepository postRepository;
    private final ReviewRepository reviewRepository;
    private final ConsultationRepository consultationRepository;
    private final ContactMessageRepository contactMessageRepository;
    private final NewsletterSubscriberRepository newsletterSubscriberRepository;
    private final PropertyService propertyService;
    private final SettingsService settingsService;
    private final ActivityLogService activityLogService;
    private final DtoMapper mapper;

    public AdminService(PropertyRepository propertyRepository,
                        AccountRepository accountRepository,
                        PostRepository postRepository,
                        ReviewRepository reviewRepository,
                        ConsultationRepository consultationRepository,
                        ContactMessageRepository contactMessageRepository,
                        NewsletterSubscriberRepository newsletterSubscriberRepository,
                        PropertyService propertyService,
                        SettingsService settingsService,
                        ActivityLogService activityLogService,
                        DtoMapper mapper) {
        this.propertyRepository = propertyRepository;
        this.accountRepository = accountRepository;
        this.postRepository = postRepository;
        this.reviewRepository = reviewRepository;
        this.consultationRepository = consultationRepository;
        this.contactMessageRepository = contactMessageRepository;
        this.newsletterSubscriberRepository = newsletterSubscriberRepository;
        this.propertyService = propertyService;
        this.settingsService = settingsService;
        this.activityLogService = activityLogService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AdminStatsDto stats() {
        long total = propertyRepository.count();
        long pending = propertyRepository.countByModeration("pending");
        long approved = propertyRepository.countByModeration("approved");
        long rejected = propertyRepository.countByModeration("rejected");
        long forSale = propertyRepository.countByPublishedTrueAndTypeCodeAndModeration("sale", "approved");
        long forRent = propertyRepository.countByPublishedTrueAndTypeCodeAndModeration("rent", "approved");
        long accounts = accountRepository.count();
        long agents = accountRepository.countByRolesContaining("AGENT");
        long users = accounts - agents - accountRepository.countByRolesContaining("ADMIN");
        List<PropertyCardDto> pendingList = propertyRepository
                .findByModeration("pending", PageRequest.of(0, 10)).getContent()
                .stream().map(mapper::card).toList();

        return new AdminStatsDto(
                total, pending, approved, rejected, forSale, forRent,
                accounts, agents, Math.max(0, users),
                postRepository.count(),
                reviewRepository.count(),
                consultationRepository.count(),
                contactMessageRepository.count(),
                newsletterSubscriberRepository.count(),
                pendingList
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<PropertyCardDto> properties(String moderation, String keyword, String sort, int page, int perPage) {
        return propertyService.allForAdmin(moderation, keyword, sort, page, perPage);
    }

    @Transactional
    public PropertyCardDto moderate(Long id, ModerationRequest req) {
        PropertyCardDto result = propertyService.moderate(id, req);
        activityLogService.log("property.moderated", "Set property #" + id + " (" + result.name() + ") to " + req.moderation() + ".");
        return result;
    }

    @Transactional(readOnly = true)
    public List<AccountDto> accounts() {
        return accountRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(account -> mapper.account(account, propertyRepository.countByAuthorId(account.getId())))
                .toList();
    }

    @Transactional
    public AccountDto updateAccount(Long id, AccountAdminUpdateRequest req, Long actorId) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Account not found."));
        boolean dirty = false;

        if (req.roles() != null) {
            Set<String> normalized = new LinkedHashSet<>();
            for (String role : req.roles()) {
                if (role == null || role.isBlank()) {
                    continue;
                }
                String value = role.trim().toUpperCase(Locale.ROOT);
                if (!ALLOWED_ROLES.contains(value)) {
                    throw ApiException.badRequest("Unknown role: " + role);
                }
                normalized.add(value);
            }
            if (normalized.isEmpty()) {
                throw ApiException.badRequest("An account needs at least one role.");
            }
            boolean removesAdmin = account.getRoles() != null && account.getRoles().contains("ADMIN") && !normalized.contains("ADMIN");
            if (removesAdmin) {
                if (account.getId().equals(actorId)) {
                    throw ApiException.badRequest("You cannot remove your own administrator role.");
                }
                long adminCount = accountRepository.countByRolesContaining("ADMIN");
                if (adminCount <= 1) {
                    throw ApiException.badRequest("At least one administrator must remain.");
                }
            }
            account.setRoles(normalized);
            dirty = true;
        }
        if (req.credits() != null) {
            if (req.credits() < 0) {
                throw ApiException.badRequest("Credits cannot be negative.");
            }
            account.setCredits(req.credits());
            dirty = true;
        }
        if (req.featured() != null) {
            account.setFeatured(req.featured());
            dirty = true;
        }
        if (req.enabled() != null) {
            if (!req.enabled() && account.getId().equals(actorId)) {
                throw ApiException.badRequest("You cannot disable your own account.");
            }
            account.setEnabled(req.enabled());
            dirty = true;
        }

        if (dirty) {
            com.oaktree.estate.common.AuditContext.touch(account);
            accountRepository.save(account);
            activityLogService.log("user.updated", "Updated account #" + id + " (" + account.getEmail() + ").");
        }
        return mapper.account(account, propertyRepository.countByAuthorId(account.getId()));
    }

    @Transactional(readOnly = true)
    public Map<String, String> settings() {
        return settingsService.raw();
    }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> values) {
        Map<String, String> updated = settingsService.update(values);
        activityLogService.log("settings.updated", "Updated " + (values == null ? 0 : values.size()) + " settings.");
        return updated;
    }

    @Transactional(readOnly = true)
    public List<ContactMessage> messages() {
        return contactMessageRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Transactional(readOnly = true)
    public List<ConsultationDto> consultations() {
        return consultationRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(c -> new ConsultationDto(
                        c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.getSubject(), c.getMessage(),
                        c.getProperty() != null ? c.getProperty().getId() : null,
                        c.getProperty() != null ? c.getProperty().getName() : null,
                        c.getAgent() != null ? c.getAgent().getId() : null,
                        c.getAgent() != null ? c.getAgent().getName() : null,
                        c.getCreatedAt() == null ? null : c.getCreatedAt().toString()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NewsletterSubscriber> subscribers() {
        return newsletterSubscriberRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
