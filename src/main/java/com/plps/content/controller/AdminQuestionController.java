package com.plps.content.controller;

import com.plps.common.ApiResponse;
import com.plps.common.RoleConstants;
import com.plps.content.dto.QuestionRequest;
import com.plps.content.entity.Question;
import com.plps.content.service.QuestionService;
import com.plps.security.RequireRole;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/questions")
@RequireRole(RoleConstants.ADMIN)
public class AdminQuestionController {

    private final QuestionService questionService;

    public AdminQuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(
            @RequestParam(required = false) Long kpId,
            @RequestParam(required = false) String questionType,
            @RequestParam(required = false) String usageScope,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(questionService.listQuestions(kpId, questionType, usageScope, difficulty, status, keyword));
    }

    @PostMapping
    public ApiResponse<Question> create(@Valid @RequestBody QuestionRequest req) {
        return ApiResponse.ok("题目创建成功", questionService.createQuestion(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<Question> update(@PathVariable Long id, @Valid @RequestBody QuestionRequest req) {
        return ApiResponse.ok("题目已更新", questionService.updateQuestion(id, req));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Question> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        return ApiResponse.ok("题目状态已更新", questionService.updateStatus(id, body.get("status")));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        questionService.deleteQuestion(id);
        return ApiResponse.ok("题目已删除", null);
    }
}
