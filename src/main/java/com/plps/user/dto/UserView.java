package com.plps.user.dto;

import java.time.LocalDateTime;

public class UserView {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private String email;
    private String phone;
    private Integer status;
    private Long advisorTeacherId;
    private String advisorTeacherName;
    private Integer entranceAssessed;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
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
