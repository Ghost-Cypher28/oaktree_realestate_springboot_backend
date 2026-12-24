package com.oaktree.estate.web;

import com.oaktree.estate.dto.AdminPageDto;
import com.oaktree.estate.dto.PageUpsertRequest;
import com.oaktree.estate.dto.PublishRequest;
import com.oaktree.estate.service.PageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/pages")
public class AdminPageController {

    private final PageService pageService;

    public AdminPageController(PageService pageService) {
        this.pageService = pageService;
    }

    @GetMapping
    public List<AdminPageDto> list() {
        return pageService.adminList();
    }

    @GetMapping("/{id}")
    public AdminPageDto get(@PathVariable Long id) {
        return pageService.adminGet(id);
    }

    @PostMapping
    public ResponseEntity<AdminPageDto> create(@Valid @RequestBody PageUpsertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pageService.create(request));
    }

    @PutMapping("/{id}")
    public AdminPageDto update(@PathVariable Long id, @Valid @RequestBody PageUpsertRequest request) {
        return pageService.update(id, request);
    }

    @PatchMapping("/{id}/publish")
    public AdminPageDto publish(@PathVariable Long id, @Valid @RequestBody PublishRequest request) {
        return pageService.setPublished(id, request.published());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        pageService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
