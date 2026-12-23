package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.domain.Consultation;
import com.oaktree.estate.domain.ContactMessage;
import com.oaktree.estate.domain.NewsletterSubscriber;
import com.oaktree.estate.domain.Property;
import com.oaktree.estate.dto.ConsultRequest;
import com.oaktree.estate.dto.ContactRequest;
import com.oaktree.estate.dto.NewsletterRequest;
import com.oaktree.estate.repository.AccountRepository;
import com.oaktree.estate.repository.ConsultationRepository;
import com.oaktree.estate.repository.ContactMessageRepository;
import com.oaktree.estate.repository.NewsletterSubscriberRepository;
import com.oaktree.estate.repository.PropertyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ContactService {

    private final ContactMessageRepository contactMessageRepository;
    private final ConsultationRepository consultationRepository;
    private final NewsletterSubscriberRepository newsletterSubscriberRepository;
    private final PropertyRepository propertyRepository;
    private final AccountRepository accountRepository;

    public ContactService(ContactMessageRepository contactMessageRepository,
                          ConsultationRepository consultationRepository,
                          NewsletterSubscriberRepository newsletterSubscriberRepository,
                          PropertyRepository propertyRepository,
                          AccountRepository accountRepository) {
        this.contactMessageRepository = contactMessageRepository;
        this.consultationRepository = consultationRepository;
        this.newsletterSubscriberRepository = newsletterSubscriberRepository;
        this.propertyRepository = propertyRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public void submitContact(ContactRequest req) {
        contactMessageRepository.save(ContactMessage.builder()
                .name(req.name().trim())
                .email(req.email().trim().toLowerCase())
                .phone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim())
                .subject(req.subject() == null || req.subject().isBlank() ? "General enquiry" : req.subject().trim())
                .content(req.content().trim())
                .status("new")
                .createdAt(LocalDateTime.now())
                .build());
    }

    @Transactional
    public void submitConsultation(ConsultRequest req) {
        Property property = null;
        if (req.propertyId() != null) {
            property = propertyRepository.findById(req.propertyId())
                    .orElseThrow(() -> ApiException.badRequest("The selected property no longer exists."));
        }
        var agent = req.agentId() == null ? null : accountRepository.findById(req.agentId()).orElse(null);

        consultationRepository.save(Consultation.builder()
                .name(req.name().trim())
                .email(req.email().trim().toLowerCase())
                .phone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim())
                .subject(req.subject() == null || req.subject().isBlank() ? "Property consultation" : req.subject().trim())
                .message(req.message().trim())
                .property(property)
                .agent(agent)
                .createdAt(LocalDateTime.now())
                .build());
    }

    @Transactional
    public void subscribeNewsletter(NewsletterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (!newsletterSubscriberRepository.existsByEmailIgnoreCase(email)) {
            newsletterSubscriberRepository.save(NewsletterSubscriber.builder()
                    .email(email)
                    .createdAt(LocalDateTime.now())
                    .build());
        }
    }
}
