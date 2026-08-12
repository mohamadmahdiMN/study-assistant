package com.studyield.backend.controller;

import com.studyield.backend.entity.BlogPost;
import com.studyield.backend.service.BlogService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/blog")
@CrossOrigin
@SuppressWarnings("null")
public class BlogController {

    private final BlogService blogService;

    public BlogController(BlogService blogService) {
        this.blogService = blogService;
    }

    @GetMapping
    public ResponseEntity<List<BlogPost>> getPosts() {
        return ResponseEntity.ok(blogService.getPublishedPosts());
    }

    @GetMapping("/{slug}")
    public ResponseEntity<BlogPost> getPost(@PathVariable @NonNull String slug) {
        return ResponseEntity.ok(blogService.getPostBySlug(slug));
    }
}
