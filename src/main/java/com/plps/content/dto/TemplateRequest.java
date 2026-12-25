package com.plps.content.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class TemplateRequest {

    @NotBlank(message = "模板名称不能为空")
    @Size(max = 128, message = "模板名称不能超过 128 个字符")
    private String templateName;

    @Size(max = 128, message = "适用群体不能超过 128 个字符")
    private String targetAudience;

    private String description;
    private Integer status = 1;

    @Valid
    private List<ItemReq> items;

    public static class ItemReq {
        @NotNull(message = "阶段序号不能为空")
        @Min(value = 1, message = "阶段序号需从 1 开始")
        private Integer stageNo;

        @NotBlank(message = "阶段名称不能为空")
        private String stageName;

        @NotNull(message = "请选择课程")
        private Long courseId;

        private Long chapterId;
        private Long lessonId;

        @NotNull(message = "请选择知识点")
        private Long kpId;

        @Min(value = 1, message = "排序号需大于 0")
        private Integer sortOrder = 1;

        @Min(value = 5, message = "预计时长不少于 5 分钟")
        private Integer estimatedMinutes = 30;

        public Integer getStageNo() { return stageNo; }
        public void setStageNo(Integer stageNo) { this.stageNo = stageNo; }
        public String getStageName() { return stageName; }
        public void setStageName(String stageName) { this.stageName = stageName; }
        public Long getCourseId() { return courseId; }
        public void setCourseId(Long courseId) { this.courseId = courseId; }
        public Long getChapterId() { return chapterId; }
        public void setChapterId(Long chapterId) { this.chapterId = chapterId; }
        public Long getLessonId() { return lessonId; }
        public void setLessonId(Long lessonId) { this.lessonId = lessonId; }
        public Long getKpId() { return kpId; }
        public void setKpId(Long kpId) { this.kpId = kpId; }
        public Integer getSortOrder() { return sortOrder; }
        public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
        public Integer getEstimatedMinutes() { return estimatedMinutes; }
        public void setEstimatedMinutes(Integer estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public List<ItemReq> getItems() { return items; }
    public void setItems(List<ItemReq> items) { this.items = items; }
}
