package com.growtogether.service;

import com.growtogether.dto.GoalDtos.BadgeDto;
import com.growtogether.entity.*;
import com.growtogether.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BadgeService {

    private final BadgeRepository badgeRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final UserProfileRepository userProfileRepository;
    private final GoalRepository goalRepository;
    private final PostRepository postRepository;
    private final NotificationService notificationService;

    public BadgeService(
        BadgeRepository badgeRepository,
        UserBadgeRepository userBadgeRepository,
        UserProfileRepository userProfileRepository,
        GoalRepository goalRepository,
        PostRepository postRepository,
        NotificationService notificationService
    ) {
        this.badgeRepository = badgeRepository;
        this.userBadgeRepository = userBadgeRepository;
        this.userProfileRepository = userProfileRepository;
        this.goalRepository = goalRepository;
        this.postRepository = postRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public void ensureDefaultBadgesExist() {
        createIfMissing("FIRST_STEP", "First Step", "Created your very first personal growth goal.", "target", "GOALS_CREATED", 1, 50);
        createIfMissing("GOAL_CRUSHER", "Goal Crusher", "Completed your first personal goal 100%.", "trophy", "GOALS_COMPLETED", 1, 150);
        createIfMissing("STREAK_3", "3-Day Momentum", "Maintained a 3-day daily activity streak.", "flame", "STREAK", 3, 100);
        createIfMissing("STREAK_7", "7-Day Unstoppable", "Maintained a 7-day daily activity streak.", "zap", "STREAK", 7, 250);
        createIfMissing("FIRST_POST", "Community Voice", "Shared your first knowledge post with GrowTogether.", "message-square", "POSTS", 1, 50);
        createIfMissing("CONNECTOR", "Community Connector", "Connected with at least 2 fellow learners.", "users", "FOLLOWERS", 2, 100);
    }

    private void createIfMissing(String code, String name, String desc, String icon, String type, int threshold, int points) {
        if (badgeRepository.findByCode(code).isEmpty()) {
            Badge b = new Badge();
            b.setCode(code);
            b.setName(name);
            b.setDescription(desc);
            b.setIcon(icon);
            b.setCriteriaType(type);
            b.setCriteriaThreshold(threshold);
            b.setPointsReward(points);
            badgeRepository.save(b);
        }
    }

    @Transactional
    public void evaluateAndAwardBadges(User user) {
        ensureDefaultBadgesExist();
        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);
        long totalGoals = goalRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).size();
        long completedGoals = goalRepository.countByUserIdAndStatus(user.getId(), GoalStatus.COMPLETED);
        long postsCount = postRepository.countByAuthorIdAndRemovedFalse(user.getId());
        int streak = profile != null ? profile.getLongestStreak() : 0;
        int followers = profile != null ? profile.getFollowersCount() : 0;

        for (Badge badge : badgeRepository.findAll()) {
            if (userBadgeRepository.existsByUserIdAndBadgeId(user.getId(), badge.getId())) {
                continue;
            }
            boolean earned = switch (badge.getCriteriaType()) {
                case "GOALS_CREATED" -> totalGoals >= badge.getCriteriaThreshold();
                case "GOALS_COMPLETED" -> completedGoals >= badge.getCriteriaThreshold();
                case "STREAK" -> streak >= badge.getCriteriaThreshold();
                case "POSTS" -> postsCount >= badge.getCriteriaThreshold();
                case "FOLLOWERS" -> followers >= badge.getCriteriaThreshold();
                default -> false;
            };
            if (earned) {
                UserBadge ub = new UserBadge();
                ub.setUser(user);
                ub.setBadge(badge);
                userBadgeRepository.save(ub);

                if (profile != null) {
                    profile.setPoints(profile.getPoints() + badge.getPointsReward());
                    userProfileRepository.save(profile);
                }

                notificationService.notify(
                    user,
                    null,
                    NotificationType.ACHIEVEMENT,
                    "Badge Earned: " + badge.getName(),
                    "Congratulations! You earned the \"" + badge.getName() + "\" badge (+" + badge.getPointsReward() + " pts).",
                    badge.getId()
                );
            }
        }
    }

    @Transactional(readOnly = true)
    public List<BadgeDto> getBadgesForUser(Long userId) {
        List<Badge> allBadges = badgeRepository.findAll();
        Map<Long, UserBadge> earnedMap = userBadgeRepository.findByUserIdOrderByEarnedAtDesc(userId).stream()
            .collect(Collectors.toMap(ub -> ub.getBadge().getId(), Function.identity(), (a, b) -> a));

        return allBadges.stream().map(b -> {
            UserBadge ub = earnedMap.get(b.getId());
            return new BadgeDto(
                b.getId(),
                b.getCode(),
                b.getName(),
                b.getDescription(),
                b.getIcon(),
                b.getPointsReward(),
                ub != null,
                ub != null ? ub.getEarnedAt() : null
            );
        }).toList();
    }
}
