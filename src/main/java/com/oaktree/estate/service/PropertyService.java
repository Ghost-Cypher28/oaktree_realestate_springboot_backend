package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.common.AuditContext;
import com.oaktree.estate.common.SlugUtils;
import com.oaktree.estate.domain.*;
import com.oaktree.estate.dto.*;
import com.oaktree.estate.repository.*;
import com.oaktree.estate.security.AccountPrincipal;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class PropertyService {

    private static final String DEFAULT_IMAGE = "/images/properties/prop-01.jpg";
    private static final List<String> ALLOWED_PERIODS = List.of("day", "week", "month", "year");

    private final PropertyRepository propertyRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final PropertyTypeRepository typeRepository;
    private final CityRepository cityRepository;
    private final StateRepository stateRepository;
    private final CountryRepository countryRepository;
    private final FeatureRepository featureRepository;
    private final ReviewRepository reviewRepository;
    private final ConsultationRepository consultationRepository;
    private final ActivityLogService activityLogService;
    private final DtoMapper mapper;

    public PropertyService(PropertyRepository propertyRepository,
                           AccountRepository accountRepository,
                           CategoryRepository categoryRepository,
                           PropertyTypeRepository typeRepository,
                           CityRepository cityRepository,
                           StateRepository stateRepository,
                           CountryRepository countryRepository,
                           FeatureRepository featureRepository,
                           ReviewRepository reviewRepository,
                           ConsultationRepository consultationRepository,
                           ActivityLogService activityLogService,
                           DtoMapper mapper) {
        this.propertyRepository = propertyRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.typeRepository = typeRepository;
        this.cityRepository = cityRepository;
        this.stateRepository = stateRepository;
        this.countryRepository = countryRepository;
        this.featureRepository = featureRepository;
        this.reviewRepository = reviewRepository;
        this.consultationRepository = consultationRepository;
        this.activityLogService = activityLogService;
        this.mapper = mapper;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Transactional(readOnly = true)
    public PageResponse<PropertyCardDto> search(PropertyFilter f) {
        int page = Math.max(1, f.page());
        int perPage = Math.min(48, Math.max(1, f.perPage()));
        if (f.ids() != null && f.ids().isEmpty()) {
            return PageResponse.of(List.of(), page, perPage, 0);
        }

        Specification<Property> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("published")));
            predicates.add(cb.equal(root.get("moderation"), "approved"));

            Join<Property, City> cityJoin = root.join("city", JoinType.LEFT);
            Join<City, State> stateJoin = cityJoin.join("state", JoinType.LEFT);
            Join<Property, Category> categoryJoin = root.join("category", JoinType.LEFT);
            Join<Property, PropertyType> typeJoin = root.join("type", JoinType.LEFT);
            Join<Property, Account> authorJoin = root.join("author", JoinType.LEFT);

            if (hasText(f.keyword())) {
                String pattern = "%" + f.keyword().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("name")), pattern),
                        cb.like(cb.lower(root.<String>get("address")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.<String>get("description"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(cityJoin.<String>get("name"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(categoryJoin.<String>get("name"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(stateJoin.<String>get("abbreviation"), "")), pattern)
                ));
            }
            if (hasText(f.type())) {
                String type = f.type().trim().toLowerCase(Locale.ROOT);
                predicates.add(cb.or(
                        cb.equal(cb.lower(typeJoin.<String>get("code")), type),
                        cb.equal(cb.lower(typeJoin.<String>get("slug")), type)
                ));
            }
            if (hasText(f.category())) {
                predicates.add(cb.equal(cb.lower(categoryJoin.<String>get("slug")), f.category().trim().toLowerCase(Locale.ROOT)));
            }
            if (hasText(f.city())) {
                predicates.add(cb.equal(cb.lower(cityJoin.<String>get("slug")), f.city().trim().toLowerCase(Locale.ROOT)));
            }
            if (hasText(f.state())) {
                String state = f.state().trim().toLowerCase(Locale.ROOT);
                predicates.add(cb.or(
                        cb.equal(cb.lower(cb.coalesce(stateJoin.<String>get("abbreviation"), "")), state),
                        cb.equal(cb.lower(cb.coalesce(stateJoin.<String>get("name"), "")), state)
                ));
            }
            if (hasText(f.country())) {
                String country = f.country().trim().toLowerCase(Locale.ROOT);
                Join<Property, Country> countryJoin = root.join("country", JoinType.LEFT);
                Join<State, Country> stateCountryJoin = stateJoin.join("country", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.equal(cb.lower(cb.coalesce(countryJoin.<String>get("code"), "")), country),
                        cb.equal(cb.lower(cb.coalesce(countryJoin.<String>get("name"), "")), country),
                        cb.equal(cb.lower(cb.coalesce(stateCountryJoin.<String>get("code"), "")), country),
                        cb.equal(cb.lower(cb.coalesce(stateCountryJoin.<String>get("name"), "")), country)
                ));
            }
            if (f.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), f.minPrice()));
            }
            if (f.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), f.maxPrice()));
            }
            if (f.bedrooms() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("bedrooms"), f.bedrooms()));
            }
            if (f.bathrooms() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("bathrooms"), f.bathrooms()));
            }
            if (f.minSquare() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("square"), f.minSquare()));
            }
            if (f.maxSquare() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("square"), f.maxSquare()));
            }
            if (f.ids() != null) {
                predicates.add(root.get("id").in(f.ids()));
            }
            if (f.featured() != null) {
                predicates.add(f.featured() ? cb.isTrue(root.get("featured")) : cb.isFalse(root.get("featured")));
            }
            if (f.canInvest() != null) {
                predicates.add(f.canInvest() ? cb.isTrue(root.get("canInvest")) : cb.isFalse(root.get("canInvest")));
            }
            if (hasText(f.author())) {
                predicates.add(cb.equal(cb.lower(authorJoin.<String>get("username")), f.author().trim().toLowerCase(Locale.ROOT)));
            }
            if (f.features() != null) {
                for (String slug : f.features()) {
                    if (!hasText(slug)) {
                        continue;
                    }
                    Subquery<Long> sub = query.subquery(Long.class);
                    Root<Property> subRoot = sub.from(Property.class);
                    Join<Property, Feature> featureJoin = subRoot.join("features");
                    sub.select(subRoot.get("id")).where(
                            cb.equal(subRoot.get("id"), root.get("id")),
                            cb.equal(featureJoin.<String>get("slug"), slug.trim())
                    );
                    predicates.add(cb.exists(sub));
                }
            }

            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                String sort = f.sort() == null ? "latest" : f.sort().trim().toLowerCase(Locale.ROOT);
                switch (sort) {
                    case "price_asc" -> query.orderBy(cb.asc(root.get("price")));
                    case "price_desc" -> query.orderBy(cb.desc(root.get("price")));
                    case "rating" -> query.orderBy(cb.desc(root.get("rating")), cb.desc(root.get("reviewCount")));
                    case "popular" -> query.orderBy(cb.desc(root.get("viewCount")));
                    case "oldest" -> query.orderBy(cb.asc(root.get("createdAt")));
                    default -> query.orderBy(cb.desc(root.get("featured")), cb.desc(root.get("createdAt")));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Property> result = propertyRepository.findAll(spec, PageRequest.of(page - 1, perPage));
        return PageResponse.of(result.getContent().stream().map(mapper::card).toList(),
                page, perPage, result.getTotalElements());
    }

    @Transactional
    public PropertyDetailDto getBySlug(String slug) {
        Property property = propertyRepository.findBySlug(slug)
                .orElseThrow(() -> ApiException.notFound("Property not found."));
        if (!property.isPublished() || !"approved".equals(property.getModeration())) {
            throw ApiException.notFound("Property not found.");
        }
        property.setViewCount(property.getViewCount() + 1);
        propertyRepository.save(property);
        List<ReviewDto> reviews = reviewRepository.findByPropertyIdOrderByCreatedAtDesc(property.getId())
                .stream().map(mapper::review).toList();
        return mapper.detail(property, reviews);
    }

    @Transactional(readOnly = true)
    public List<PropertyCardDto> similar(String slug, int limit) {
        Property property = propertyRepository.findBySlug(slug)
                .orElseThrow(() -> ApiException.notFound("Property not found."));
        if (!property.isPublished() || !"approved".equals(property.getModeration())) {
            throw ApiException.notFound("Property not found.");
        }
        long cityId = property.getCity() != null ? property.getCity().getId() : -1L;
        long categoryId = property.getCategory() != null ? property.getCategory().getId() : -1L;
        int size = Math.min(8, Math.max(1, limit));
        return propertyRepository.findSimilar(property.getId(), cityId, categoryId, PageRequest.of(0, size))
                .stream()
                .filter(p -> "approved".equals(p.getModeration()))
                .map(mapper::card)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PropertyCardDto> getByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Long> limited = ids.stream().filter(Objects::nonNull).distinct().limit(50).toList();
        if (limited.isEmpty()) {
            return List.of();
        }
        return propertyRepository.findPublishedByIds(limited).stream()
                .filter(p -> "approved".equals(p.getModeration()))
                .map(mapper::card)
                .toList();
    }

    private Category requireCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> ApiException.badRequest("Selected category was not found."));
    }

    private PropertyType requireType(Long id) {
        return typeRepository.findById(id)
                .orElseThrow(() -> ApiException.badRequest("Selected property type was not found."));
    }

    private City requireCity(Long id) {
        return cityRepository.findById(id)
                .orElseThrow(() -> ApiException.badRequest("Selected city was not found."));
    }

    private State resolveState(PropertyRequest req, City city) {
        State cityState = city.getState();
        if (req.stateId() != null) {
            State requested = stateRepository.findById(req.stateId())
                    .orElseThrow(() -> ApiException.badRequest("Selected state was not found."));
            if (cityState != null && !cityState.getId().equals(requested.getId())) {
                throw ApiException.badRequest("Selected city does not belong to the selected state.");
            }
            return requested;
        }
        return cityState;
    }

    private Country resolveCountry(PropertyRequest req, City city, State state) {
        Country base = state != null && state.getCountry() != null ? state.getCountry() : city.getCountry();
        if (req.countryId() != null) {
            Country requested = countryRepository.findById(req.countryId())
                    .orElseThrow(() -> ApiException.badRequest("Selected country was not found."));
            if (base != null && !base.getId().equals(requested.getId())) {
                throw ApiException.badRequest("Selected location does not belong to the selected country.");
            }
            return requested;
        }
        return base;
    }

    private String normalizePeriod(String period, String typeCode, boolean applyRentDefault) {
        if (hasText(period)) {
            String normalized = period.trim().toLowerCase(Locale.ROOT);
            if (!ALLOWED_PERIODS.contains(normalized)) {
                throw ApiException.badRequest("Rental period must be day, week, month or year.");
            }
            return normalized;
        }
        if (applyRentDefault && "rent".equalsIgnoreCase(typeCode)) {
            return "month";
        }
        return null;
    }

    private List<String> sanitizeImages(List<String> images) {
        if (images == null) {
            return new ArrayList<>();
        }
        return images.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(url -> !url.isEmpty()
                        && (url.startsWith("/images/") || url.startsWith("https://") || url.startsWith("http://")))
                .map(url -> url.length() > 480 ? url.substring(0, 480) : url)
                .distinct()
                .limit(12)
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
    }

    private String safeUrl(String value) {
        if (!hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return trimmed.length() > 480 ? trimmed.substring(0, 480) : trimmed;
        }
        return null;
    }

    private String uniqueSlug(String name, Long excludeId) {
        String base = SlugUtils.slugify(name);
        if (base.isEmpty()) {
            base = "property";
        }
        String candidate = base;
        int suffix = 2;
        while (excludeId == null ? propertyRepository.existsBySlug(candidate)
                : propertyRepository.existsBySlugAndIdNot(candidate, excludeId)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private void applyRequest(Property property, PropertyRequest req, Category category, PropertyType type,
                              City city, boolean isCreate) {
        property.setName(req.name().trim());
        property.setDescription(req.description().trim());
        property.setContent(hasText(req.content()) ? req.content().trim() : req.description().trim());
        property.setSpace(hasText(req.space()) ? req.space().trim() : null);
        property.setCategory(category);
        property.setType(type);
        property.setCity(city);
        State state = resolveState(req, city);
        Country country = resolveCountry(req, city, state);
        property.setState(state);
        property.setCountry(country);
        String location = city.getName();
        if (state != null && hasText(state.getAbbreviation())) {
            location = location + ", " + state.getAbbreviation();
        } else if (state != null && hasText(state.getName())) {
            location = location + ", " + state.getName();
        }
        property.setLocation(location);
        property.setAddress(req.address().trim());
        property.setPrice(req.price());
        property.setPeriod(normalizePeriod(req.period(), type.getCode(), true));
        property.setBedrooms(req.bedrooms());
        property.setBathrooms(req.bathrooms());
        property.setFloors(req.floors());
        property.setSquare(req.square());
        if (req.yearBuilt() != null) {
            if (req.yearBuilt() < 1800 || req.yearBuilt() > 2100) {
                throw ApiException.badRequest("Year built must be between 1800 and 2100.");
            }
            property.setYearBuilt(req.yearBuilt());
        } else {
            property.setYearBuilt(null);
        }
        property.setLatitude(req.latitude());
        property.setLongitude(req.longitude());
        property.setLabel(hasText(req.label()) ? req.label().trim() : null);
        property.setVideoUrl(safeUrl(req.videoUrl()));
        property.setMapEmbed(safeUrl(req.mapEmbed()));
        property.setCanInvest(Boolean.TRUE.equals(req.canInvest()));

        if (req.images() != null) {
            List<String> cleaned = sanitizeImages(req.images());
            property.setImages(cleaned.isEmpty() ? new ArrayList<>(List.of(DEFAULT_IMAGE)) : cleaned);
        } else if (isCreate || property.getImages() == null || property.getImages().isEmpty()) {
            property.setImages(new ArrayList<>(List.of(DEFAULT_IMAGE)));
        }

        if (req.featureSlugs() != null) {
            property.setFeatures(new LinkedHashSet<>(featureRepository.findBySlugIn(
                    req.featureSlugs().stream().filter(PropertyService::hasText)
                            .map(String::trim).distinct().toList())));
        }
    }

    @Transactional
    public PropertyCardDto create(Long accountId, boolean isAdmin, PropertyRequest req) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> ApiException.notFound("Account not found."));

        if (!isAdmin) {
            if (account.getCredits() <= 0) {
                throw ApiException.badRequest("You don't have enough listing credits. Choose a package to add more.");
            }
            account.setCredits(account.getCredits() - 1);
            AuditContext.touch(account);
            accountRepository.save(account);
        }

        Category category = requireCategory(req.categoryId());
        PropertyType type = requireType(req.typeId());
        City city = requireCity(req.cityId());

        Property property = Property.builder()
                .slug(uniqueSlug(req.name(), null))
                .author(account)
                .featured(isAdmin && Boolean.TRUE.equals(req.featured()))
                .canInvest(false)
                .published(req.published() == null || req.published())
                .moderation(isAdmin ? "approved" : "pending")
                .rating(BigDecimal.ZERO)
                .reviewCount(0)
                .viewCount(0)
                .build();
        applyRequest(property, req, category, type, city, true);
        return mapper.card(propertyRepository.save(property));
    }

    @Transactional
    public PropertyCardDto update(Long id, AccountPrincipal principal, PropertyRequest req) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Property not found."));
        boolean isAdmin = principal.hasRole("ADMIN");
        boolean isOwner = property.getAuthor() != null && property.getAuthor().getId().equals(principal.getId());
        if (!isAdmin && !isOwner) {
            throw ApiException.forbidden("You can only edit your own properties.");
        }

        Category category = requireCategory(req.categoryId());
        PropertyType type = requireType(req.typeId());
        City city = requireCity(req.cityId());

        String newName = req.name().trim();
        if (!newName.equals(property.getName())) {
            property.setSlug(uniqueSlug(newName, property.getId()));
        }
        applyRequest(property, req, category, type, city, false);
        if (isAdmin) {
            property.setFeatured(Boolean.TRUE.equals(req.featured()));
            if (req.published() != null) {
                property.setPublished(req.published());
            }
        } else {
            property.setModeration("pending");
            if (req.published() != null) {
                property.setPublished(req.published());
            }
        }
        AuditContext.touch(property);
        return mapper.card(propertyRepository.save(property));
    }

    @Transactional
    public void delete(Long id, AccountPrincipal principal) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Property not found."));
        boolean isAdmin = principal.hasRole("ADMIN");
        boolean isOwner = property.getAuthor() != null && property.getAuthor().getId().equals(principal.getId());
        if (!isAdmin && !isOwner) {
            throw ApiException.forbidden("You can only delete your own properties.");
        }
        reviewRepository.deleteAll(reviewRepository.findByPropertyIdOrderByCreatedAtDesc(id));
        consultationRepository.deleteByPropertyId(id);
        propertyRepository.delete(property);
        activityLogService.log("property.deleted", "Deleted property #" + id + " (" + property.getName() + ").");
    }

    @Transactional(readOnly = true)
    public PropertyDetailDto ownedDetail(Long id, AccountPrincipal principal) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Property not found."));
        boolean isAdmin = principal.hasRole("ADMIN");
        boolean isOwner = property.getAuthor() != null && property.getAuthor().getId().equals(principal.getId());
        if (!isAdmin && !isOwner) {
            throw ApiException.forbidden("You can only view your own properties here.");
        }
        List<ReviewDto> reviews = reviewRepository.findByPropertyIdOrderByCreatedAtDesc(property.getId())
                .stream().map(mapper::review).toList();
        return mapper.detail(property, reviews);
    }

    @Transactional(readOnly = true)
    public PageResponse<PropertyCardDto> myProperties(Long accountId, int page, int perPage) {
        int normalizedPage = Math.max(1, page);
        int normalizedPerPage = Math.min(48, Math.max(1, perPage));
        Page<Property> result = propertyRepository.findByAuthorIdOrderByCreatedAtDesc(
                accountId, PageRequest.of(normalizedPage - 1, normalizedPerPage));
        return PageResponse.of(result.getContent().stream().map(mapper::card).toList(),
                normalizedPage, normalizedPerPage, result.getTotalElements());
    }

    @Transactional
    public ReviewDto addReview(String slug, Long accountId, ReviewRequest req) {
        Property property = propertyRepository.findBySlug(slug)
                .orElseThrow(() -> ApiException.notFound("Property not found."));
        if (!property.isPublished() || !"approved".equals(property.getModeration())) {
            throw ApiException.notFound("Property not found.");
        }
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> ApiException.notFound("Account not found."));
        reviewRepository.findByAccountIdAndPropertyId(accountId, property.getId()).ifPresent(existing -> {
            throw ApiException.conflict("You have already reviewed this property.");
        });

        Review review = Review.builder()
                .account(account)
                .property(property)
                .star(req.star())
                .service(req.service())
                .valueRating(req.value())
                .location(req.location())
                .cleanliness(req.cleanliness())
                .content(req.content().trim())
                .build();
        Review saved = reviewRepository.save(review);

        long count = reviewRepository.countByPropertyId(property.getId());
        Double average = reviewRepository.averageStar(property.getId());
        BigDecimal rating = BigDecimal.valueOf(average == null ? 0 : average).setScale(1, RoundingMode.HALF_UP);
        property.setRating(rating);
        property.setReviewCount((int) count);
        propertyRepository.save(property);

        return mapper.review(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<PropertyCardDto> allForAdmin(String moderation, String keyword, String sort, int page, int perPage) {
        int normalizedPage = Math.max(1, page);
        int normalizedPerPage = Math.min(48, Math.max(1, perPage));
        List<PropertyCardDto> cards = propertyRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(mapper::card).toList();

        String moderationFilter = hasText(moderation) ? moderation.trim().toLowerCase(Locale.ROOT) : "all";
        if (!"all".equals(moderationFilter)) {
            cards = cards.stream()
                    .filter(card -> moderationFilter.equals(card.moderation()))
                    .toList();
        }
        if (hasText(keyword)) {
            String needle = keyword.trim().toLowerCase(Locale.ROOT);
            cards = cards.stream()
                    .filter(card -> containsIgnoreCase(card.name(), needle)
                            || containsIgnoreCase(card.address(), needle)
                            || containsIgnoreCase(card.cityName(), needle)
                            || containsIgnoreCase(card.categoryName(), needle)
                            || containsIgnoreCase(card.stateAbbreviation(), needle)
                            || containsIgnoreCase(card.authorName(), needle)
                            || containsIgnoreCase(card.slug(), needle)
                            || ("#" + card.id()).equals(needle))
                    .toList();
        }

        String sortKey = hasText(sort) ? sort.trim().toLowerCase(Locale.ROOT) : "latest";
        Comparator<PropertyCardDto> comparator = switch (sortKey) {
            case "oldest" -> Comparator.comparing(PropertyCardDto::createdAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case "price_asc" -> Comparator.comparing(PropertyCardDto::price, Comparator.nullsLast(Comparator.naturalOrder()));
            case "price_desc" -> Comparator.comparing(PropertyCardDto::price, Comparator.nullsLast(Comparator.reverseOrder()));
            case "name_asc" -> Comparator.comparing(PropertyCardDto::name, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            default -> Comparator.comparing(PropertyCardDto::createdAt, Comparator.nullsLast(Comparator.reverseOrder()));
        };
        List<PropertyCardDto> sorted = cards.stream().sorted(comparator).toList();

        long total = sorted.size();
        int from = Math.min(sorted.size(), (normalizedPage - 1) * normalizedPerPage);
        int to = Math.min(sorted.size(), from + normalizedPerPage);
        return PageResponse.of(sorted.subList(from, to), normalizedPage, normalizedPerPage, total);
    }

    private static boolean containsIgnoreCase(String value, String lowerNeedle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    @Transactional
    public PropertyCardDto moderate(Long id, ModerationRequest req) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Property not found."));
        property.setModeration(req.moderation());
        if (req.featured() != null) {
            property.setFeatured(req.featured());
        }
        if (req.published() != null) {
            property.setPublished(req.published());
        }
        AuditContext.touch(property);
        return mapper.card(propertyRepository.save(property));
    }
}
