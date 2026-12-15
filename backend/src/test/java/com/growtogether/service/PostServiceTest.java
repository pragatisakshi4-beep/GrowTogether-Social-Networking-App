package com.growtogether.service;

import com.growtogether.dto.PostDtos.*;
import com.growtogether.entity.*;
import com.growtogether.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock private PostRepository postRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private LikeRepository likeRepository;
    @Mock private CommentRepository commentRepository;
    @Mock private FollowRepository followRepository;
    @Mock private ReportRepository reportRepository;
    @Mock private FileStorageService fileStorageService;
    @Mock private NotificationService notificationService;
    @Mock private BadgeService badgeService;

    @InjectMocks
    private PostService postService;

    private User author;
    private User liker;
    private Post post;

    @BeforeEach
    void setUp() {
        author = new User();
        author.setId(1L);
        author.setUsername("priya_dev");

        liker = new User();
        liker.setId(2L);
        liker.setUsername("rohan_ai");

        post = new Post();
        post.setId(50L);
        post.setAuthor(author);
        post.setContent("Learning Spring Boot 4!");
        post.setCategory("Engineering");
        post.setLikesCount(0);
        post.setCommentsCount(0);
    }

    @Test
    void toggleLikeAddsLikeAndSendsNotification() {
        when(postRepository.findById(50L)).thenReturn(Optional.of(post));
        when(userRepository.findById(2L)).thenReturn(Optional.of(liker));
        when(likeRepository.findByPostIdAndUserId(50L, 2L)).thenReturn(Optional.empty());
        when(likeRepository.existsByPostIdAndUserId(50L, 2L)).thenReturn(true);
        when(postRepository.save(any(Post.class))).thenAnswer(inv -> inv.getArgument(0));

        PostDto updated = postService.toggleLike(2L, 50L);

        assertEquals(1, updated.likesCount());
        assertTrue(updated.likedByCurrentUser());
        verify(notificationService).notify(eq(author), eq(liker), eq(NotificationType.LIKE), anyString(), anyString(), eq(50L));
    }

    @Test
    void addCommentIncrementsCountAndNotifiesAuthor() {
        when(postRepository.findById(50L)).thenReturn(Optional.of(post));
        when(userRepository.findById(2L)).thenReturn(Optional.of(liker));
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> {
            Comment c = inv.getArgument(0);
            c.setId(9L);
            return c;
        });

        CommentDto comment = postService.addComment(2L, 50L, new CommentRequest("Awesome milestone!"));

        assertEquals("Awesome milestone!", comment.content());
        assertEquals(1, post.getCommentsCount());
        verify(notificationService).notify(eq(author), eq(liker), eq(NotificationType.COMMENT), anyString(), anyString(), eq(50L));
    }
}
