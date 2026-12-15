package com.growtogether.dto;

import com.growtogether.entity.GoalStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class GoalDtos {

    public record CreateGoalRequest(
        @NotBlank(message = "Goal title is required")
        @Size(min = 3, max = 180, message = "Title must be between 3 and 180 characters")
        String title,

        @Size(max = 2000, message = "Description cannot exceed 2000 characters")
        String description,

        @NotBlank(message = "Category is required")
        String category,

        @Min(value = 1, message = "Target value must be at least 1")
        int targetValue,

        @NotBlank(message = "Unit is required")
        String unit,

        LocalDate deadline
    ) {}

    public record UpdateGoalRequest(
        @Size(min = 3, max = 180, message = "Title must be between 3 and 180 characters")
        String title,

        @Size(max = 2000, message = "Description cannot exceed 2000 characters")
        String description,

        String category,
        Integer targetValue,
        String unit,
        LocalDate deadline,
        GoalStatus status
    ) {}

    public record LogProgressRequest(
        @Min(value = 1, message = "Progress increment must be at least 1")
        int progressDelta,

        @NotBlank(message = "Activity note is required")
        @Size(max = 500, message = "Activity note cannot exceed 500 characters")
        String activityNote,

        LocalDate loggedDate
    ) {}

    public record GoalProgressDto(
        Long id,
        Long goalId,
        int progressDelta,
        int progressAfter,
        String activityNote,
        LocalDate loggedDate,
        LocalDateTime createdAt
    ) {}

    public record GoalDto(
        Long id,
        String title,
        String description,
        String category,
        int targetValue,
        int currentValue,
        String unit,
        int progressPercent,
        GoalStatus status,
        LocalDate deadline,
        int streakCount,
        LocalDate lastActivityDate,
        LocalDateTime completedAt,
        LocalDateTime createdAt,
        List<GoalProgressDto> recentLogs
    ) {}

    public record BadgeDto(
        Long id,
        String code,
        String name,
        String description,
        String icon,
        int pointsReward,
        boolean earned,
        LocalDateTime earnedAt
    ) {}

    public record DailyActivityPoint(
        LocalDate date,
        int logsCount,
        int progressUnits
    ) {}

    public record ProgressReportDto(
        int totalGoals,
        int activeGoals,
        int completedGoals,
        int averageCompletionPercent,
        int currentStreak,
        int longestStreak,
        int totalPoints,
        int earnedBadgesCount,
        List<DailyActivityPoint> last14DaysActivity,
        List<BadgeDto> badges
    ) {}
}
