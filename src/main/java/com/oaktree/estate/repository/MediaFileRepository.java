package com.oaktree.estate.repository;

import com.oaktree.estate.domain.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {

    List<MediaFile> findAllByOrderByCreatedAtDesc();

    List<MediaFile> findByFolderIdOrderByCreatedAtDesc(Long folderId);

    long countByFolderId(Long folderId);

    void deleteByFolderId(Long folderId);
}
