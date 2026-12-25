package com.plps.content.controller;

import com.plps.common.ApiResponse;
import com.plps.content.entity.Tag;
import com.plps.content.service.ContentService;
import com.plps.content.service.PathTemplateService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 面向已登录用户的只读课程目录与知识点接口（供学员选目标、教师调整路径时查询）。
 */
@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final ContentService contentService;
    private final PathTemplateService pathTemplateService;

    public CatalogController(ContentService contentService, PathTemplateService pathTemplateService) {
        this.contentService = contentService;
        this.pathTemplateService = pathTemplateService;
    }

    @GetMapping("/courses")
    public ApiResponse<List<Map<String, Object>>> courses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) Long tagId) {
        return ApiResponse.ok(contentService.listCourses(keyword, difficulty, tagId, 1));
    }

    @GetMapping("/courses/{id}/tree")
    public ApiResponse<Map<String, Object>> courseTree(@PathVariable Long id) {
        return ApiResponse.ok(contentService.getCourseTree(id));
    }

    @GetMapping("/knowledge-points")
    public ApiResponse<List<Map<String, Object>>> knowledgePoints(
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(contentService.listKnowledgePoints(courseId, keyword, null, null));
    }

    @GetMapping("/tags")
    public ApiResponse<List<Tag>> tags() {
        return ApiResponse.ok(contentService.listTags(null));
    }

    @GetMapping("/templates")
    public ApiResponse<List<Map<String, Object>>> templates() {
        return ApiResponse.ok(pathTemplateService.listTemplates(null, 1));
    }
}
