package com.plps.content.controller;

import com.plps.common.ApiResponse;
import com.plps.common.RoleConstants;
import com.plps.content.dto.ContentRequests.*;
import com.plps.content.entity.*;
import com.plps.content.service.ContentService;
import com.plps.security.RequireRole;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequireRole(RoleConstants.ADMIN)
public class AdminContentController {

    private final ContentService contentService;

    public AdminContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    /* Courses */
    @GetMapping("/courses")
    public ApiResponse<List<Map<String, Object>>> listCourses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(contentService.listCourses(keyword, difficulty, tagId, status));
    }

    @GetMapping("/courses/{id}/tree")
    public ApiResponse<Map<String, Object>> courseTree(@PathVariable Long id) {
        return ApiResponse.ok(contentService.getCourseTree(id));
    }

    @PostMapping("/courses")
    public ApiResponse<Course> createCourse(@Valid @RequestBody CourseReq req) {
        return ApiResponse.ok("课程创建成功", contentService.createCourse(req));
    }

    @PutMapping("/courses/{id}")
    public ApiResponse<Course> updateCourse(@PathVariable Long id, @Valid @RequestBody CourseReq req) {
        return ApiResponse.ok("课程已更新", contentService.updateCourse(id, req));
    }

    @PutMapping("/courses/{id}/status")
    public ApiResponse<Course> updateCourseStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        return ApiResponse.ok("课程状态已更新", contentService.updateCourseStatus(id, body.get("status")));
    }

    /* Chapters */
    @PostMapping("/chapters")
    public ApiResponse<Chapter> createChapter(@Valid @RequestBody ChapterReq req) {
        return ApiResponse.ok("章节创建成功", contentService.createChapter(req));
    }

    @PutMapping("/chapters/{id}")
    public ApiResponse<Chapter> updateChapter(@PathVariable Long id, @Valid @RequestBody ChapterReq req) {
        return ApiResponse.ok("章节已更新", contentService.updateChapter(id, req));
    }

    @DeleteMapping("/chapters/{id}")
    public ApiResponse<Void> deleteChapter(@PathVariable Long id) {
        contentService.deleteChapter(id);
        return ApiResponse.ok("章节已删除", null);
    }

    /* Lessons */
    @GetMapping("/lessons")
    public ApiResponse<List<Map<String, Object>>> listLessons(@RequestParam(required = false) Long courseId) {
        return ApiResponse.ok(contentService.listAllLessons(courseId));
    }

    @PostMapping("/lessons")
    public ApiResponse<Lesson> createLesson(@Valid @RequestBody LessonReq req) {
        return ApiResponse.ok("课时创建成功", contentService.createLesson(req));
    }

    @PutMapping("/lessons/{id}")
    public ApiResponse<Lesson> updateLesson(@PathVariable Long id, @Valid @RequestBody LessonReq req) {
        return ApiResponse.ok("课时已更新", contentService.updateLesson(id, req));
    }

    @DeleteMapping("/lessons/{id}")
    public ApiResponse<Void> deleteLesson(@PathVariable Long id) {
        contentService.deleteLesson(id);
        return ApiResponse.ok("课时已删除", null);
    }

    /* Knowledge Points */
    @GetMapping("/knowledge-points")
    public ApiResponse<List<Map<String, Object>>> listKnowledgePoints(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) Long tagId) {
        return ApiResponse.ok(contentService.listKnowledgePoints(courseId, keyword, difficulty, tagId));
    }

    @PostMapping("/knowledge-points")
    public ApiResponse<KnowledgePoint> createKp(@Valid @RequestBody KpReq req) {
        return ApiResponse.ok("知识点创建成功", contentService.createKnowledgePoint(req));
    }

    @PutMapping("/knowledge-points/{id}")
    public ApiResponse<KnowledgePoint> updateKp(@PathVariable Long id, @Valid @RequestBody KpReq req) {
        return ApiResponse.ok("知识点已更新", contentService.updateKnowledgePoint(id, req));
    }

    @DeleteMapping("/knowledge-points/{id}")
    public ApiResponse<Void> deleteKp(@PathVariable Long id) {
        contentService.deleteKnowledgePoint(id);
        return ApiResponse.ok("知识点已删除", null);
    }

    /* Tags */
    @GetMapping("/tags")
    public ApiResponse<List<Tag>> listTags(@RequestParam(required = false) String category) {
        return ApiResponse.ok(contentService.listTags(category));
    }

    @PostMapping("/tags")
    public ApiResponse<Tag> createTag(@Valid @RequestBody TagReq req) {
        return ApiResponse.ok("标签创建成功", contentService.createTag(req));
    }

    @DeleteMapping("/tags/{id}")
    public ApiResponse<Void> deleteTag(@PathVariable Long id) {
        contentService.deleteTag(id);
        return ApiResponse.ok("标签已删除", null);
    }

    /* Learning Resources */
    @GetMapping("/resources")
    public ApiResponse<List<Map<String, Object>>> listResources(
            @RequestParam(required = false) Long kpId,
            @RequestParam(required = false) Long lessonId,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(contentService.listResources(kpId, lessonId, resourceType, keyword));
    }

    @PostMapping("/resources")
    public ApiResponse<LearningResource> createLinkResource(@Valid @RequestBody ResourceLinkReq req) {
        return ApiResponse.ok("学习资源添加成功", contentService.createLinkResource(req));
    }

    @PostMapping("/resources/upload")
    public ApiResponse<LearningResource> uploadResource(
            @RequestParam("file") MultipartFile file,
            @RequestParam("kpId") Long kpId,
            @RequestParam(value = "lessonId", required = false) Long lessonId,
            @RequestParam(value = "resourceType", defaultValue = "DOCUMENT") String resourceType,
            @RequestParam(value = "title", required = false) String title) {
        return ApiResponse.ok("资源上传成功", contentService.uploadResource(file, kpId, lessonId, resourceType, title));
    }

    @DeleteMapping("/resources/{id}")
    public ApiResponse<Void> deleteResource(@PathVariable Long id) {
        contentService.deleteResource(id);
        return ApiResponse.ok("学习资源已删除", null);
    }
}
