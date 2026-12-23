package com.oaktree.estate.dto;

public record CategoryDto(Long id, String name, String slug, String description, String icon, long propertiesCount) {
}
