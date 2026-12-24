package com.oaktree.estate.web;

import com.oaktree.estate.dto.MediaFileDto;
import com.oaktree.estate.service.MediaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/media")
public class MediaController {

    private final MediaService mediaService;

    public MediaController(MediaService mediaService) {
        this.mediaService = mediaService;
    }

    @GetMapping("/files")
    public List<MediaFileDto> files(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long folderId,
            @RequestParam(required = false) String type
    ) {
        if (folderId != null || (type != null && !type.isBlank())) {
            return mediaService.library(folderId, search, type).files();
        }
        return mediaService.allFiles(search);
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<MediaFileDto>> upload(
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam(required = false) Long folderId
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(mediaService.upload(files, folderId, "properties"));
    }
}
