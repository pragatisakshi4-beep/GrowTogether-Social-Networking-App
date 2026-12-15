package com.growtogether.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

public class ProfileDtos {

    public record UserProfileDto(
        Long userId,
        String username,
        String email,
        String role,
        String fullName,
        String headline,
        String bio,
        String location,
        String avatarUrl,
        String coverUrl,
        String website,
        List<String> skills,
        List<String> interests,
        int followersCount,
        int followingCount,
        int currentStreak,
        int longestStreak,
        int points,
        long postsCount,
        long completedGoalsCount,
        boolean followingByCurrentUser,
        boolean ownProfile
    ) {}

    public record UpdateProfileRequest(
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @Size(max = 180, message = "Headline cannot exceed 180 characters")
        String headline,

        @Size(max = 2000, message = "Bio cannot exceed 2000 characters")
        String bio,

        @Size(max = 120, message = "Location cannot exceed 120 characters")
        String location,

        @Size(max = 255, message = "Website cannot exceed 255 characters")
        String website,

        List<String> skills,
        List<String> interests
    ) {}

    public record FollowUserDto(
        Long userId,
        String username,
        String fullName,
        String headline,
        String avatarUrl,
        int currentStreak,
        boolean followingByCurrentUser
    ) {}
}
