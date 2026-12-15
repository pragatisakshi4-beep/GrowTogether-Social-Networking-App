package com.growtogether.controller;

import com.growtogether.dto.NotificationDtos.NotificationDto;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<Page<NotificationDto>> getNotifications(
        @AuthenticationPrincipal CustomUserDetails user,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(notificationService.getUserNotifications(user.getId(), page, size));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(Map.of("unreadCount", notificationService.getUnreadCount(user.getId())));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationDto> markRead(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long notificationId
    ) {
        return ResponseEntity.ok(notificationService.markAsRead(user.getId(), notificationId));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, Integer>> markAllRead(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(Map.of("updated", notificationService.markAllAsRead(user.getId())));
    }

    @PostMapping("/check-reminders")
    public ResponseEntity<List<NotificationDto>> checkReminders(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(notificationService.generateGoalReminders(user.getId()));
    }
}
