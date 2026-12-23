package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.domain.Post;
import com.oaktree.estate.dto.PageResponse;
import com.oaktree.estate.dto.PostCardDto;
import com.oaktree.estate.dto.PostDetailDto;
import com.oaktree.estate.repository.PostCategoryRepository;
import com.oaktree.estate.repository.PostRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final PostCategoryRepository postCategoryRepository;
    private final DtoMapper mapper;

    public PostService(PostRepository postRepository,
                       PostCategoryRepository postCategoryRepository,
                       DtoMapper mapper) {
        this.postRepository = postRepository;
        this.postCategoryRepository = postCategoryRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<PostCardDto> list(int page, int perPage, String category, String keyword) {
        int normalizedPage = Math.max(1, page);
        int normalizedPerPage = Math.min(36, Math.max(1, perPage));
        PageRequest pageable = PageRequest.of(normalizedPage - 1, normalizedPerPage,
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Post> result;
        if (keyword != null && !keyword.isBlank()) {
            result = postRepository.findByPublishedTrueAndTitleContainingIgnoreCase(keyword.trim(), pageable);
        } else if (category != null && !category.isBlank()) {
            result = postRepository.findByPublishedTrueAndCategorySlug(category.trim().toLowerCase(), pageable);
        } else {
            result = postRepository.findByPublishedTrue(pageable);
        }
        return PageResponse.of(result.getContent().stream().map(mapper::postCard).toList(),
                normalizedPage, normalizedPerPage, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public PostDetailDto getBySlug(String slug) {
        Post post = postRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(() -> ApiException.notFound("Article not found."));
        List<PostCardDto> related = List.of();
        if (post.getCategory() != null) {
            related = postRepository.findByCategoryIdAndIdNotAndPublishedTrueOrderByCreatedAtDesc(
                            post.getCategory().getId(), post.getId(), PageRequest.of(0, 3))
                    .stream().map(mapper::postCard).toList();
        }
        if (related.isEmpty()) {
            related = postRepository.findTop3ByPublishedTrueOrderByCreatedAtDesc().stream()
                    .filter(p -> !p.getId().equals(post.getId()))
                    .limit(3)
                    .map(mapper::postCard)
                    .toList();
        }
        return mapper.postDetail(post, related);
    }
}
