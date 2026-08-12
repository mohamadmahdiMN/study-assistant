package com.studyield.backend.service;

import com.studyield.backend.entity.BlogPost;
import com.studyield.backend.repository.BlogPostRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
@SuppressWarnings("null")
public class BlogService {

    private final BlogPostRepository blogPostRepository;

    public BlogService(BlogPostRepository blogPostRepository) {
        this.blogPostRepository = blogPostRepository;
    }

    public List<BlogPost> getPublishedPosts() {
        return blogPostRepository.findByStatusOrderByPublishedAtDesc("published");
    }

    public BlogPost getPostBySlug(@NonNull String slug) {
        return blogPostRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Blog post not found: " + slug));
    }
}
