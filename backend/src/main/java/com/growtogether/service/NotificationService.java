package com.growtogether.service;

import com.growtogether.dto.NotificationDtos.NotificationDto;
import com.growtogether.entity.*;
import com.growtogether.exception.ForbiddenException;
import com.growtogether.exception.ResourceNotFoundException;
import com.growtogether.repository.GoalRepository;
import com.growtogether.repository.NotificationRepository;
import com.growtogether.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final GoalRepository goalRepository;

    public NotificationService(
        NotificationRepository notificationRepository,
        UserRepository userRepository,
        GoalRepository goalRepository
    ) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.goalRepository = goalRepository;
    }

    @Transactional
    public void notify(User recipient, User actor, NotificationType type, String title, String message, Long referenceId) {
        if (recipient == null) {
            return;
        }
        if (actor != null && actor.getId().equals(recipient.getId()) && type != NotificationType.ACHIEVEMENT && type != NotificationType.GOAL_REMINDER) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setActor(actor);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceId(referenceId);
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public Page<NotificationDto> getUserNotifications(Long userId, int page, int size) {
        return notificationRepository
            .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
            .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationDto markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
            .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (!notification.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You cannot modify another user's notification.");
        }
        notification.setRead(true);
        return toDto(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsRead(userId);
    }

    @Transactional
    public List<NotificationDto> generateGoalReminders(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        LocalDate today = LocalDate.now();
        LocalDate upcoming = today.plusDays(3);
        List<Goal> dueSoon = goalRepository.findByUserIdAndStatusAndDeadlineBetween(
            userId, GoalStatus.ACTIVE, today, upcoming
        );

        return dueSoon.stream().map(goal -> {
            Notification n = new Notification();
            n.setUser(user);
            n.setType(NotificationType.GOAL_REMINDER);
            n.setTitle("Goal Deadline Approaching");
            n.setMessage("Your goal \"" + goal.getTitle() + "\" is due on " + goal.getDeadline()
                + " (" + goal.getProgressPercent() + "% completed). Keep your streak alive!");
            n.setReferenceId(goal.getId());
            return toDto(notificationRepository.save(n));
        }).toList();
    }

    private NotificationDto toDto(Notification n) {
        User actor = n.getActor();
        String actorAvatar = actor != null && actor.getProfile() != null ? actor.getProfile().getAvatarUrl() : null;
        return new NotificationDto(
            n.getId(),
            n.getType(),
            n.getTitle(),
            n.getMessage(),
            actor != null ? actor.getId() : null,
            actor != null ? actor.getUsername() : null,
            actorAvatar,
            n.getReferenceId(),
            n.isRead(),
            n.getCreatedAt()
        );
    }
}
