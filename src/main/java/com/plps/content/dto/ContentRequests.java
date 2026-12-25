package com.plps.content.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public final class ContentRequests {

    private ContentRequests() {}

    public static class CourseReq {
        @NotBlank(message = "课程编码不能为空")
        @Size(max = 64, message = "课程编码不能超过 64 个字符")
        private String courseCode;

        @NotBlank(message = "课程名称不能为空")
        @Size(max = 128, message = "课程名称不能超过 128 个字符")
        private String title;

        private String description;
        private String difficulty = "BEGINNER";

        @DecimalMin(value = "0.0", message = "总学时不能为负数")
        private BigDecimal totalHours;

        private Integer status = 1;
        private List<Long> tagIds;

        public String getCourseCode() { return courseCode; }
        public void setCourseCode(String courseCode) { this.courseCode = courseCode; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public BigDecimal getTotalHours() { return totalHours; }
        public void setTotalHours(BigDecimal totalHours) { this.totalHours = totalHours; }
        public Integer getStatus() { return status; }
        public void setStatus(Integer status) { this.status = status; }
        public List<Long> getTagIds() { return tagIds; }
        public void setTagIds(List<Long> tagIds) { this.tagIds = tagIds; }
    }

    public static class ChapterReq {
        @NotNull(message = "所属课程不能为空")
        private Long courseId;

        @NotBlank(message = "章节标题不能为空")
        @Size(max = 128, message = "章节标题不能超过 128 个字符")
        private String title;

        @Min(value = 1, message = "排序号需大于 0")
        private Integer sortOrder = 1;

        @DecimalMin(value = "0.1", message = "预计学时需大于 0")
        private BigDecimal estimatedHours = BigDecimal.ONE;

        public Long getCourseId() { return courseId; }
        public void setCourseId(Long courseId) { this.courseId = courseId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Integer getSortOrder() { return sortOrder; }
        public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
        public BigDecimal getEstimatedHours() { return estimatedHours; }
        public void setEstimatedHours(BigDecimal estimatedHours) { this.estimatedHours = estimatedHours; }
    }

    public static class LessonReq {
        @NotNull(message = "所属课程不能为空")
        private Long courseId;

        @NotNull(message = "所属章节不能为空")
        private Long chapterId;

        @NotNull(message = "关联知识点不能为空")
        private Long kpId;

        @NotBlank(message = "课时标题不能为空")
        @Size(max = 128, message = "课时标题不能超过 128 个字符")
        private String title;

        @Min(value = 1, message = "排序号需大于 0")
        private Integer sortOrder = 1;

        @Min(value = 5, message = "预计时长需不少于 5 分钟")
        private Integer estimatedMinutes = 30;

        public Long getCourseId() { return courseId; }
        public void setCourseId(Long courseId) { this.courseId = courseId; }
        public Long getChapterId() { return chapterId; }
        public void setChapterId(Long chapterId) { this.chapterId = chapterId; }
        public Long getKpId() { return kpId; }
        public void setKpId(Long kpId) { this.kpId = kpId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Integer getSortOrder() { return sortOrder; }
        public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
        public Integer getEstimatedMinutes() { return estimatedMinutes; }
        public void setEstimatedMinutes(Integer estimatedMinutes) { this.estimatedMinutes = estimatedMinutes; }
    }

    public static class KpReq {
        @NotBlank(message = "知识点编码不能为空")
        @Size(max = 64, message = "知识点编码不能超过 64 个字符")
        private String kpCode;

        @NotNull(message = "所属课程不能为空")
        private Long courseId;

        @NotBlank(message = "知识点名称不能为空")
        @Size(max = 128, message = "知识点名称不能超过 128 个字符")
        private String name;

        private String description;
        private String difficulty = "BEGINNER";
        private List<Long> prerequisiteKpIds;
        private List<Long> tagIds;

        public String getKpCode() { return kpCode; }
        public void setKpCode(String kpCode) { this.kpCode = kpCode; }
        public Long getCourseId() { return courseId; }
        public void setCourseId(Long courseId) { this.courseId = courseId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getDifficulty() { return difficulty; }
        public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
        public List<Long> getPrerequisiteKpIds() { return prerequisiteKpIds; }
        public void setPrerequisiteKpIds(List<Long> prerequisiteKpIds) { this.prerequisiteKpIds = prerequisiteKpIds; }
        public List<Long> getTagIds() { return tagIds; }
        public void setTagIds(List<Long> tagIds) { this.tagIds = tagIds; }
    }

    public static class TagReq {
        @NotBlank(message = "标签名称不能为空")
        @Size(max = 64, message = "标签名称不能超过 64 个字符")
        private String name;

        private String category = "GENERAL";

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
    }

    public static class ResourceLinkReq {
        @NotNull(message = "关联知识点不能为空")
        private Long kpId;

        private Long lessonId;

        @NotBlank(message = "资源类型不能为空")
        private String resourceType;

        @NotBlank(message = "资源标题不能为空")
        @Size(max = 128, message = "资源标题不能超过 128 个字符")
        private String title;

        @NotBlank(message = "资源地址不能为空")
        @Size(max = 500, message = "资源地址不能超过 500 个字符")
        private String resourceUrl;

        public Long getKpId() { return kpId; }
        public void setKpId(Long kpId) { this.kpId = kpId; }
        public Long getLessonId() { return lessonId; }
        public void setLessonId(Long lessonId) { this.lessonId = lessonId; }
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getResourceUrl() { return resourceUrl; }
        public void setResourceUrl(String resourceUrl) { this.resourceUrl = resourceUrl; }
    }
}
