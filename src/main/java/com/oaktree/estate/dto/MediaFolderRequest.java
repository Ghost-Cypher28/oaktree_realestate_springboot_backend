package com.oaktree.estate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MediaFolderRequest(
        @NotBlank(message = "Folder name is required")
        @Size(max = 60, message = "Folder name must be 60 characters or fewer")
        String name
) {
}
