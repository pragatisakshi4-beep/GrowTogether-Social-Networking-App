package com.growtogether.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public class MessageDtos {

    public record SendMessageRequest(
        @NotNull(message = "Receiver ID is required")
        Long receiverId,

        @NotBlank(message = "Message content cannot be empty")
        @Size(max = 3000, message = "Message cannot exceed 3000 characters")
        String content
    ) {}

    public record MessageDto(
        Long id,
        Long senderId,
        String senderUsername,
        String senderFullName,
        String senderAvatarUrl,
        Long receiverId,
        String receiverUsername,
        String receiverFullName,
        String content,
        boolean read,
        LocalDateTime readAt,
        LocalDateTime createdAt,
        boolean mine
    ) {}

    public record ConversationDto(
        Long partnerId,
        String partnerUsername,
        String partnerFullName,
        String partnerHeadline,
        String partnerAvatarUrl,
        String lastMessage,
        LocalDateTime lastMessageAt,
        long unreadCount
    ) {}
}
