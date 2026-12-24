package com.oaktree.estate.service;

import com.oaktree.estate.domain.*;
import com.oaktree.estate.dto.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class DtoMapper {

    private static String fmt(LocalDateTime value) {
        return value == null ? null : value.toString();
    }

    private static String fmt(java.time.LocalDate value) {
        return value == null ? null : value.toString();
    }

    public PropertyTypeDto propertyType(PropertyType type, long count) {
        return new PropertyTypeDto(type.getId(), type.getName(), type.getCode(), type.getSlug(), count);
    }

    public CategoryDto category(Category category, long count) {
        return new CategoryDto(category.getId(), category.getName(), category.getSlug(),
                category.getDescription(), category.getIcon(), count);
    }

    public FeatureDto feature(Feature feature) {
        return new FeatureDto(feature.getId(), feature.getName(), feature.getSlug(), feature.getIcon());
    }

    public CityDto city(City city, long count) {
        State state = city.getState();
        Country country = city.getCountry() != null ? city.getCountry() : (state != null ? state.getCountry() : null);
        return new CityDto(
                city.getId(),
                city.getName(),
                city.getSlug(),
                city.getImageUrl(),
                state != null ? state.getId() : null,
                state != null ? state.getName() : null,
                state != null ? state.getAbbreviation() : null,
                country != null ? country.getId() : null,
                country != null ? country.getName() : null,
                country != null ? country.getCode() : null,
                city.getLatitude(),
                city.getLongitude(),
                count,
                city.isFeatured(),
                fmt(city.getCreatedAt()),
                fmt(city.getUpdatedAt()),
                city.getCreatedBy(),
                city.getUpdatedBy()
        );
    }

    public AgentDto agent(Account account, long propertiesCount) {
        return new AgentDto(
                account.getId(),
                account.getName(),
                account.getUsername(),
                account.getEmail(),
                account.getPhone(),
                account.getAvatarUrl(),
                account.getDescription(),
                account.isFeatured(),
                propertiesCount,
                new ArrayList<>(account.getRoles()),
                fmt(account.getCreatedAt())
        );
    }

    public AccountDto account(Account account, long propertiesCount) {
        return new AccountDto(
                account.getId(),
                account.getFirstName(),
                account.getLastName(),
                account.getName(),
                account.getUsername(),
                account.getEmail(),
                account.getPhone(),
                account.getAvatarUrl(),
                account.getDescription(),
                account.getDob(),
                account.isFeatured(),
                account.getCredits(),
                account.isEnabled(),
                new ArrayList<>(account.getRoles()),
                propertiesCount,
                fmt(account.getCreatedAt())
        );
    }

    public PropertyCardDto card(Property p) {
        List<String> images = p.getImages() == null ? List.of() : new ArrayList<>(p.getImages());
        City city = p.getCity();
        State state = p.getState() != null ? p.getState() : (city != null ? city.getState() : null);
        Country country = p.getCountry() != null ? p.getCountry()
                : (city != null && city.getCountry() != null ? city.getCountry()
                : (state != null ? state.getCountry() : null));
        Category category = p.getCategory();
        PropertyType type = p.getType();
        Account author = p.getAuthor();
        return new PropertyCardDto(
                p.getId(),
                p.getName(),
                p.getSlug(),
                images.isEmpty() ? null : images.get(0),
                images,
                p.getPrice(),
                p.getPeriod(),
                p.getLabel(),
                type != null ? type.getName() : null,
                type != null ? type.getCode() : null,
                category != null ? category.getName() : null,
                category != null ? category.getSlug() : null,
                category != null ? category.getId() : null,
                city != null ? city.getId() : null,
                type != null ? type.getId() : null,
                city != null ? city.getName() : null,
                city != null ? city.getSlug() : null,
                state != null ? state.getId() : null,
                state != null ? state.getName() : null,
                state != null ? state.getAbbreviation() : null,
                country != null ? country.getId() : null,
                country != null ? country.getName() : null,
                country != null ? country.getCode() : null,
                p.getAddress(),
                p.getBedrooms(),
                p.getBathrooms(),
                p.getFloors(),
                p.getSquare(),
                p.getYearBuilt(),
                p.getRating(),
                p.getReviewCount(),
                p.isFeatured(),
                p.isCanInvest(),
                p.isPublished(),
                p.getModeration(),
                author != null ? author.getId() : null,
                author != null ? author.getName() : null,
                author != null ? author.getUsername() : null,
                author != null ? author.getAvatarUrl() : null,
                author != null ? author.getEmail() : null,
                fmt(p.getCreatedAt()),
                fmt(p.getUpdatedAt()),
                p.getCreatedBy(),
                p.getUpdatedBy()
        );
    }

    public PropertyDetailDto detail(Property p, List<ReviewDto> reviews) {
        City city = p.getCity();
        Category category = p.getCategory();
        PropertyType type = p.getType();
        Account author = p.getAuthor();
        List<String> images = p.getImages() == null ? List.of() : new ArrayList<>(p.getImages());
        List<FeatureDto> features = p.getFeatures() == null
                ? List.of()
                : p.getFeatures().stream().map(this::feature).toList();

        long authorCount = 0;
        AgentDto authorDto = author != null ? agent(author, authorCount) : null;

        return new PropertyDetailDto(
                p.getId(),
                p.getName(),
                p.getSlug(),
                p.getDescription(),
                p.getContent(),
                p.getSpace(),
                images,
                p.getPrice(),
                p.getPeriod(),
                p.getLabel(),
                p.getLocation(),
                p.getAddress(),
                type != null ? propertyType(type, 0) : null,
                category != null ? category(category, 0) : null,
                city != null ? city(city, 0) : null,
                p.getBedrooms(),
                p.getBathrooms(),
                p.getFloors(),
                p.getSquare(),
                p.getYearBuilt(),
                p.getLatitude(),
                p.getLongitude(),
                p.getVideoUrl(),
                p.getMapEmbed(),
                p.isFeatured(),
                p.isCanInvest(),
                p.isPublished(),
                p.getModeration(),
                p.getRating(),
                p.getReviewCount(),
                p.getViewCount(),
                authorDto,
                features,
                reviews,
                fmt(p.getCreatedAt()),
                fmt(p.getUpdatedAt()),
                p.getCreatedBy(),
                p.getUpdatedBy()
        );
    }

    public ReviewDto review(Review review) {
        Account account = review.getAccount();
        return new ReviewDto(
                review.getId(),
                account != null ? account.getId() : null,
                review.getStar() == null ? 0 : review.getStar(),
                review.getService(),
                review.getValueRating(),
                review.getLocation(),
                review.getCleanliness(),
                review.getContent(),
                account != null ? account.getName() : "Guest",
                account != null ? account.getAvatarUrl() : null,
                fmt(review.getCreatedAt())
        );
    }

    public PackageDto pkg(PackagePlan p) {
        return new PackageDto(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice() == null ? BigDecimal.ZERO : p.getPrice(),
                p.getCurrency(),
                p.getCredits(),
                p.getDiscount(),
                p.getDurationDays(),
                p.isDefaultPackage(),
                p.isFeatured(),
                p.getFeatures() == null ? List.of() : new ArrayList<>(p.getFeatures())
        );
    }

    public TestimonialDto testimonial(Testimonial t) {
        return new TestimonialDto(t.getId(), t.getName(), t.getPosition(), t.getCompany(),
                t.getContent(), t.getAvatarUrl(), t.getStar());
    }

    public PostCategoryDto postCategory(PostCategory category, long count) {
        return new PostCategoryDto(category.getId(), category.getName(), category.getSlug(),
                category.getDescription(), count);
    }

    public PostCardDto postCard(Post post) {
        PostCategory category = post.getCategory();
        Account author = post.getAuthor();
        return new PostCardDto(
                post.getId(),
                post.getTitle(),
                post.getSlug(),
                post.getDescription(),
                post.getImageUrl(),
                category != null ? category.getName() : null,
                category != null ? category.getSlug() : null,
                author != null ? author.getName() : "Editorial Team",
                author != null ? author.getAvatarUrl() : null,
                fmt(post.getCreatedAt()),
                post.isFeatured()
        );
    }

    public PostDetailDto postDetail(Post post, List<PostCardDto> related) {
        PostCategory category = post.getCategory();
        Account author = post.getAuthor();
        return new PostDetailDto(
                post.getId(),
                post.getTitle(),
                post.getSlug(),
                post.getDescription(),
                post.getContent(),
                post.getImageUrl(),
                category != null ? postCategory(category, 0) : null,
                author != null ? author.getName() : "Editorial Team",
                author != null ? author.getAvatarUrl() : null,
                author != null ? author.getDescription() : null,
                fmt(post.getCreatedAt()),
                post.isFeatured(),
                related
        );
    }

    public PageDto page(Page page) {
        return new PageDto(page.getSlug(), page.getTitle(), page.getDescription(), page.getContent(), page.getImageUrl());
    }

    public TransactionDto transaction(Transaction t) {
        return new TransactionDto(t.getId(), t.getPackageName(), t.getAmount(), t.getCredits(), t.getStatus(), t.getCreatedAt());
    }
}
