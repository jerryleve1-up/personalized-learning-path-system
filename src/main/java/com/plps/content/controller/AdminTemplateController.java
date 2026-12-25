package com.plps.content.controller;

import com.plps.common.ApiResponse;
import com.plps.common.RoleConstants;
import com.plps.content.dto.TemplateRequest;
import com.plps.content.service.PathTemplateService;
import com.plps.security.RequireRole;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/templates")
@RequireRole(RoleConstants.ADMIN)
public class AdminTemplateController {

    private final PathTemplateService pathTemplateService;

    public AdminTemplateController(PathTemplateService pathTemplateService) {
        this.pathTemplateService = pathTemplateService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(pathTemplateService.listTemplates(keyword, status));
    }

    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(pathTemplateService.getTemplateDetail(id));
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody TemplateRequest req) {
        return ApiResponse.ok("路径模板创建成功", pathTemplateService.createTemplate(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @Valid @RequestBody TemplateRequest req) {
        return ApiResponse.ok("路径模板已更新", pathTemplateService.updateTemplate(id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        pathTemplateService.deleteTemplate(id);
        return ApiResponse.ok("路径模板已删除", null);
    }
}
