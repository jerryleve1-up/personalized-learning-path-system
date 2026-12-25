package com.plps.content.entity;

import java.time.LocalDateTime;

public class KpPrerequisite {

    private Long id;
    private Long kpId;
    private Long prerequisiteKpId;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getKpId() { return kpId; }
    public void setKpId(Long kpId) { this.kpId = kpId; }
    public Long getPrerequisiteKpId() { return prerequisiteKpId; }
    public void setPrerequisiteKpId(Long prerequisiteKpId) { this.prerequisiteKpId = prerequisiteKpId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
