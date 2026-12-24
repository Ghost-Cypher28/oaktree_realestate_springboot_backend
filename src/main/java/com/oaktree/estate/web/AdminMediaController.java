package com.oaktree.estate.web;

import com.oaktree.estate.dto.MediaFileDto;
import com.oaktree.estate.dto.MediaFolderDto;
import com.oaktree.estate.dto.MediaFolderRequest;
import com.oaktree.estate.dto.MediaLibraryDto;
import com.oaktree.estate.service.MediaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/media")
public class AdminMediaController {

    private final MediaService mediaService;

    public AdminMediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @GetMapping
    public MediaLibraryDto library(
            @RequestParam(required = false) Long folderId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type
    ) {
        return mediaService.library(folderId, search, type);
    }

    @PostMapping("/folders")
    public ResponseEntity<MediaFolderDto> createFolder(@Valid @RequestBody MediaFolderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.createFolder(request.name()));
    }

    @DeleteMapping("/folders/{id}")
    public ResponseEntity<Void> deleteFolder(@PathVariable Long id) {
        mediaService.deleteFolder(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<MediaFileDto>> upload(
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam(required = false) Long folderId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.upload(files, folderId, "general"));
    }

    @PutMapping(value = "/files/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MediaFileDto replace(@PathVariable Long id, @RequestPart("file") MultipartFile file) {
        return mediaService.replace(id, file);
    }

    @DeleteMapping("/files/{id}")
    public ResponseEntity<Void> deleteFile(@PathVariable Long id) {
        mediaService.deleteFile(id);
        return ResponseEntity.noContent().build();
    }
}
