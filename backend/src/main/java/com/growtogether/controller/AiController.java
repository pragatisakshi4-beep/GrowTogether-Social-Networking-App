package com.growtogether.controller;

import com.growtogether.dto.AiDtos.*;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.service.AiAssistantService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiAssistantService aiAssistantService;

    public AiController(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    @GetMapping("/status")
    public ResponseEntity<AiStatusDto> getStatus() {
        return ResponseEntity.ok(aiAssistantService.getStatus());
    }

    @PostMapping("/goal-suggestions")
    public ResponseEntity<AiResponseDto> suggestGoals(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestBody(required = false) AiGoalSuggestionRequest request
    ) {
        AiGoalSuggestionRequest req = request != null ? request : new AiGoalSuggestionRequest(null, null, null);
        return ResponseEntity.ok(aiAssistantService.suggestGoals(user.getId(), req));
    }

    @PostMapping("/skill-recommendations")
    public ResponseEntity<AiResponseDto> recommendSkills(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestBody(required = false) AiSkillRequest request
    ) {
        AiSkillRequest req = request != null ? request : new AiSkillRequest(null, null, null);
        return ResponseEntity.ok(aiAssistantService.recommendSkills(user.getId(), req));
    }

    @PostMapping("/daily-motivation")
    public ResponseEntity<AiResponseDto> dailyMotivation(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestBody(required = false) AiMotivationRequest request
    ) {
        AiMotivationRequest req = request != null ? request : new AiMotivationRequest(null, null);
        return ResponseEntity.ok(aiAssistantService.dailyMotivation(user.getId(), req));
    }

    @PostMapping("/learning-plan")
    public ResponseEntity<AiResponseDto> learningPlan(@Valid @RequestBody AiLearningPlanRequest request) {
        return ResponseEntity.ok(aiAssistantService.createLearningPlan(request));
    }

    @PostMapping("/goal-coach")
    public ResponseEntity<AiResponseDto> goalCoach(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestBody(required = false) AiGoalCoachRequest request
    ) {
        AiGoalCoachRequest req = request != null ? request : new AiGoalCoachRequest(null);
        return ResponseEntity.ok(aiAssistantService.coachGoalProgress(user.getId(), req));
    }

    @PostMapping("/post-assist")
    public ResponseEntity<AiResponseDto> postAssist(@Valid @RequestBody AiPostAssistRequest request) {
        return ResponseEntity.ok(aiAssistantService.assistPost(request));
    }
}
