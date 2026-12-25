package com.plps.user.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class StudentProfileView {

    private Long studentId;
    private String username;
    private String realName;
    private String email;
    private String phone;
    private Integer status;
    private Long advisorTeacherId;
    private String advisorTeacherName;
    private String learningGoal;
    private String targetKpIds;
    private BigDecimal weeklyStudyHours;
    private String learningPreference;
    private Integer entranceAssessed;
    private LocalDateTime createdAt;

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Long getAdvisorTeacherId() {
        return advisorTeacherId;
    }

    public void setAdvisorTeacherId(Long advisorTeacherId) {
        this.advisorTeacherId = advisorTeacherId;
    }

    public String getAdvisorTeacherName() {
        return advisorTeacherName;
    }

    public void setAdvisorTeacherName(String advisorTeacherName) {
        this.advisorTeacherName = advisorTeacherName;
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
}
