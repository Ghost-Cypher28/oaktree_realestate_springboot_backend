package com.oaktree.estate.repository;

import com.oaktree.estate.domain.PostCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PostCategoryRepository extends JpaRepository<PostCategory, Long> {
    Optional<PostCategory> findBySlug(String slug);
}
