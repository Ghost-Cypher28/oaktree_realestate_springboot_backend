package com.oaktree.estate.repository;

import com.oaktree.estate.domain.Property;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PropertyRepository extends JpaRepository<Property, Long>, JpaSpecificationExecutor<Property> {

    @EntityGraph(attributePaths = {"city", "city.state", "category", "type", "author"})
    Optional<Property> findBySlug(String slug);

    @EntityGraph(attributePaths = {"city", "city.state", "category", "type", "author"})
    Optional<Property> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"city", "category", "type", "author"})
    List<Property> findByFeaturedTrueAndPublishedTrueOrderByCreatedAtDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"city", "city.state", "category", "type", "author"})
    Page<Property> findByAuthorIdOrderByCreatedAtDesc(Long authorId, Pageable pageable);

    long countByAuthorId(Long authorId);

    long countByPublishedTrue();

    long countByModeration(String moderation);

    @Query("select p from Property p where p.published = true and p.id <> :id and " +
            "(p.city.id = :cityId or p.category.id = :categoryId) order by p.featured desc, p.rating desc")
    List<Property> findSimilar(@Param("id") Long id, @Param("cityId") Long cityId,
                               @Param("categoryId") Long categoryId, Pageable pageable);

    @Query("select p from Property p where p.id in :ids and p.published = true")
    List<Property> findPublishedByIds(@Param("ids") List<Long> ids);

    @Query("select coalesce(avg(p.price), 0) from Property p where p.published = true and p.type.code = :type")
    Double averagePriceByType(@Param("type") String type);

    long countByTypeCode(String code);

    long countByCityIdAndPublishedTrueAndModeration(Long cityId, String moderation);

    long countByCityId(Long cityId);

    long countByStateId(Long stateId);

    long countByCountryId(Long countryId);

    long countByCategoryIdAndPublishedTrueAndModeration(Long categoryId, String moderation);

    long countByTypeIdAndPublishedTrueAndModeration(Long typeId, String moderation);

    long countByAuthorIdAndPublishedTrueAndModeration(Long authorId, String moderation);

    long countByPublishedTrueAndModeration(String moderation);

    long countByPublishedTrueAndTypeCodeAndModeration(String code, String moderation);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @EntityGraph(attributePaths = {"city", "city.state", "category", "type", "author"})
    Page<Property> findByModeration(String moderation, Pageable pageable);

    @EntityGraph(attributePaths = {"city", "city.state", "category", "type", "author"})
    List<Property> findByAuthorIdAndPublishedTrueAndModerationOrderByCreatedAtDesc(Long authorId, String moderation);
}
