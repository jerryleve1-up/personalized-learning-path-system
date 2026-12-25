package com.plps.warning.controller;

import com.plps.common.ApiResponse;
import com.plps.common.RoleConstants;
import com.plps.security.RequireRole;
import com.plps.warning.dto.WarningRuleRequest;
import com.plps.warning.entity.WarningRule;
import com.plps.warning.service.WarningRuleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/warning-rules")
@RequireRole(RoleConstants.ADMIN)
public class AdminWarningRuleController {

    private final WarningRuleService warningRuleService;

    public AdminWarningRuleController(WarningRuleService warningRuleService) {
        this.warningRuleService = warningRuleService;
    }

    @GetMapping
    public ApiResponse<List<WarningRule>> list() {
        return ApiResponse.ok(warningRuleService.listAll());
    }

    @PostMapping
    public ApiResponse<WarningRule> create(@Valid @RequestBody WarningRuleRequest req) {
        return ApiResponse.ok("预警规则创建成功", warningRuleService.createRule(req));
    }

    @PutMapping("/{id}")
    public ApiResponse<WarningRule> update(@PathVariable Long id, @Valid @RequestBody WarningRuleRequest req) {
        return ApiResponse.ok("预警规则已更新", warningRuleService.updateRule(id, req));
    }
}
