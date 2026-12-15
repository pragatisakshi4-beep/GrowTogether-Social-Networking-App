package com.growtogether.service;

import com.growtogether.dto.GoalDtos.*;
import com.growtogether.entity.*;
import com.growtogether.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    @Mock private GoalRepository goalRepository;
    @Mock private GoalProgressRepository goalProgressRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private BadgeService badgeService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private GoalService goalService;

    private User user;
    private UserProfile profile;
    private Goal goal;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(10L);
        user.setUsername("rohan_ai");

        profile = new UserProfile();
        profile.setUser(user);
        profile.setFullName("Rohan Verma");
        profile.setCurrentStreak(1);
        profile.setLongestStreak(1);
        profile.setPoints(50);

        goal = new Goal();
        goal.setId(100L);
        goal.setUser(user);
        goal.setTitle("Learn Spring Boot");
        goal.setCategory("Engineering");
        goal.setTargetValue(10);
        goal.setCurrentValue(8);
        goal.setUnit("modules");
        goal.setProgressPercent(80);
        goal.setStatus(GoalStatus.ACTIVE);
        goal.setStreakCount(1);
        goal.setLastActivityDate(LocalDate.now().minusDays(1));
    }

    @Test
    void logProgressIncrementsStreakCompletesGoalAndAwardsBadge() {
        when(goalRepository.findById(100L)).thenReturn(Optional.of(goal));
        when(goalRepository.save(any(Goal.class))).thenAnswer(inv -> inv.getArgument(0));
        when(goalProgressRepository.save(any(GoalProgress.class))).thenAnswer(inv -> inv.getArgument(0));
        when(goalProgressRepository.findByGoalIdOrderByCreatedAtDesc(100L)).thenReturn(List.of());
        when(userProfileRepository.findByUserId(10L)).thenReturn(Optional.of(profile));
        when(goalRepository.findByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(goal));

        GoalDto result = goalService.logProgress(10L, 100L, new LogProgressRequest(2, "Finished final modules", LocalDate.now()));

        assertEquals(100, result.progressPercent());
        assertEquals(GoalStatus.COMPLETED, result.status());
        assertEquals(2, result.streakCount());
        assertEquals(150, profile.getPoints());
        verify(notificationService).notify(eq(user), isNull(), eq(NotificationType.ACHIEVEMENT), anyString(), anyString(), eq(100L));
        verify(badgeService).evaluateAndAwardBadges(user);
    }
}
