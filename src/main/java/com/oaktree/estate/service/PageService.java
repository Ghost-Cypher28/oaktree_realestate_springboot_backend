package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.dto.PageDto;
import com.oaktree.estate.repository.PageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PageService {

    private final PageRepository pageRepository;
    private final DtoMapper mapper;

    public PageService(PageRepository pageRepository, DtoMapper mapper) {
        this.pageRepository = pageRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageDto getBySlug(String slug) {
        return pageRepository.findBySlugAndPublishedTrue(slug)
                .map(mapper::page)
                .orElseThrow(() -> ApiException.notFound("Page not found."));
    }
}
