package com.growtogether.service;

import com.growtogether.dto.GoalDtos.*;
import com.growtogether.entity.*;
import com.growtogether.exception.ForbiddenException;
import com.growtogether.exception.ResourceNotFoundException;
import com.growtogether.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalProgressRepository goalProgressRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final BadgeService badgeService;
    private final NotificationService notificationService;

    public GoalService(
        GoalRepository goalRepository,
        GoalProgressRepository goalProgressRepository,
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        BadgeService badgeService,
        NotificationService notificationService
    ) {
        this.goalRepository = goalRepository;
        this.goalProgressRepository = goalProgressRepository;
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.badgeService = badgeService;
        this.notificationService = notificationService;
    }

    @Transactional
    public GoalDto createGoal(Long userId, CreateGoalRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Goal goal = new Goal();
        goal.setUser(user);
        goal.setTitle(request.title().trim());
        goal.setDescription(request.description() != null ? request.description().trim() : "");
        goal.setCategory(request.category().trim());
        goal.setTargetValue(request.targetValue());
        goal.setCurrentValue(0);
        goal.setUnit(request.unit().trim());
        goal.setProgressPercent(0);
        goal.setStatus(GoalStatus.ACTIVE);
        goal.setDeadline(request.deadline());

        goal = goalRepository.save(goal);
        badgeService.evaluateAndAwardBadges(user);
        return toDto(goal);
    }

    @Transactional(readOnly = true)
    public List<GoalDto> getUserGoals(Long userId) {
        return goalRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(this::toDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public GoalDto getGoal(Long userId, Long goalId) {
        Goal goal = findOwnedGoal(userId, goalId);
        return toDto(goal);
    }

    @Transactional
    public GoalDto updateGoal(Long userId, Long goalId, UpdateGoalRequest request) {
        Goal goal = findOwnedGoal(userId, goalId);

        if (request.title() != null && !request.title().isBlank()) {
            goal.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            goal.setDescription(request.description().trim());
        }
        if (request.category() != null && !request.category().isBlank()) {
            goal.setCategory(request.category().trim());
        }
        if (request.targetValue() != null && request.targetValue() > 0) {
            goal.setTargetValue(request.targetValue());
            int pct = Math.min(100, (int) Math.round((goal.getCurrentValue() * 100.0) / goal.getTargetValue()));
            goal.setProgressPercent(pct);
        }
        if (request.unit() != null && !request.unit().isBlank()) {
            goal.setUnit(request.unit().trim());
        }
        if (request.deadline() != null) {
            goal.setDeadline(request.deadline());
        }
        if (request.status() != null) {
            goal.setStatus(request.status());
            if (request.status() == GoalStatus.COMPLETED && goal.getCompletedAt() == null) {
                goal.setCompletedAt(LocalDateTime.now());
                goal.setProgressPercent(100);
            }
        }

        goal = goalRepository.save(goal);
        badgeService.evaluateAndAwardBadges(goal.getUser());
        return toDto(goal);
    }

    @Transactional
    public void deleteGoal(Long userId, Long goalId) {
        Goal goal = findOwnedGoal(userId, goalId);
        goalRepository.delete(goal);
    }

    @Transactional
    public GoalDto logProgress(Long userId, Long goalId, LogProgressRequest request) {
        Goal goal = findOwnedGoal(userId, goalId);
        User user = goal.getUser();
        LocalDate activityDate = request.loggedDate() != null ? request.loggedDate() : LocalDate.now();

        int newValue = Math.min(goal.getTargetValue(), goal.getCurrentValue() + request.progressDelta());
        int newPercent = Math.min(100, (int) Math.round((newValue * 100.0) / Math.max(1, goal.getTargetValue())));

        goal.setCurrentValue(newValue);
        goal.setProgressPercent(newPercent);

        // Update goal daily streak
        LocalDate prevDate = goal.getLastActivityDate();
        if (prevDate == null) {
            goal.setStreakCount(1);
        } else if (prevDate.equals(activityDate.minusDays(1))) {
            goal.setStreakCount(goal.getStreakCount() + 1);
        } else if (!prevDate.equals(activityDate)) {
            goal.setStreakCount(1);
        }
        goal.setLastActivityDate(activityDate);

        boolean justCompleted = false;
        if (newPercent >= 100 && goal.getStatus() != GoalStatus.COMPLETED) {
            goal.setStatus(GoalStatus.COMPLETED);
            goal.setCompletedAt(LocalDateTime.now());
            justCompleted = true;
        }
        goal = goalRepository.save(goal);

        GoalProgress log = new GoalProgress();
        log.setGoal(goal);
        log.setUser(user);
        log.setProgressDelta(request.progressDelta());
        log.setProgressAfter(newPercent);
        log.setActivityNote(request.activityNote().trim());
        log.setLoggedDate(activityDate);
        goalProgressRepository.save(log);

        // Update user profile streak and points
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        if (profile != null) {
            int maxGoalStreak = goalRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .mapToInt(Goal::getStreakCount)
                .max()
                .orElse(1);
            profile.setCurrentStreak(Math.max(profile.getCurrentStreak(), maxGoalStreak));
            profile.setLongestStreak(Math.max(profile.getLongestStreak(), profile.getCurrentStreak()));
            profile.setPoints(profile.getPoints() + (justCompleted ? 100 : 20));
            userProfileRepository.save(profile);
        }

        if (justCompleted) {
            notificationService.notify(
                user,
                null,
                NotificationType.ACHIEVEMENT,
                "Goal Completed!",
                "Amazing work! You completed \"" + goal.getTitle() + "\" and earned +100 growth points.",
                goal.getId()
            );
        }

        badgeService.evaluateAndAwardBadges(user);
        return toDto(goal);
    }

    @Transactional(readOnly = true)
    public ProgressReportDto getProgressReport(Long userId) {
        List<Goal> goals = goalRepository.findByUserIdOrderByCreatedAtDesc(userId);
        int active = (int) goals.stream().filter(g -> g.getStatus() == GoalStatus.ACTIVE).count();
        int completed = (int) goals.stream().filter(g -> g.getStatus() == GoalStatus.COMPLETED).count();
        int avgPercent = goals.isEmpty() ? 0 :
            (int) Math.round(goals.stream().mapToInt(Goal::getProgressPercent).average().orElse(0));

        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        LocalDate start = LocalDate.now().minusDays(13);
        List<GoalProgress> logs = goalProgressRepository
            .findByUserIdAndLoggedDateGreaterThanEqualOrderByLoggedDateAsc(userId, start);

        Map<LocalDate, List<GoalProgress>> grouped = logs.stream()
            .collect(Collectors.groupingBy(GoalProgress::getLoggedDate));

        List<DailyActivityPoint> chart = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            LocalDate d = start.plusDays(i);
            List<GoalProgress> dayLogs = grouped.getOrDefault(d, List.of());
            int units = dayLogs.stream().mapToInt(GoalProgress::getProgressDelta).sum();
            chart.add(new DailyActivityPoint(d, dayLogs.size(), units));
        }

        List<BadgeDto> badges = badgeService.getBadgesForUser(userId);
        int earnedBadges = (int) badges.stream().filter(BadgeDto::earned).count();

        return new ProgressReportDto(
            goals.size(),
            active,
            completed,
            avgPercent,
            profile != null ? profile.getCurrentStreak() : 0,
            profile != null ? profile.getLongestStreak() : 0,
            profile != null ? profile.getPoints() : 0,
            earnedBadges,
            chart,
            badges
        );
    }

    private Goal findOwnedGoal(Long userId, Long goalId) {
        Goal goal = goalRepository.findById(goalId)
            .orElseThrow(() -> new ResourceNotFoundException("Goal not found."));
        if (!goal.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have access to this goal.");
        }
        return goal;
    }

    private GoalDto toDto(Goal goal) {
        List<GoalProgressDto> logs = goalProgressRepository.findByGoalIdOrderByCreatedAtDesc(goal.getId()).stream()
            .limit(8)
            .map(l -> new GoalProgressDto(
                l.getId(),
                goal.getId(),
                l.getProgressDelta(),
                l.getProgressAfter(),
                l.getActivityNote(),
                l.getLoggedDate(),
                l.getCreatedAt()
            ))
            .toList();

        return new GoalDto(
            goal.getId(),
            goal.getTitle(),
            goal.getDescription(),
            goal.getCategory(),
            goal.getTargetValue(),
            goal.getCurrentValue(),
            goal.getUnit(),
            goal.getProgressPercent(),
            goal.getStatus(),
            goal.getDeadline(),
            goal.getStreakCount(),
            goal.getLastActivityDate(),
            goal.getCompletedAt(),
            goal.getCreatedAt(),
            logs
        );
    }
}
