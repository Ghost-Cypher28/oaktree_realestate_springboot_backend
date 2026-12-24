package com.oaktree.estate.repository;

import com.oaktree.estate.domain.MediaFolder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MediaFolderRepository extends JpaRepository<MediaFolder, Long> {

    Optional<MediaFolder> findBySlug(String slug);

    Optional<MediaFolder> findByNameIgnoreCase(String name);

    boolean existsBySlug(String slug);

    boolean existsByNameIgnoreCase(String name);

    List<MediaFolder> findAllByOrderByNameAsc();
}
