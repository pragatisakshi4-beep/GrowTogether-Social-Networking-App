package com.growtogether.repository;

import com.growtogether.entity.Goal;
import com.growtogether.entity.GoalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface GoalRepository extends JpaRepository<Goal, Long> {
    List<Goal> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Goal> findByUserIdAndStatusOrderByDeadlineAsc(Long userId, GoalStatus status);
    List<Goal> findByUserIdAndStatusAndDeadlineBetween(Long userId, GoalStatus status, LocalDate start, LocalDate end);
    long countByUserIdAndStatus(Long userId, GoalStatus status);
    long countByStatus(GoalStatus status);
}
