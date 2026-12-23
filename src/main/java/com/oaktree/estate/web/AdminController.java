package com.oaktree.estate.web;

import com.oaktree.estate.domain.Consultation;
import com.oaktree.estate.domain.ContactMessage;
import com.oaktree.estate.domain.NewsletterSubscriber;
import com.oaktree.estate.dto.*;
import com.oaktree.estate.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    public AdminStatsDto stats() {
        return adminService.stats();
    }

    @GetMapping("/properties")
    public PageResponse<PropertyCardDto> properties(
            @RequestParam(required = false) String moderation,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "12") int perPage
    ) {
        return adminService.properties(moderation, page, perPage);
    }

    @PatchMapping("/properties/{id}/moderation")
    public PropertyCardDto moderate(@PathVariable Long id, @Valid @RequestBody ModerationRequest request) {
        return adminService.moderate(id, request);
    }

    @GetMapping("/accounts")
    public List<AccountDto> accounts() {
        return adminService.accounts();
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
}
