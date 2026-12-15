package com.growtogether.service;

import com.growtogether.dto.AiDtos.*;
import com.growtogether.entity.Goal;
import com.growtogether.entity.UserProfile;
import com.growtogether.exception.ResourceNotFoundException;
import com.growtogether.repository.GoalRepository;
import com.growtogether.repository.UserProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Service
public class AiAssistantService {

    private final UserProfileRepository userProfileRepository;
    private final GoalRepository goalRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String geminiApiKey;
    private final String openaiApiKey;
    private final int timeoutMs;

    public AiAssistantService(
        UserProfileRepository userProfileRepository,
        GoalRepository goalRepository,
        ObjectMapper objectMapper,
        @Value("${growtogether.ai.gemini-api-key:}") String geminiApiKey,
        @Value("${growtogether.ai.openai-api-key:}") String openaiApiKey,
        @Value("${growtogether.ai.request-timeout-ms:12000}") int timeoutMs
    ) {
        this.userProfileRepository = userProfileRepository;
        this.goalRepository = goalRepository;
        this.objectMapper = objectMapper;
        this.geminiApiKey = geminiApiKey != null ? geminiApiKey.trim() : "";
        this.openaiApiKey = openaiApiKey != null ? openaiApiKey.trim() : "";
        this.timeoutMs = timeoutMs;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(Math.min(timeoutMs, 5000)))
            .build();
    }

    public AiStatusDto getStatus() {
        boolean live = !geminiApiKey.isEmpty() || !openaiApiKey.isEmpty();
        String provider = !geminiApiKey.isEmpty() ? "GEMINI" : (!openaiApiKey.isEmpty() ? "OPENAI" : "NONE");
        return new AiStatusDto(
            live,
            live ? "LIVE_AI" : "DEMO_MODE",
            provider,
            live ? "Direct HTTPS API (" + provider + ")" : "Local Demo Mode",
            live
                ? "Live AI enabled via configured " + provider + " API key."
                : "Demo Mode active: Set GEMINI_API_KEY or OPENAI_API_KEY in backend environment variables to enable live AI responses."
        );
    }

    @Transactional(readOnly = true)
    public AiResponseDto suggestGoals(Long userId, AiGoalSuggestionRequest req) {
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("interests", nonBlankOr(req.interests(), profile != null ? profile.getInterests() : "Full-Stack Development, Personal Productivity"));
        payload.put("currentLevel", nonBlankOr(req.currentLevel(), "Intermediate"));
        payload.put("timeAvailablePerWeek", nonBlankOr(req.timeAvailablePerWeek(), "6 hours/week"));
        return generate("goal-suggestions", payload);
    }

    @Transactional(readOnly = true)
    public AiResponseDto recommendSkills(Long userId, AiSkillRequest req) {
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("interests", nonBlankOr(req.interests(), profile != null ? profile.getInterests() : "Software Engineering, AI"));
        payload.put("currentSkills", nonBlankOr(req.currentSkills(), profile != null ? profile.getSkills() : "Java, React"));
        payload.put("careerTarget", nonBlankOr(req.careerTarget(), "Senior Software Builder"));
        return generate("skill-recommendations", payload);
    }

    @Transactional(readOnly = true)
    public AiResponseDto dailyMotivation(Long userId, AiMotivationRequest req) {
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("mood", nonBlankOr(req.mood(), "Motivated"));
        payload.put("focusArea", nonBlankOr(req.focusArea(), profile != null && profile.getInterests() != null ? profile.getInterests() : "Daily Learning"));
        return generate("daily-motivation", payload);
    }

    public AiResponseDto createLearningPlan(AiLearningPlanRequest req) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("topic", req.topic().trim());
        payload.put("durationWeeks", nonBlankOr(req.durationWeeks(), "4"));
        payload.put("level", nonBlankOr(req.level(), "Intermediate"));
        return generate("learning-plan", payload);
    }

    @Transactional(readOnly = true)
    public AiResponseDto coachGoalProgress(Long userId, AiGoalCoachRequest req) {
        Goal goal;
        if (req.goalId() != null) {
            goal = goalRepository.findById(req.goalId())
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found."));
            if (!goal.getUser().getId().equals(userId)) {
                throw new ResourceNotFoundException("Goal not found.");
            }
        } else {
            List<Goal> goals = goalRepository.findByUserIdOrderByCreatedAtDesc(userId);
            goal = goals.isEmpty() ? null : goals.get(0);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("goalTitle", goal != null ? goal.getTitle() : "Build Daily Growth Habit");
        payload.put("progressPercent", goal != null ? goal.getProgressPercent() : 0);
        payload.put("streakCount", goal != null ? goal.getStreakCount() : 0);
        return generate("goal-coach", payload);
    }

    public AiResponseDto assistPost(AiPostAssistRequest req) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("draft", req.draft().trim());
        payload.put("tone", nonBlankOr(req.tone(), "Professional & Engaging"));
        payload.put("category", nonBlankOr(req.category(), "Career & Learning"));
        return generate("post-assist", payload);
    }

    private AiResponseDto generate(String feature, Map<String, Object> payload) {
        if (!geminiApiKey.isEmpty()) {
            try {
                return callGemini(feature, payload);
            } catch (Exception ignored) {
                return buildDemoResponse(feature, payload, "Live Gemini API call failed; showing clearly labeled Demo Mode guidance.");
            }
        }
        if (!openaiApiKey.isEmpty()) {
            try {
                return callOpenAi(feature, payload);
            } catch (Exception ignored) {
                return buildDemoResponse(feature, payload, "Live OpenAI API call failed; showing clearly labeled Demo Mode guidance.");
            }
        }
        return buildDemoResponse(
            feature,
            payload,
            "Demo Mode: Responses are rule-based templates. Set GEMINI_API_KEY or OPENAI_API_KEY to enable live AI."
        );
    }

    private AiResponseDto callGemini(String feature, Map<String, Object> payload) throws Exception {
        String prompt = buildPrompt(feature, payload);
        Map<String, Object> body = Map.of(
            "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
            "generationConfig", Map.of("temperature", 0.7, "responseMimeType", "application/json")
        );
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + geminiApiKey))
            .timeout(Duration.ofMillis(timeoutMs))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
            .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IllegalStateException("Gemini API HTTP " + resp.statusCode());
        }
        String text = objectMapper.readTree(resp.body())
            .path("candidates").path(0).path("content").path("parts").path(0).path("text").asText();
        return parseLiveJson(feature, "GEMINI", text);
    }

    private AiResponseDto callOpenAi(String feature, Map<String, Object> payload) throws Exception {
        String prompt = buildPrompt(feature, payload);
        Map<String, Object> body = Map.of(
            "model", "gpt-4o-mini",
            "response_format", Map.of("type", "json_object"),
            "messages", List.of(
                Map.of("role", "system", "content", "You are Grow AI on GrowTogether. Reply strictly as JSON with keys: headline, content, items (array of 3-5 strings)."),
                Map.of("role", "user", "content", prompt)
            )
        );
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://api.openai.com/v1/chat/completions"))
            .timeout(Duration.ofMillis(timeoutMs))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + openaiApiKey)
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
            .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IllegalStateException("OpenAI API HTTP " + resp.statusCode());
        }
        String text = objectMapper.readTree(resp.body())
            .path("choices").path(0).path("message").path("content").asText();
        return parseLiveJson(feature, "OPENAI", text);
    }

    private AiResponseDto parseLiveJson(String feature, String provider, String jsonText) {
        JsonNode node = objectMapper.readTree(jsonText);
        List<String> items = new ArrayList<>();
        node.path("items").forEach(i -> items.add(i.asText()));
        return new AiResponseDto(
            feature,
            "LIVE_AI",
            "Live AI (" + provider + ")",
            true,
            "Generated live by " + provider + ".",
            node.path("headline").asText("Grow AI"),
            node.path("content").asText(""),
            items
        );
    }

    private String buildPrompt(String feature, Map<String, Object> payload) {
        return "You are Grow AI, a supportive personal growth mentor. Feature: " + feature
            + ". User context: " + objectMapper.writeValueAsString(payload)
            + ". Return JSON with keys: headline (string), content (string), items (array of 3-5 concise strings).";
    }

    private AiResponseDto buildDemoResponse(String feature, Map<String, Object> payload, String disclaimer) {
        String modeLabel = "Demo Mode (Simulated Assistant)";

        return switch (feature) {
            case "goal-suggestions" -> {
                String interests = String.valueOf(payload.getOrDefault("interests", "Personal Growth"));
                String hours = String.valueOf(payload.getOrDefault("timeAvailablePerWeek", "6 hours/week"));
                yield new AiResponseDto(
                    feature, "DEMO_MODE", modeLabel, false, disclaimer,
                    "Suggested Learning Goals for " + interests,
                    "Tailored to your " + hours + " availability:",
                    List.of(
                        "Ship 1 hands-on milestone project in " + interests.split(",")[0].trim() + " over 21 days",
                        "Log 25 minutes of deliberate practice daily for a 7-day streak",
                        "Share 2 progress posts on GrowTogether to invite peer feedback"
                    )
                );
            }
            case "skill-recommendations" -> {
                String target = String.valueOf(payload.getOrDefault("careerTarget", "Software Engineer"));
                String current = String.valueOf(payload.getOrDefault("currentSkills", "Core Fundamentals"));
                yield new AiResponseDto(
                    feature, "DEMO_MODE", modeLabel, false, disclaimer,
                    "Recommended Next Skills for " + target,
                    "Building upon your current skills (" + current + "):",
                    List.of(
                        "Clean System Architecture & REST API Design",
                        "Automated Testing (JUnit, Mockito & Integration Tests)",
                        "Applied AI Workflow Integration & Prompt Evaluation",
                        "Clear Technical Writing & Knowledge Sharing"
                    )
                );
            }
            case "daily-motivation" -> {
                String focus = String.valueOf(payload.getOrDefault("focusArea", "your main goal"));
                yield new AiResponseDto(
                    feature, "DEMO_MODE", modeLabel, false, disclaimer,
                    "Daily Momentum Check-In",
                    "Consistency outperforms perfection. Dedicate one focused 25-minute block today toward " + focus + " and log it to protect your streak.",
                    List.of(
                        "Pick the smallest concrete next step",
                        "Eliminate tab distractions for 25 minutes",
                        "Celebrate completion by logging progress"
                    )
                );
            }
            case "learning-plan" -> {
                String topic = String.valueOf(payload.getOrDefault("topic", "Full-Stack Engineering"));
                String weeks = String.valueOf(payload.getOrDefault("durationWeeks", "4"));
                yield new AiResponseDto(
                    feature, "DEMO_MODE", modeLabel, false, disclaimer,
                    weeks + "-Week Learning Plan: " + topic,
                    "Structured week-by-week execution roadmap:",
                    List.of(
                        "Week 1: Core fundamentals & environment setup for " + topic,
                        "Week 2: Build a small working prototype applying key concepts",
                        "Week 3: Add tests, error handling, and real-world edge cases",
                        "Week 4: Finalize documentation and share your outcome with GrowTogether"
                    )
                );
            }
            case "goal-coach" -> {
                String title = String.valueOf(payload.getOrDefault("goalTitle", "Active Goal"));
                int pct = ((Number) payload.getOrDefault("progressPercent", 0)).intValue();
                int streak = ((Number) payload.getOrDefault("streakCount", 0)).intValue();
                yield new AiResponseDto(
                    feature, "DEMO_MODE", modeLabel, false, disclaimer,
                    "Goal Progress Review: " + title + " (" + pct + "%)",
                    "Current streak: " + streak + " days. Keep momentum steady with manageable daily increments:",
                    List.of(
                        "Divide remaining work into 15-25 minute daily milestones",
                        "Update progress right after completing each session",
                        "Post a weekly progress reflection for community accountability"
                    )
                );
            }
            default -> {
                String draft = String.valueOf(payload.getOrDefault("draft", "Sharing my learning journey."));
                String category = String.valueOf(payload.getOrDefault("category", "Growth"));
                yield new AiResponseDto(
                    "post-assist", "DEMO_MODE", modeLabel, false, disclaimer,
                    "Polished Post Suggestion",
                    "Milestone update (" + category + "): " + draft + "\n\nWhat helped most was breaking the work into daily steps and staying consistent. Would love to hear how others approach this!",
                    List.of("#GrowTogether", "#" + category.replaceAll("\\s+", ""), "#LearningInPublic")
                );
            }
        };
    }

    private String nonBlankOr(String candidate, String fallback) {
        return (candidate != null && !candidate.isBlank()) ? candidate.trim() : fallback;
    }
}
