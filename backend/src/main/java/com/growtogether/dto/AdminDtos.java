package com.growtogether.dto;

import com.growtogether.entity.ReportStatus;
import com.growtogether.entity.Role;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public class AdminDtos {

    public record AdminStatsDto(
        long totalUsers,
        long activeUsers,
        long totalPosts,
        long totalGoals,
        long completedGoals,
        long pendingReports,
        long totalMessages
    ) {}

    public record AdminUserDto(
        Long id,
        String username,
        String email,
        String fullName,
        Role role,
        boolean enabled,
        boolean locked,
        int points,
        int currentStreak,
        LocalDateTime createdAt
    ) {}

    public record UpdateUserStatusRequest(
        Boolean enabled,
        Boolean locked,
        Role role
    ) {}

    public record ReportDto(
        Long id,
        Long postId,
        String postContent,
        String postAuthorUsername,
        boolean postRemoved,
        String reporterUsername,
        String reason,
        String details,
        ReportStatus status,
        String reviewedByUsername,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt
    ) {}

    public record ResolveReportRequest(
        @NotNull(message = "Action is required")
        String action // REMOVE_POST or DISMISS
    ) {}

    public record PlatformActivityDto(
        String type,
        String summary,
        String actorUsername,
        LocalDateTime timestamp
    ) {}

    public record AdminDashboardDto(
        AdminStatsDto stats,
        List<PlatformActivityDto> recentActivity
    ) {}
}
