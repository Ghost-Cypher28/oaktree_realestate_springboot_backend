package com.oaktree.estate.repository;

import com.oaktree.estate.domain.Feature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Set;

public interface FeatureRepository extends JpaRepository<Feature, Long> {
    List<Feature> findAllByOrderByNameAsc();

    Set<Feature> findBySlugIn(List<String> slugs);
}
