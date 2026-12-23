package com.oaktree.estate.repository;

import com.oaktree.estate.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PageRepository extends JpaRepository<Page, Long> {
    Optional<Page> findBySlugAndPublishedTrue(String slug);
}
