package com.oaktree.estate.web;

import com.oaktree.estate.dto.*;
import com.oaktree.estate.service.HomeService;
import com.oaktree.estate.service.SettingsService;
import com.oaktree.estate.service.TaxonomyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
public class HomeController {

    private final HomeService homeService;
    private final SettingsService settingsService;
    private final TaxonomyService taxonomyService;

    public HomeController(HomeService homeService, SettingsService settingsService, TaxonomyService taxonomyService) {
        this.homeService = homeService;
        this.settingsService = settingsService;
        this.taxonomyService = taxonomyService;
    }

    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of("status", "ok", "service", "oaktree-estate-api", "timestamp", Instant.now().toString());
    }

    @GetMapping("/api/home")
    public HomeResponse home() {
        return homeService.getHome();
    }

    @GetMapping("/api/site-settings")
    public SiteSettingsDto siteSettings() {
        return settingsService.get();
    }

    @GetMapping("/api/property-types")
    public List<PropertyTypeDto> propertyTypes() {
        return taxonomyService.propertyTypes();
    }

    @GetMapping("/api/categories")
    public List<CategoryDto> categories() {
        return taxonomyService.categories();
    }

    @GetMapping("/api/features")
    public List<FeatureDto> features() {
        return taxonomyService.features();
    }

    @GetMapping("/api/packages")
    public List<PackageDto> packages() {
        return taxonomyService.packages();
    }

    @GetMapping("/api/testimonials")
    public List<TestimonialDto> testimonials() {
        return taxonomyService.testimonials();
    }
}
