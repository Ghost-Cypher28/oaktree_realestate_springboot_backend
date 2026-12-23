package com.oaktree.estate.service;

import com.oaktree.estate.dto.*;
import com.oaktree.estate.repository.CategoryRepository;
import com.oaktree.estate.repository.FeatureRepository;
import com.oaktree.estate.repository.PackagePlanRepository;
import com.oaktree.estate.repository.PostCategoryRepository;
import com.oaktree.estate.repository.PostRepository;
import com.oaktree.estate.repository.PropertyRepository;
import com.oaktree.estate.repository.PropertyTypeRepository;
import com.oaktree.estate.repository.TestimonialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TaxonomyService {

    private final PropertyTypeRepository typeRepository;
    private final CategoryRepository categoryRepository;
    private final FeatureRepository featureRepository;
    private final PackagePlanRepository packageRepository;
    private final TestimonialRepository testimonialRepository;
    private final PostCategoryRepository postCategoryRepository;
    private final PostRepository postRepository;
    private final PropertyRepository propertyRepository;
    private final DtoMapper mapper;

    public TaxonomyService(PropertyTypeRepository typeRepository,
                           CategoryRepository categoryRepository,
                           FeatureRepository featureRepository,
                           PackagePlanRepository packageRepository,
                           TestimonialRepository testimonialRepository,
                           PostCategoryRepository postCategoryRepository,
                           PostRepository postRepository,
                           PropertyRepository propertyRepository,
                           DtoMapper mapper) {
        this.typeRepository = typeRepository;
        this.categoryRepository = categoryRepository;
        this.featureRepository = featureRepository;
        this.packageRepository = packageRepository;
        this.testimonialRepository = testimonialRepository;
        this.postCategoryRepository = postCategoryRepository;
        this.postRepository = postRepository;
        this.propertyRepository = propertyRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PropertyTypeDto> propertyTypes() {
        return typeRepository.findAllByOrderBySortOrderAsc().stream()
                .map(type -> mapper.propertyType(type,
                        propertyRepository.countByTypeIdAndPublishedTrueAndModeration(type.getId(), "approved")))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> categories() {
        return categoryRepository.findAllByOrderBySortOrderAsc().stream()
                .map(category -> mapper.category(category,
                        propertyRepository.countByCategoryIdAndPublishedTrueAndModeration(category.getId(), "approved")))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeatureDto> features() {
        return featureRepository.findAllByOrderByNameAsc().stream().map(mapper::feature).toList();
    }

    @Transactional(readOnly = true)
    public List<PackageDto> packages() {
        return packageRepository.findAllByOrderBySortOrderAsc().stream().map(mapper::pkg).toList();
    }

    @Transactional(readOnly = true)
    public List<TestimonialDto> testimonials() {
        return testimonialRepository.findAllByOrderBySortOrderAsc().stream().map(mapper::testimonial).toList();
    }

    @Transactional(readOnly = true)
    public List<PostCategoryDto> postCategories() {
        return postCategoryRepository.findAll().stream()
                .map(category -> mapper.postCategory(category,
                        postRepository.countByCategoryIdAndPublishedTrue(category.getId())))
                .toList();
    }
}
