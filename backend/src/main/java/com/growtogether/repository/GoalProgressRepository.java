package com.growtogether.repository;

import com.growtogether.entity.GoalProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface GoalProgressRepository extends JpaRepository<GoalProgress, Long> {
    List<GoalProgress> findByGoalIdOrderByCreatedAtDesc(Long goalId);
    List<GoalProgress> findByUserIdAndLoggedDateGreaterThanEqualOrderByLoggedDateAsc(Long userId, LocalDate fromDate);
    List<GoalProgress> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
}
