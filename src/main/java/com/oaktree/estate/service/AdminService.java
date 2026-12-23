package com.oaktree.estate.service;

import com.oaktree.estate.domain.*;
import com.oaktree.estate.dto.*;
import com.oaktree.estate.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class AdminService {

    private final PropertyRepository propertyRepository;
    private final AccountRepository accountRepository;
    private final PostRepository postRepository;
    private final ReviewRepository reviewRepository;
    private final ConsultationRepository consultationRepository;
    private final ContactMessageRepository contactMessageRepository;
    private final NewsletterSubscriberRepository newsletterSubscriberRepository;
    private final PropertyService propertyService;
    private final DtoMapper mapper;

    public AdminService(PropertyRepository propertyRepository,
                        AccountRepository accountRepository,
                        PostRepository postRepository,
                        ReviewRepository reviewRepository,
                        ConsultationRepository consultationRepository,
                        ContactMessageRepository contactMessageRepository,
                        NewsletterSubscriberRepository newsletterSubscriberRepository,
                        PropertyService propertyService,
                        DtoMapper mapper) {
        this.propertyRepository = propertyRepository;
        this.accountRepository = accountRepository;
        this.postRepository = postRepository;
        this.reviewRepository = reviewRepository;
        this.consultationRepository = consultationRepository;
        this.contactMessageRepository = contactMessageRepository;
        this.newsletterSubscriberRepository = newsletterSubscriberRepository;
        this.propertyService = propertyService;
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
    public PageResponse<PropertyCardDto> properties(String moderation, int page, int perPage) {
        return propertyService.allForAdmin(moderation, page, perPage);
    }

    @Transactional
    public PropertyCardDto moderate(Long id, ModerationRequest req) {
        return propertyService.moderate(id, req);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> accounts() {
        return accountRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(account -> mapper.account(account, propertyRepository.countByAuthorId(account.getId())))
                .toList();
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
