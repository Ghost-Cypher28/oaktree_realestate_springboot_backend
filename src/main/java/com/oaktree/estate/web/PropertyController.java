package com.oaktree.estate.web;

import com.oaktree.estate.dto.PageResponse;
import com.oaktree.estate.dto.PropertyCardDto;
import com.oaktree.estate.dto.PropertyDetailDto;
import com.oaktree.estate.dto.ReviewDto;
import com.oaktree.estate.dto.ReviewRequest;
import com.oaktree.estate.security.AccountPrincipal;
import com.oaktree.estate.service.PropertyFilter;
import com.oaktree.estate.service.PropertyService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @GetMapping
    public PageResponse<PropertyCardDto> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer bedrooms,
            @RequestParam(required = false) Integer bathrooms,
            @RequestParam(required = false) Integer minSquare,
            @RequestParam(required = false) Integer maxSquare,
            @RequestParam(required = false) List<String> features,
            @RequestParam(required = false) List<Long> ids,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(required = false) Boolean canInvest,
            @RequestParam(required = false) String author,
            @RequestParam(required = false, defaultValue = "latest") String sort,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "9") int perPage
    ) {
        PropertyFilter filter = new PropertyFilter(keyword, type, category, city, state, country,
                minPrice, maxPrice, bedrooms, bathrooms, minSquare, maxSquare,
                features, ids, featured, canInvest, author, sort, page, perPage);
        return propertyService.search(filter);
    }

    @GetMapping("/{slug}")
    public PropertyDetailDto detail(@PathVariable String slug) {
        return propertyService.getBySlug(slug);
    }

    @GetMapping("/{slug}/similar")
    public List<PropertyCardDto> similar(@PathVariable String slug,
                                         @RequestParam(required = false, defaultValue = "4") int limit) {
        return propertyService.similar(slug, limit);
    }

    @PostMapping("/{slug}/reviews")
    public ReviewDto addReview(@PathVariable String slug,
                               @AuthenticationPrincipal AccountPrincipal principal,
                               @Valid @RequestBody ReviewRequest request) {
        return propertyService.addReview(slug, principal.getId(), request);
    }
}
