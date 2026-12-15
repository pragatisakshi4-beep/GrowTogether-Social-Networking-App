package com.growtogether.controller;

import com.growtogether.dto.MessageDtos.*;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ConversationDto>> conversations(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(messageService.getConversations(user.getId()));
    }

    @GetMapping("/conversation/{partnerId}")
    public ResponseEntity<List<MessageDto>> conversation(
        @AuthenticationPrincipal CustomUserDetails user,
        @PathVariable Long partnerId
    ) {
        return ResponseEntity.ok(messageService.getConversation(user.getId(), partnerId));
    }

    @PostMapping
    public ResponseEntity<MessageDto> sendMessage(
        @AuthenticationPrincipal CustomUserDetails user,
        @Valid @RequestBody SendMessageRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.sendMessage(user.getId(), request));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(Map.of("unreadCount", messageService.getUnreadCount(user.getId())));
    }
}
