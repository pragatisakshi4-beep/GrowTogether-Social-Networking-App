package com.growtogether.dto;

import com.growtogether.entity.NotificationType;
import java.time.LocalDateTime;

public class NotificationDtos {

    public record NotificationDto(
        Long id,
        NotificationType type,
        String title,
        String message,
        Long actorId,
        String actorUsername,
        String actorAvatarUrl,
        Long referenceId,
        boolean read,
        LocalDateTime createdAt
    ) {}
}
