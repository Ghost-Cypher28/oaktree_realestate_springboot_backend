package com.oaktree.estate.web;

import com.oaktree.estate.dto.ApiMessage;
import com.oaktree.estate.dto.ConsultRequest;
import com.oaktree.estate.dto.ContactRequest;
import com.oaktree.estate.dto.NewsletterRequest;
import com.oaktree.estate.dto.PageDto;
import com.oaktree.estate.service.ContactService;
import com.oaktree.estate.service.PageService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
public class PublicController {

    private final PageService pageService;
    private final ContactService contactService;

    public PublicController(PageService pageService, ContactService contactService) {
        this.pageService = pageService;
        this.contactService = contactService;
    }

    @GetMapping("/api/pages/{slug}")
    public PageDto page(@PathVariable String slug) {
        return pageService.getBySlug(slug);
    }

    @PostMapping("/api/contact")
    public ApiMessage contact(@Valid @RequestBody ContactRequest request) {
        contactService.submitContact(request);
        return new ApiMessage("Thanks! Your message has been sent — our team will reply within one business day.");
    }

    @PostMapping("/api/consultations")
    public ApiMessage consult(@Valid @RequestBody ConsultRequest request) {
        contactService.submitConsultation(request);
        return new ApiMessage("Your consultation request has been received. The agent will reach out shortly.");
    }

    @PostMapping("/api/newsletter")
    public ApiMessage newsletter(@Valid @RequestBody NewsletterRequest request) {
        contactService.subscribeNewsletter(request);
        return new ApiMessage("You're subscribed! Look out for our next market update.");
    }
}
