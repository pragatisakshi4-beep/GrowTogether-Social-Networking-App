package com.growtogether.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "badges",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_badges_code", columnNames = "code")
    }
)
public class Badge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false, length = 60)
    private String icon;

    @Column(name = "criteria_type", nullable = false, length = 50)
    private String criteriaType;

    @Column(name = "criteria_threshold", nullable = false)
    private int criteriaThreshold = 1;

    @Column(name = "points_reward", nullable = false)
    private int pointsReward = 50;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    public String getCriteriaType() { return criteriaType; }
    public void setCriteriaType(String criteriaType) { this.criteriaType = criteriaType; }

    public int getCriteriaThreshold() { return criteriaThreshold; }
    public void setCriteriaThreshold(int criteriaThreshold) { this.criteriaThreshold = criteriaThreshold; }

    public int getPointsReward() { return pointsReward; }
    public void setPointsReward(int pointsReward) { this.pointsReward = pointsReward; }
}
