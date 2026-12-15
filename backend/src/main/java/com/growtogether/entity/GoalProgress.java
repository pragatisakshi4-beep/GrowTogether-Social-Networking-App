package com.growtogether.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "goal_progress",
    indexes = {
        @Index(name = "idx_goal_progress_goal_date", columnList = "goal_id, logged_date"),
        @Index(name = "idx_goal_progress_user_date", columnList = "user_id, logged_date")
    }
)
public class GoalProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id", nullable = false, foreignKey = @ForeignKey(name = "fk_goal_progress_goal"))
    private Goal goal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_goal_progress_user"))
    private User user;

    @Column(name = "progress_delta", nullable = false)
    private int progressDelta;

    @Column(name = "progress_after", nullable = false)
    private int progressAfter;

    @Column(name = "activity_note", nullable = false, length = 500)
    private String activityNote;

    @Column(name = "logged_date", nullable = false)
    private LocalDate loggedDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.loggedDate == null) {
            this.loggedDate = LocalDate.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Goal getGoal() { return goal; }
    public void setGoal(Goal goal) { this.goal = goal; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public int getProgressDelta() { return progressDelta; }
    public void setProgressDelta(int progressDelta) { this.progressDelta = progressDelta; }

    public int getProgressAfter() { return progressAfter; }
    public void setProgressAfter(int progressAfter) { this.progressAfter = progressAfter; }

    public String getActivityNote() { return activityNote; }
    public void setActivityNote(String activityNote) { this.activityNote = activityNote; }

    public LocalDate getLoggedDate() { return loggedDate; }
    public void setLoggedDate(LocalDate loggedDate) { this.loggedDate = loggedDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
