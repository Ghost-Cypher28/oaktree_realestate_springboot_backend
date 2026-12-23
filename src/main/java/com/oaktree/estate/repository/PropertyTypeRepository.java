package com.oaktree.estate.repository;

import com.oaktree.estate.domain.PropertyType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PropertyTypeRepository extends JpaRepository<PropertyType, Long> {
    Optional<PropertyType> findByCode(String code);

    Optional<PropertyType> findBySlug(String slug);

    List<PropertyType> findAllByOrderBySortOrderAsc();
}
