package com.growtogether.service;

import com.growtogether.dto.PostDtos.*;
import com.growtogether.entity.*;
import com.growtogether.exception.BadRequestException;
import com.growtogether.exception.ForbiddenException;
import com.growtogether.exception.ResourceNotFoundException;
import com.growtogether.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;
    private final FollowRepository followRepository;
    private final ReportRepository reportRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final BadgeService badgeService;

    public PostService(
        PostRepository postRepository,
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        LikeRepository likeRepository,
        CommentRepository commentRepository,
        FollowRepository followRepository,
        ReportRepository reportRepository,
        FileStorageService fileStorageService,
        NotificationService notificationService,
        BadgeService badgeService
    ) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.likeRepository = likeRepository;
        this.commentRepository = commentRepository;
        this.followRepository = followRepository;
        this.reportRepository = reportRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.badgeService = badgeService;
    }

    @Transactional
    public PostDto createPost(Long currentUserId, CreatePostRequest request, MultipartFile image) {
        User author = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Post post = new Post();
        post.setAuthor(author);
        post.setContent(request.content().trim());
        post.setCategory(request.category() != null && !request.category().isBlank() ? request.category().trim() : "General Growth");
        post.setTags(request.tags() != null ? request.tags().trim() : "");

        if (image != null && !image.isEmpty()) {
            post.setImageUrl(fileStorageService.storeImage(image, "posts"));
        } else if (request.imageUrl() != null && !request.imageUrl().isBlank()) {
            post.setImageUrl(request.imageUrl().trim());
        }

        post = postRepository.save(post);
        badgeService.evaluateAndAwardBadges(author);
        return toPostDto(post, currentUserId);
    }

    @Transactional
    public PostDto updatePost(Long currentUserId, Long postId, UpdatePostRequest request) {
        Post post = findActivePost(postId);
        if (!post.getAuthor().getId().equals(currentUserId)) {
            throw new ForbiddenException("You can only edit your own posts.");
        }
        post.setContent(request.content().trim());
        if (request.category() != null && !request.category().isBlank()) {
            post.setCategory(request.category().trim());
        }
        if (request.tags() != null) {
            post.setTags(request.tags().trim());
        }
        return toPostDto(postRepository.save(post), currentUserId);
    }

    @Transactional
    public void deletePost(Long currentUserId, Long postId, boolean isAdmin) {
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post not found."));
        if (!isAdmin && !post.getAuthor().getId().equals(currentUserId)) {
            throw new ForbiddenException("You can only delete your own posts.");
        }
        post.setRemoved(true);
        postRepository.save(post);
    }

    @Transactional(readOnly = true)
    public Page<PostDto> getPersonalizedFeed(Long currentUserId, int page, int size) {
        List<Long> followingIds = followRepository.findFollowingUserIds(currentUserId);
        if (followingIds.isEmpty()) {
            return postRepository.findByRemovedFalseOrderByCreatedAtDesc(PageRequest.of(page, size))
                .map(p -> toPostDto(p, currentUserId));
        }
        return postRepository.findFeedPosts(currentUserId, followingIds, PageRequest.of(page, size))
            .map(p -> toPostDto(p, currentUserId));
    }

    @Transactional(readOnly = true)
    public Page<PostDto> getExplorePosts(Long currentUserId, String query, String category, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        if (query != null && !query.isBlank()) {
            return postRepository.searchPosts(query.trim(), pageable).map(p -> toPostDto(p, currentUserId));
        }
        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category)) {
            return postRepository.findByRemovedFalseAndCategoryIgnoreCaseOrderByCreatedAtDesc(category.trim(), pageable)
                .map(p -> toPostDto(p, currentUserId));
        }
        return postRepository.findByRemovedFalseOrderByCreatedAtDesc(pageable)
            .map(p -> toPostDto(p, currentUserId));
    }

    @Transactional(readOnly = true)
    public Page<PostDto> getPostsByUser(Long targetUserId, Long currentUserId, int page, int size) {
        return postRepository.findByAuthorIdAndRemovedFalseOrderByCreatedAtDesc(targetUserId, PageRequest.of(page, size))
            .map(p -> toPostDto(p, currentUserId));
    }

    @Transactional
    public PostDto toggleLike(Long currentUserId, Long postId) {
        Post post = findActivePost(postId);
        User user = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        var existing = likeRepository.findByPostIdAndUserId(postId, currentUserId);
        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            post.setLikesCount(Math.max(0, post.getLikesCount() - 1));
        } else {
            Like like = new Like();
            like.setPost(post);
            like.setUser(user);
            likeRepository.save(like);
            post.setLikesCount(post.getLikesCount() + 1);

            notificationService.notify(
                post.getAuthor(),
                user,
                NotificationType.LIKE,
                "Post Liked",
                "@" + user.getUsername() + " liked your post.",
                post.getId()
            );
        }

        return toPostDto(postRepository.save(post), currentUserId);
    }

    @Transactional
    public CommentDto addComment(Long currentUserId, Long postId, CommentRequest request) {
        Post post = findActivePost(postId);
        User author = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Comment comment = new Comment();
        comment.setPost(post);
        comment.setAuthor(author);
        comment.setContent(request.content().trim());
        comment = commentRepository.save(comment);

        post.setCommentsCount(post.getCommentsCount() + 1);
        postRepository.save(post);

        notificationService.notify(
            post.getAuthor(),
            author,
            NotificationType.COMMENT,
            "New Comment",
            "@" + author.getUsername() + " commented on your post: \"" + truncate(comment.getContent(), 60) + "\"",
            post.getId()
        );

        return toCommentDto(comment);
    }

    @Transactional(readOnly = true)
    public List<CommentDto> getComments(Long postId) {
        findActivePost(postId);
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId).stream()
            .map(this::toCommentDto)
            .toList();
    }

    @Transactional
    public PostDto sharePost(Long currentUserId, Long postId, SharePostRequest request) {
        Post original = findActivePost(postId);
        Post root = original.getSharedPost() != null ? original.getSharedPost() : original;

        User sharer = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Post shared = new Post();
        shared.setAuthor(sharer);
        String note = request != null && request.commentary() != null && !request.commentary().isBlank()
            ? request.commentary().trim()
            : "Sharing this inspiring insight with my network!";
        shared.setContent(note);
        shared.setCategory(root.getCategory());
        shared.setTags(root.getTags());
        shared.setSharedPost(root);
        shared = postRepository.save(shared);

        root.setSharesCount(root.getSharesCount() + 1);
        postRepository.save(root);

        notificationService.notify(
            root.getAuthor(),
            sharer,
            NotificationType.SHARE,
            "Post Shared",
            "@" + sharer.getUsername() + " shared your post with their followers.",
            root.getId()
        );

        return toPostDto(shared, currentUserId);
    }

    @Transactional
    public void reportPost(Long currentUserId, Long postId, ReportPostRequest request) {
        Post post = findActivePost(postId);
        User reporter = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (reportRepository.existsByReporterIdAndPostIdAndStatus(currentUserId, postId, ReportStatus.PENDING)) {
            throw new BadRequestException("You have already reported this post and it is pending review.");
        }

        Report report = new Report();
        report.setReporter(reporter);
        report.setPost(post);
        report.setReason(request.reason().trim());
        report.setDetails(request.details() != null ? request.details().trim() : null);
        report.setStatus(ReportStatus.PENDING);
        reportRepository.save(report);
    }

    private Post findActivePost(Long postId) {
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post not found."));
        if (post.isRemoved()) {
            throw new ResourceNotFoundException("This post is no longer available.");
        }
        return post;
    }

    private PostDto toPostDto(Post post, Long currentUserId) {
        User author = post.getAuthor();
        UserProfile profile = userProfileRepository.findByUserId(author.getId()).orElse(null);

        SharedPostPreview sharedPreview = null;
        if (post.getSharedPost() != null && !post.getSharedPost().isRemoved()) {
            Post s = post.getSharedPost();
            User sAuthor = s.getAuthor();
            UserProfile sProfile = userProfileRepository.findByUserId(sAuthor.getId()).orElse(null);
            sharedPreview = new SharedPostPreview(
                s.getId(),
                sAuthor.getId(),
                sAuthor.getUsername(),
                sProfile != null ? sProfile.getFullName() : sAuthor.getUsername(),
                sProfile != null ? sProfile.getAvatarUrl() : null,
                s.getContent(),
                s.getImageUrl(),
                s.getCategory(),
                s.getCreatedAt()
            );
        }

        List<String> tagList = (post.getTags() == null || post.getTags().isBlank())
            ? List.of()
            : Arrays.stream(post.getTags().split(",")).map(String::trim).filter(t -> !t.isEmpty()).toList();

        boolean liked = likeRepository.existsByPostIdAndUserId(post.getId(), currentUserId);

        return new PostDto(
            post.getId(),
            author.getId(),
            author.getUsername(),
            profile != null ? profile.getFullName() : author.getUsername(),
            profile != null ? profile.getHeadline() : "",
            profile != null ? profile.getAvatarUrl() : null,
            post.getContent(),
            post.getImageUrl(),
            post.getCategory(),
            tagList,
            sharedPreview,
            post.getLikesCount(),
            post.getCommentsCount(),
            post.getSharesCount(),
            liked,
            author.getId().equals(currentUserId),
            post.getCreatedAt(),
            post.getUpdatedAt()
        );
    }

    private CommentDto toCommentDto(Comment comment) {
        User author = comment.getAuthor();
        UserProfile profile = userProfileRepository.findByUserId(author.getId()).orElse(null);
        return new CommentDto(
            comment.getId(),
            comment.getPost().getId(),
            author.getId(),
            author.getUsername(),
            profile != null ? profile.getFullName() : author.getUsername(),
            profile != null ? profile.getAvatarUrl() : null,
            comment.getContent(),
            comment.getCreatedAt()
        );
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
