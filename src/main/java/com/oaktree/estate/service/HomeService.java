package com.oaktree.estate.service;

import com.oaktree.estate.domain.Account;
import com.oaktree.estate.domain.City;
import com.oaktree.estate.dto.*;
import com.oaktree.estate.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

@Service
public class HomeService {

    private final SettingsService settingsService;
    private final PropertyRepository propertyRepository;
    private final CityRepository cityRepository;
    private final AccountRepository accountRepository;
    private final PostRepository postRepository;
    private final TaxonomyService taxonomyService;
    private final LocationService locationService;
    private final DtoMapper mapper;

    public HomeService(SettingsService settingsService,
                       PropertyRepository propertyRepository,
                       CityRepository cityRepository,
                       AccountRepository accountRepository,
                       PostRepository postRepository,
                       TaxonomyService taxonomyService,
                       LocationService locationService,
                       DtoMapper mapper) {
        this.settingsService = settingsService;
        this.propertyRepository = propertyRepository;
        this.cityRepository = cityRepository;
        this.accountRepository = accountRepository;
        this.postRepository = postRepository;
        this.taxonomyService = taxonomyService;
        this.locationService = locationService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public HomeResponse getHome() {
        SiteSettingsDto settings = settingsService.get();

        List<PropertyCardDto> featured = propertyRepository
                .findByFeaturedTrueAndPublishedTrueOrderByCreatedAtDesc(PageRequest.of(0, 6))
                .stream()
                .filter(p -> "approved".equals(p.getModeration()))
                .map(mapper::card)
                .toList();

        List<CityDto> featuredCities = locationService.featuredCities().stream().limit(6).toList();

        List<AgentDto> featuredAgents = accountRepository.findByRolesContainingAndFeaturedTrue("AGENT").stream()
                .map(account -> mapper.agent(account, propertyRepository
                        .countByAuthorIdAndPublishedTrueAndModeration(account.getId(), "approved")))
                .sorted(Comparator.comparingLong(AgentDto::propertiesCount).reversed()
                        .thenComparing(AgentDto::name))
                .limit(4)
                .toList();

        long totalProperties = propertyRepository.countByPublishedTrueAndModeration("approved");
        long forSale = propertyRepository.countByPublishedTrueAndTypeCodeAndModeration("sale", "approved");
        long forRent = propertyRepository.countByPublishedTrueAndTypeCodeAndModeration("rent", "approved");
        long totalAgents = accountRepository.countByRolesContaining("AGENT");
        long happyClients = accountRepository.count();
        long totalCities = cityRepository.count();
        Double avgSale = propertyRepository.averagePriceByType("sale");
        BigDecimal averageSalePrice = BigDecimal.valueOf(avgSale == null ? 0 : avgSale).setScale(0, RoundingMode.HALF_UP);

        HomeResponse.HeroDto hero = new HomeResponse.HeroDto(
                settings.heroEyebrow(),
                settings.heroTitle(),
                settings.heroSubtitle(),
                settings.heroImage(),
                List.of("Verified listings", "Local expert agents", "Transparent pricing")
        );

        HomeResponse.StatsDto stats = new HomeResponse.StatsDto(
                totalProperties, forSale, forRent, totalAgents, happyClients, totalCities, averageSalePrice);

        List<HomeResponse.StepDto> steps = List.of(
                new HomeResponse.StepDto(1, "search", "Evaluate Property",
                        "Explore verified homes and filter by location, budget and lifestyle to shortlist the places that fit."),
                new HomeResponse.StepDto(2, "users", "Meet Your Agent",
                        "Connect with a local OakTree expert who knows the neighbourhood, the pricing and the process."),
                new HomeResponse.StepDto(3, "key", "Close The Deal",
                        "We handle viewings, paperwork and negotiation so you can move in — or hand over the keys — with confidence.")
        );

        return new HomeResponse(
                hero,
                stats,
                featured,
                featuredCities,
                featuredAgents,
                taxonomyService.testimonials(),
                taxonomyService.packages(),
                postRepository.findTop3ByPublishedTrueOrderByCreatedAtDesc().stream().map(mapper::postCard).toList(),
                steps,
                taxonomyService.propertyTypes(),
                taxonomyService.categories()
        );
    }
}
