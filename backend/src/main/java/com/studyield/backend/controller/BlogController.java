package com.studyield.backend.controller;

import com.studyield.backend.entity.BlogPost;
import com.studyield.backend.service.BlogService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import com.studyield.backend.entity.*;
import com.studyield.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import java.security.Principal;

@RestController
@RequestMapping("/blog")
@CrossOrigin
@SuppressWarnings("null")
public class BlogController {

    private final BlogService blogService;

    public BlogController(BlogService blogService) {
        this.blogService = blogService;
    }

    @Autowired private BlogCommentRepository comments;
    @Autowired private BlogRatingRepository ratings;
    @Autowired private UserRepository users;

    private void published(UUID id) {
        if (blogService.getPublishedPosts().stream().noneMatch(p->id.equals(p.getId()))) throw new IllegalArgumentException("Post not found");
    }

    @GetMapping("/categories")
    public List<?> categories() {
        return blogService.getPublishedPosts().stream().collect(java.util.stream.Collectors.groupingBy(
            BlogPost::getCategory,java.util.stream.Collectors.counting())).entrySet().stream()
            .map(e->Map.of("category",e.getKey(),"count",e.getValue())).toList();
    }

    @GetMapping("/{slug}/related")
    public List<BlogPost> related(@PathVariable String slug,@RequestParam(defaultValue="3") int limit) {
        var post = blogService.getPostBySlug(slug);
        return blogService.getPublishedPosts().stream().filter(p->!slug.equals(p.getSlug()))
                .sorted(Comparator.comparing(p->!Objects.equals(post.getCategory(),p.getCategory()))).limit(Math.clamp(limit,1,20)).toList();
    }

    @GetMapping("/{id}/rating")
    public Map<String,Object> rating(@PathVariable UUID id,Principal principal) {
        published(id);
        var rows = ratings.findByPostId(id);
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("averageRating",rows.stream().mapToInt(BlogRating::getRating).average().orElse(0));
        result.put("totalRatings",rows.size());
        result.put("userRating",principal == null ? null : rows.stream().filter(r->r.getUser().getId().toString().equals(principal.getName()))
                .map(BlogRating::getRating).findFirst().orElse(null));
        result.put("distribution",rows.stream().collect(java.util.stream.Collectors.groupingBy(BlogRating::getRating,java.util.stream.Collectors.counting())));
        return result;
    }

    @PostMapping("/{id}/rating")
    @Transactional
    public Map<String,Object> rate(@PathVariable UUID id, Principal principal,@RequestBody Map<String,Integer> body) {
        published(id);
        int score = body.getOrDefault("rating",0);
        if (score<1 || score>5) throw new IllegalArgumentException("Choose 1 to 5 stars");
        var uid = UUID.fromString(principal.getName());
        var row = ratings.findByPostIdAndUser_Id(id,uid).orElseGet(BlogRating::new);
        row.setUser(users.getReferenceById(uid));
        row.setPostId(id);
        row.setRating(score);
        ratings.save(row);
        return rating(id,principal);
    }

    private Map<String,Object> view(BlogComment c) {
        return Map.of("id",c.getId(),"blogPostId",c.getPostId(),"userId",c.getUser().getId(),"userName",c.getAuthorName(),
                "userAvatar",Objects.toString(c.getAuthorAvatar(),""),"content",c.getContent(),"createdAt",c.getCreatedAt());
    }

    @GetMapping("/{id}/comments")
    public Map<String,Object> comments(@PathVariable UUID id,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="10") int limit) {
        published(id);
        var rows = comments.findByPostIdOrderByCreatedAtDesc(id);
        limit = Math.clamp(limit,1,100);
        page = Math.max(page,1);
        return Map.of("page",page,"limit",limit,"total",rows.size(),"totalPages",(rows.size()+limit-1)/limit,
                "data",rows.stream().skip((page-1L)*limit).limit(limit).map(this::view).toList());
    }

    @PostMapping("/{id}/comments")
    public Map<String,Object> comment(@PathVariable UUID id,Principal principal,@RequestBody Map<String,String> body) {
        published(id);
        var text = body.getOrDefault("content","").trim();
        if (text.isEmpty() || text.length()>3000) throw new IllegalArgumentException("Invalid comment");
        var user = users.findById(UUID.fromString(principal.getName())).orElseThrow();
        return view(comments.save(new BlogComment(null,id,user,user.getName(),user.getAvatarUrl(),text,null)));
    }

    @DeleteMapping("/comments/{id}")
    public void delete(@PathVariable UUID id) {
        var c = comments.findById(id).orElseThrow(IllegalArgumentException::new);
        com.studyield.backend.security.ResourceAccess.requireOwner(c.getUser().getId());
        comments.delete(c);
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
