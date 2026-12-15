package com.growtogether.controller;

import com.growtogether.dto.ProfileDtos.*;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {

    private final UserProfileService userProfileService;

    public UserProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileDto> getMyProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(userProfileService.getMyProfile(user.getId()));
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileDto> updateMyProfile(
        @AuthenticationPrincipal CustomUserDetails user,
        @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(userProfileService.updateProfile(user.getId(), request));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserProfileDto> uploadAvatar(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(userProfileService.uploadAvatar(user.getId(), file));
    }

    @PostMapping(value = "/me/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserProfileDto> uploadCover(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(userProfileService.uploadCover(user.getId(), file));
    }

    @GetMapping("/search")
    public ResponseEntity<Page<FollowUserDto>> searchUsers(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestParam(defaultValue = "") String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "12") int size
    ) {
        return ResponseEntity.ok(userProfileService.searchUsers(q, user.getId(), page, size));
    }

    @GetMapping("/suggestions")
    public ResponseEntity<List<FollowUserDto>> getSuggestions(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(userProfileService.getSuggestedUsers(user.getId()));
    }

    @GetMapping("/{username}")
    public ResponseEntity<UserProfileDto> getProfile(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable String username
    ) {
        return ResponseEntity.ok(userProfileService.getProfileByUsername(username, user.getId()));
    }

    @PostMapping("/{targetUserId}/follow")
    public ResponseEntity<UserProfileDto> follow(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long targetUserId
    ) {
        return ResponseEntity.ok(userProfileService.followUser(user.getId(), targetUserId));
    }

    @DeleteMapping("/{targetUserId}/follow")
    public ResponseEntity<UserProfileDto> unfollow(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long targetUserId
    ) {
        return ResponseEntity.ok(userProfileService.unfollowUser(user.getId(), targetUserId));
    }

    @GetMapping("/{targetUserId}/followers")
    public ResponseEntity<List<FollowUserDto>> followers(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long targetUserId
    ) {
        return ResponseEntity.ok(userProfileService.getFollowers(targetUserId, user.getId()));
    }

    @GetMapping("/{targetUserId}/following")
    public ResponseEntity<List<FollowUserDto>> following(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long targetUserId
    ) {
        return ResponseEntity.ok(userProfileService.getFollowing(targetUserId, user.getId()));
    }
}
