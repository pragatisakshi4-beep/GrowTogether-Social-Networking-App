package com.growtogether.service;

import com.growtogether.dto.ProfileDtos.*;
import com.growtogether.entity.*;
import com.growtogether.exception.BadRequestException;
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
public class UserProfileService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final FollowRepository followRepository;
    private final PostRepository postRepository;
    private final GoalRepository goalRepository;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;
    private final BadgeService badgeService;

    public UserProfileService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        FollowRepository followRepository,
        PostRepository postRepository,
        GoalRepository goalRepository,
        FileStorageService fileStorageService,
        NotificationService notificationService,
        BadgeService badgeService
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.followRepository = followRepository;
        this.postRepository = postRepository;
        this.goalRepository = goalRepository;
        this.fileStorageService = fileStorageService;
        this.notificationService = notificationService;
        this.badgeService = badgeService;
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfileByUsername(String username, Long currentUserId) {
        User target = userRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new ResourceNotFoundException("User @" + username + " not found."));
        return buildProfileDto(target, currentUserId);
    }

    @Transactional(readOnly = true)
    public UserProfileDto getMyProfile(Long currentUserId) {
        User target = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return buildProfileDto(target, currentUserId);
    }

    @Transactional
    public UserProfileDto updateProfile(Long currentUserId, UpdateProfileRequest request) {
        User user = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        UserProfile profile = getOrCreateProfile(user);

        if (request.fullName() != null && !request.fullName().isBlank()) {
            profile.setFullName(request.fullName().trim());
        }
        if (request.headline() != null) {
            profile.setHeadline(request.headline().trim());
        }
        if (request.bio() != null) {
            profile.setBio(request.bio().trim());
        }
        if (request.location() != null) {
            profile.setLocation(request.location().trim());
        }
        if (request.website() != null) {
            profile.setWebsite(request.website().trim());
        }
        if (request.skills() != null) {
            profile.setSkills(joinCsv(request.skills()));
        }
        if (request.interests() != null) {
            profile.setInterests(joinCsv(request.interests()));
        }

        userProfileRepository.save(profile);
        return buildProfileDto(user, currentUserId);
    }

    @Transactional
    public UserProfileDto uploadAvatar(Long currentUserId, MultipartFile file) {
        User user = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        UserProfile profile = getOrCreateProfile(user);
        String url = fileStorageService.storeImage(file, "avatars");
        profile.setAvatarUrl(url);
        userProfileRepository.save(profile);
        return buildProfileDto(user, currentUserId);
    }

    @Transactional
    public UserProfileDto uploadCover(Long currentUserId, MultipartFile file) {
        User user = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        UserProfile profile = getOrCreateProfile(user);
        String url = fileStorageService.storeImage(file, "covers");
        profile.setCoverUrl(url);
        userProfileRepository.save(profile);
        return buildProfileDto(user, currentUserId);
    }

    @Transactional
    public UserProfileDto followUser(Long currentUserId, Long targetUserId) {
        if (currentUserId.equals(targetUserId)) {
            throw new BadRequestException("You cannot follow yourself.");
        }
        User follower = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Current user not found."));
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Target user not found."));

        if (!followRepository.existsByFollowerIdAndFollowingId(currentUserId, targetUserId)) {
            Follow follow = new Follow();
            follow.setFollower(follower);
            follow.setFollowing(target);
            followRepository.save(follow);

            UserProfile followerProfile = getOrCreateProfile(follower);
            followerProfile.setFollowingCount(followerProfile.getFollowingCount() + 1);
            userProfileRepository.save(followerProfile);

            UserProfile targetProfile = getOrCreateProfile(target);
            targetProfile.setFollowersCount(targetProfile.getFollowersCount() + 1);
            userProfileRepository.save(targetProfile);

            notificationService.notify(
                target,
                follower,
                NotificationType.FOLLOW,
                "New Follower",
                "@" + follower.getUsername() + " started following your growth journey.",
                follower.getId()
            );
            badgeService.evaluateAndAwardBadges(target);
        }

        return buildProfileDto(target, currentUserId);
    }

    @Transactional
    public UserProfileDto unfollowUser(Long currentUserId, Long targetUserId) {
        User follower = userRepository.findById(currentUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Current user not found."));
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Target user not found."));

        followRepository.findByFollowerIdAndFollowingId(currentUserId, targetUserId).ifPresent(follow -> {
            followRepository.delete(follow);

            UserProfile followerProfile = getOrCreateProfile(follower);
            followerProfile.setFollowingCount(Math.max(0, followerProfile.getFollowingCount() - 1));
            userProfileRepository.save(followerProfile);

            UserProfile targetProfile = getOrCreateProfile(target);
            targetProfile.setFollowersCount(Math.max(0, targetProfile.getFollowersCount() - 1));
            userProfileRepository.save(targetProfile);
        });

        return buildProfileDto(target, currentUserId);
    }

    @Transactional(readOnly = true)
    public List<FollowUserDto> getFollowers(Long targetUserId, Long currentUserId) {
        return followRepository.findByFollowingIdOrderByCreatedAtDesc(targetUserId).stream()
            .map(f -> toFollowUserDto(f.getFollower(), currentUserId))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<FollowUserDto> getFollowing(Long targetUserId, Long currentUserId) {
        return followRepository.findByFollowerIdOrderByCreatedAtDesc(targetUserId).stream()
            .map(f -> toFollowUserDto(f.getFollowing(), currentUserId))
            .toList();
    }

    @Transactional(readOnly = true)
    public Page<FollowUserDto> searchUsers(String query, Long currentUserId, int page, int size) {
        String q = query == null ? "" : query.trim();
        return userRepository.searchUsers(q, PageRequest.of(page, size))
            .map(u -> toFollowUserDto(u, currentUserId));
    }

    @Transactional(readOnly = true)
    public List<FollowUserDto> getSuggestedUsers(Long currentUserId) {
        List<Long> followingIds = followRepository.findFollowingUserIds(currentUserId);
        return userRepository.findAll(PageRequest.of(0, 12)).getContent().stream()
            .filter(u -> u.isEnabled() && !u.getId().equals(currentUserId) && !followingIds.contains(u.getId()))
            .limit(6)
            .map(u -> toFollowUserDto(u, currentUserId))
            .toList();
    }

    private FollowUserDto toFollowUserDto(User user, Long currentUserId) {
        UserProfile p = userProfileRepository.findByUserId(user.getId()).orElse(null);
        boolean isFollowing = !user.getId().equals(currentUserId)
            && followRepository.existsByFollowerIdAndFollowingId(currentUserId, user.getId());
        return new FollowUserDto(
            user.getId(),
            user.getUsername(),
            p != null ? p.getFullName() : user.getUsername(),
            p != null ? p.getHeadline() : "",
            p != null ? p.getAvatarUrl() : null,
            p != null ? p.getCurrentStreak() : 0,
            isFollowing
        );
    }

    private UserProfileDto buildProfileDto(User user, Long currentUserId) {
        UserProfile p = getOrCreateProfile(user);
        boolean following = !user.getId().equals(currentUserId)
            && followRepository.existsByFollowerIdAndFollowingId(currentUserId, user.getId());
        long postsCount = postRepository.countByAuthorIdAndRemovedFalse(user.getId());
        long completedGoals = goalRepository.countByUserIdAndStatus(user.getId(), GoalStatus.COMPLETED);

        return new UserProfileDto(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getRole().name(),
            p.getFullName(),
            p.getHeadline(),
            p.getBio(),
            p.getLocation(),
            p.getAvatarUrl(),
            p.getCoverUrl(),
            p.getWebsite(),
            splitCsv(p.getSkills()),
            splitCsv(p.getInterests()),
            p.getFollowersCount(),
            p.getFollowingCount(),
            p.getCurrentStreak(),
            p.getLongestStreak(),
            p.getPoints(),
            postsCount,
            completedGoals,
            following,
            user.getId().equals(currentUserId)
        );
    }

    private UserProfile getOrCreateProfile(User user) {
        return userProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            UserProfile np = new UserProfile();
            np.setUser(user);
            np.setFullName(user.getUsername());
            return userProfileRepository.save(np);
        });
    }

    private List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .distinct()
            .toList();
    }

    private String joinCsv(List<String> items) {
        return items.stream()
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .distinct()
            .reduce((a, b) -> a + ", " + b)
            .orElse("");
    }
}
