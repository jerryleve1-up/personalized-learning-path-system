package com.plps.user.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class StudentProfile {

    private Long id;
    private Long studentId;
    private Long advisorTeacherId;
    private String learningGoal;
    private String targetKpIds;
    private BigDecimal weeklyStudyHours;
    private String learningPreference;
    private Integer entranceAssessed;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getAdvisorTeacherId() {
        return advisorTeacherId;
    }

    public void setAdvisorTeacherId(Long advisorTeacherId) {
        this.advisorTeacherId = advisorTeacherId;
    }

    public String getLearningGoal() {
        return learningGoal;
    }

    public void setLearningGoal(String learningGoal) {
        this.learningGoal = learningGoal;
    }

    public String getTargetKpIds() {
        return targetKpIds;
    }

    public void setTargetKpIds(String targetKpIds) {
        this.targetKpIds = targetKpIds;
    }

    public BigDecimal getWeeklyStudyHours() {
        return weeklyStudyHours;
    }

    public void setWeeklyStudyHours(BigDecimal weeklyStudyHours) {
        this.weeklyStudyHours = weeklyStudyHours;
    }

    public String getLearningPreference() {
        return learningPreference;
    }

    public void setLearningPreference(String learningPreference) {
        this.learningPreference = learningPreference;
    }

    public Integer getEntranceAssessed() {
        return entranceAssessed;
    }

    public void setEntranceAssessed(Integer entranceAssessed) {
        this.entranceAssessed = entranceAssessed;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
