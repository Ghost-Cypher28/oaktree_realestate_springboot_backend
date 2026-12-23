package com.oaktree.estate.web;

import com.oaktree.estate.dto.PageResponse;
import com.oaktree.estate.dto.PostCardDto;
import com.oaktree.estate.dto.PostCategoryDto;
import com.oaktree.estate.dto.PostDetailDto;
import com.oaktree.estate.service.PostService;
import com.oaktree.estate.service.TaxonomyService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/blog")
public class BlogController {

    private final PostService postService;
    private final TaxonomyService taxonomyService;

    public BlogController(PostService postService, TaxonomyService taxonomyService) {
        this.postService = postService;
        this.taxonomyService = taxonomyService;
    }

    @GetMapping("/posts")
    public PageResponse<PostCardDto> posts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "9") int perPage
    ) {
        return postService.list(page, perPage, category, keyword);
    }

    @GetMapping("/posts/{slug}")
    public PostDetailDto post(@PathVariable String slug) {
        return postService.getBySlug(slug);
    }

    @GetMapping("/categories")
    public List<PostCategoryDto> categories() {
        return taxonomyService.postCategories();
    }
}
