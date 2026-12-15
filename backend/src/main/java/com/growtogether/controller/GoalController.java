package com.growtogether.controller;

import com.growtogether.dto.GoalDtos.*;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.service.BadgeService;
import com.growtogether.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goalService;
    private final BadgeService badgeService;

    public GoalController(GoalService goalService, BadgeService badgeService) {
        this.goalService = goalService;
        this.badgeService = badgeService;
    }

    @GetMapping
    public ResponseEntity<List<GoalDto>> getGoals(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(goalService.getUserGoals(user.getId()));
    }

    @PostMapping
    public ResponseEntity<GoalDto> createGoal(
        @AuthenticationPrincipal CustomUserDetails user,
        @Valid @RequestBody CreateGoalRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(goalService.createGoal(user.getId(), request));
    }

    @GetMapping("/{goalId}")
    public ResponseEntity<GoalDto> getGoal(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long goalId
    ) {
        return ResponseEntity.ok(goalService.getGoal(user.getId(), goalId));
    }

    @PutMapping("/{goalId}")
    public ResponseEntity<GoalDto> updateGoal(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long goalId,
        @Valid @RequestBody UpdateGoalRequest request
    ) {
        return ResponseEntity.ok(goalService.updateGoal(user.getId(), goalId, request));
    }

    @DeleteMapping("/{goalId}")
    public ResponseEntity<Map<String, String>> deleteGoal(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long goalId
    ) {
        goalService.deleteGoal(user.getId(), goalId);
        return ResponseEntity.ok(Map.of("message", "Goal deleted successfully."));
    }

    @PostMapping("/{goalId}/progress")
    public ResponseEntity<GoalDto> logProgress(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long goalId,
        @Valid @RequestBody LogProgressRequest request
    ) {
        return ResponseEntity.ok(goalService.logProgress(user.getId(), goalId, request));
    }

    @GetMapping("/report")
    public ResponseEntity<ProgressReportDto> getReport(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(goalService.getProgressReport(user.getId()));
    }

    @GetMapping("/badges")
    public ResponseEntity<List<BadgeDto>> getBadges(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(badgeService.getBadgesForUser(user.getId()));
    }
}
