package com.growtogether.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

public class PostDtos {

    public record CreatePostRequest(
        @NotBlank(message = "Post content cannot be empty")
        @Size(max = 5000, message = "Post content cannot exceed 5000 characters")
        String content,

        @Size(max = 60, message = "Category cannot exceed 60 characters")
        String category,

        @Size(max = 300, message = "Tags cannot exceed 300 characters")
        String tags,

        String imageUrl
    ) {}

    public record UpdatePostRequest(
        @NotBlank(message = "Post content cannot be empty")
        @Size(max = 5000, message = "Post content cannot exceed 5000 characters")
        String content,

        @Size(max = 60, message = "Category cannot exceed 60 characters")
        String category,

        @Size(max = 300, message = "Tags cannot exceed 300 characters")
        String tags
    ) {}

    public record CommentRequest(
        @NotBlank(message = "Comment cannot be empty")
        @Size(max = 1500, message = "Comment cannot exceed 1500 characters")
        String content
    ) {}

    public record SharePostRequest(
        @Size(max = 2000, message = "Share note cannot exceed 2000 characters")
        String commentary
    ) {}

    public record ReportPostRequest(
        @NotBlank(message = "Reason is required")
        @Size(max = 120, message = "Reason cannot exceed 120 characters")
        String reason,

        @Size(max = 500, message = "Details cannot exceed 500 characters")
        String details
    ) {}

    public record CommentDto(
        Long id,
        Long postId,
        Long authorId,
        String authorUsername,
        String authorFullName,
        String authorAvatarUrl,
        String content,
        LocalDateTime createdAt
    ) {}

    public record SharedPostPreview(
        Long id,
        Long authorId,
        String authorUsername,
        String authorFullName,
        String authorAvatarUrl,
        String content,
        String imageUrl,
        String category,
        LocalDateTime createdAt
    ) {}

    public record PostDto(
        Long id,
        Long authorId,
        String authorUsername,
        String authorFullName,
        String authorHeadline,
        String authorAvatarUrl,
        String content,
        String imageUrl,
        String category,
        List<String> tags,
        SharedPostPreview sharedPost,
        int likesCount,
        int commentsCount,
        int sharesCount,
        boolean likedByCurrentUser,
        boolean ownPost,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
    ) {}
}
