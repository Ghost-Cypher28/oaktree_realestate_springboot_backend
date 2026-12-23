package com.oaktree.estate.repository;

import com.oaktree.estate.domain.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {

    @EntityGraph(attributePaths = {"category", "author"})
    Optional<Post> findBySlugAndPublishedTrue(String slug);

    @EntityGraph(attributePaths = {"category", "author"})
    Page<Post> findByPublishedTrue(Pageable pageable);

    @EntityGraph(attributePaths = {"category", "author"})
    Page<Post> findByPublishedTrueAndCategorySlug(String slug, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "author"})
    Page<Post> findByPublishedTrueAndTitleContainingIgnoreCase(String keyword, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "author"})
    List<Post> findTop3ByPublishedTrueOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"category", "author"})
    List<Post> findByCategoryIdAndIdNotAndPublishedTrueOrderByCreatedAtDesc(Long categoryId, Long id, Pageable pageable);

    long countByCategoryIdAndPublishedTrue(Long categoryId);
}
