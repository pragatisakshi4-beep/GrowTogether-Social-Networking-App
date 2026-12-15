package com.growtogether.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public class AiDtos {

    public record AiStatusDto(
        boolean liveAiConfigured,
        String activeMode,
        String provider,
        String pythonServiceUrl,
        String notice
    ) {}

    public record AiGoalSuggestionRequest(
        @Size(max = 500) String interests,
        @Size(max = 200) String currentLevel,
        @Size(max = 200) String timeAvailablePerWeek
    ) {}

    public record AiSkillRequest(
        @Size(max = 500) String interests,
        @Size(max = 500) String currentSkills,
        @Size(max = 200) String careerTarget
    ) {}

    public record AiMotivationRequest(
        @Size(max = 200) String mood,
        @Size(max = 200) String focusArea
    ) {}

    public record AiLearningPlanRequest(
        @NotBlank(message = "Topic or goal is required")
        @Size(max = 300) String topic,
        @Size(max = 100) String durationWeeks,
        @Size(max = 100) String level
    ) {}

    public record AiGoalCoachRequest(
        Long goalId
    ) {}

    public record AiPostAssistRequest(
        @NotBlank(message = "Draft or topic is required")
        @Size(max = 3000) String draft,
        @Size(max = 60) String tone,
        @Size(max = 60) String category
    ) {}

    public record AiResponseDto(
        String feature,
        String mode,
        String modeLabel,
        boolean liveAi,
        String disclaimer,
        String headline,
        String content,
        List<String> items
    ) {}
}
