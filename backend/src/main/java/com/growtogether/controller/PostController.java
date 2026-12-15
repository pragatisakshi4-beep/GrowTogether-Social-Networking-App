package com.growtogether.controller;

import com.growtogether.dto.PostDtos.*;
import com.growtogether.entity.Role;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.service.PostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping("/feed")
    public ResponseEntity<Page<PostDto>> feed(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(postService.getPersonalizedFeed(user.getId(), page, size));
    }

    @GetMapping("/explore")
    public ResponseEntity<Page<PostDto>> explore(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(postService.getExplorePosts(user.getId(), q, category, page, size));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Page<PostDto>> userPosts(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long userId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(postService.getPostsByUser(userId, user.getId(), page, size));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PostDto> createPostJson(
        @AuthenticationPrincipal CustomUserDetails user,
        @Valid @RequestBody CreatePostRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(user.getId(), request, null));
    }

    @PostMapping(value = "/with-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PostDto> createPostWithImage(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestParam("content") String content,
        @RequestParam(value = "category", required = false) String category,
        @RequestParam(value = "tags", required = false) String tags,
        @RequestParam(value = "image", required = false) MultipartFile image
    ) {
        CreatePostRequest req = new CreatePostRequest(content, category, tags, null);
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(user.getId(), req, image));
    }

    @PutMapping("/{postId}")
    public ResponseEntity<PostDto> updatePost(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long postId,
        @Valid @RequestBody UpdatePostRequest request
    ) {
        return ResponseEntity.ok(postService.updatePost(user.getId(), postId, request));
    }

    @DeleteMapping("/{postId}")
    public ResponseEntity<Map<String, String>> deletePost(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long postId
    ) {
        postService.deletePost(user.getId(), postId, user.getRole() == Role.ADMIN);
        return ResponseEntity.ok(Map.of("message", "Post deleted successfully."));
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<PostDto> toggleLike(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long postId
    ) {
        return ResponseEntity.ok(postService.toggleLike(user.getId(), postId));
    }

    @GetMapping("/{postId}/comments")
    public ResponseEntity<List<CommentDto>> getComments(@PathVariable Long postId) {
        return ResponseEntity.ok(postService.getComments(postId));
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<CommentDto> addComment(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long postId,
        @Valid @RequestBody CommentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.addComment(user.getId(), postId, request));
    }

    @PostMapping("/{postId}/share")
    public ResponseEntity<PostDto> sharePost(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long postId,
        @RequestBody(required = false) SharePostRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.sharePost(user.getId(), postId, request));
    }

    @PostMapping("/{postId}/report")
    public ResponseEntity<Map<String, String>> reportPost(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long postId,
        @Valid @RequestBody ReportPostRequest request
    ) {
        postService.reportPost(user.getId(), postId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Post reported for admin review."));
    }
}
