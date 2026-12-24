package com.oaktree.estate.dto;

import java.util.List;

public record MediaLibraryDto(
        List<MediaFolderDto> folders,
        List<MediaFileDto> files,
        long totalFiles,
        long totalFolders
) {
}
