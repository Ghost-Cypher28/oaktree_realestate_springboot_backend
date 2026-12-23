package com.oaktree.estate.repository;

import com.oaktree.estate.domain.Review;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = {"account"})
    List<Review> findByPropertyIdOrderByCreatedAtDesc(Long propertyId);

    Optional<Review> findByAccountIdAndPropertyId(Long accountId, Long propertyId);

    long countByPropertyId(Long propertyId);

    @Query("select coalesce(avg(r.star), 0) from Review r where r.property.id = :propertyId")
    Double averageStar(@Param("propertyId") Long propertyId);
}
