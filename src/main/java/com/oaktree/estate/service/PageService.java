package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.common.SlugUtils;
import com.oaktree.estate.domain.Page;
import com.oaktree.estate.dto.AdminPageDto;
import com.oaktree.estate.dto.PageDto;
import com.oaktree.estate.dto.PageUpsertRequest;
import com.oaktree.estate.repository.PageRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class PageService {

    private static final Set<String> TEMPLATES = Set.of("Default", "Full width", "Landing page");

    private final PageRepository pageRepository;
    private final DtoMapper mapper;
    private final ActivityLogService activityLog;

    public PageService(PageRepository pageRepository, DtoMapper mapper, ActivityLogService activityLog) {
        this.pageRepository = pageRepository;
        this.mapper = mapper;
        this.activityLog = activityLog;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String clean(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private AdminPageDto toAdminDto(Page page) {
        return new AdminPageDto(
                page.getId(),
                page.getSlug(),
                page.getTitle(),
                page.getDescription(),
                page.getContent(),
                page.getImageUrl(),
                page.getTemplate() == null || page.getTemplate().isBlank() ? "Default" : page.getTemplate(),
                page.isPublished(),
                page.getCreatedAt() == null ? null : page.getCreatedAt().toString(),
                page.getUpdatedAt() == null ? null : page.getUpdatedAt().toString()
        );
    }

    @Transactional(readOnly = true)
    public PageDto getBySlug(String slug) {
        return pageRepository.findBySlugAndPublishedTrue(slug)
                .map(mapper::page)
                .orElseThrow(() -> ApiException.notFound("Page not found."));
    }

    @Transactional(readOnly = true)
    public List<AdminPageDto> adminList() {
        return pageRepository.findAll(Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))).stream()
                .map(this::toAdminDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminPageDto adminGet(Long id) {
        return toAdminDto(require(id));
    }

    private Page require(Long id) {
        return pageRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Page not found."));
    }

    private String resolveTemplate(String template) {
        if (!hasText(template)) {
            return "Default";
        }
        String candidate = template.trim();
        for (String allowed : TEMPLATES) {
            if (allowed.equalsIgnoreCase(candidate)) {
                return allowed;
            }
        }
        throw ApiException.badRequest("Template must be Default, Full width or Landing page.");
    }

    private String uniqueSlug(String base, Long excludeId) {
        String candidate = hasText(base) ? base : "page";
        String slug = candidate;
        int suffix = 2;
        while (pageRepository.findBySlug(slug).filter(existing -> !existing.getId().equals(excludeId)).isPresent()) {
            slug = candidate + "-" + suffix++;
        }
        return slug;
    }

    @Transactional
    public AdminPageDto create(PageUpsertRequest req) {
        String base = hasText(req.slug()) ? SlugUtils.slugify(req.slug()) : SlugUtils.slugify(req.title());
        if (!hasText(base)) {
            base = "page";
        }
        Page page = Page.builder()
                .title(req.title().trim())
                .slug(uniqueSlug(base, null))
                .description(clean(req.description()))
                .content(clean(req.content()))
                .imageUrl(clean(req.imageUrl()))
                .template(resolveTemplate(req.template()))
                .published(req.published() == null || req.published())
                .build();
        Page saved = pageRepository.save(page);
        activityLog.log("page.created", "Created page \"" + saved.getTitle() + "\" (/" + saved.getSlug() + ")");
        return toAdminDto(saved);
    }

    @Transactional
    public AdminPageDto update(Long id, PageUpsertRequest req) {
        Page page = require(id);
        String desiredBase = hasText(req.slug()) ? SlugUtils.slugify(req.slug()) : SlugUtils.slugify(req.title());
        if (!hasText(desiredBase)) {
            desiredBase = page.getSlug();
        }
        page.setTitle(req.title().trim());
        page.setSlug(uniqueSlug(desiredBase, id));
        page.setDescription(clean(req.description()));
        page.setContent(clean(req.content()));
        page.setImageUrl(clean(req.imageUrl()));
        page.setTemplate(resolveTemplate(req.template()));
        if (req.published() != null) {
            page.setPublished(req.published());
        }
        if (page.getCreatedAt() == null) {
            page.setCreatedAt(LocalDateTime.now());
            page.setCreatedBy(com.oaktree.estate.common.AuditContext.currentActor());
        }
        com.oaktree.estate.common.AuditContext.touch(page);
        Page saved = pageRepository.save(page);
        activityLog.log("page.updated", "Updated page \"" + saved.getTitle() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public AdminPageDto setPublished(Long id, boolean published) {
        Page page = require(id);
        page.setPublished(published);
        com.oaktree.estate.common.AuditContext.touch(page);
        Page saved = pageRepository.save(page);
        activityLog.log("page.updated", (published ? "Published" : "Moved to draft") + " page \"" + saved.getTitle() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        Page page = require(id);
        pageRepository.delete(page);
        activityLog.log("page.deleted", "Deleted page \"" + page.getTitle() + "\"");
    }
}
