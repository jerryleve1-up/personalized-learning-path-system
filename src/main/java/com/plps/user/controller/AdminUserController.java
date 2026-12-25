package com.plps.user.controller;

import com.plps.common.ApiResponse;
import com.plps.common.PageResult;
import com.plps.common.RoleConstants;
import com.plps.security.RequireRole;
import com.plps.user.dto.ResetPasswordRequest;
import com.plps.user.dto.UserCreateRequest;
import com.plps.user.dto.UserStatusRequest;
import com.plps.user.dto.UserUpdateRequest;
import com.plps.user.dto.UserView;
import com.plps.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequireRole(RoleConstants.ADMIN)
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/users")
    public ApiResponse<PageResult<UserView>> listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResponse.ok(userService.listUsers(keyword, role, status, page, size));
    }

    @PostMapping("/users")
    public ApiResponse<UserView> createUser(@Valid @RequestBody UserCreateRequest body) {
        return ApiResponse.ok("账号创建成功", userService.createUser(body));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<UserView> updateUser(@PathVariable Long id,
                                            @Valid @RequestBody UserUpdateRequest body) {
        return ApiResponse.ok("账号信息已更新", userService.updateUser(id, body));
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<UserView> changeStatus(@PathVariable Long id,
                                              @Valid @RequestBody UserStatusRequest body) {
        String label = body.getStatus() == 1 ? "账号已启用" : "账号已停用";
        return ApiResponse.ok(label, userService.updateStatus(id, body.getStatus()));
    }

    @PutMapping("/users/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id,
                                           @Valid @RequestBody ResetPasswordRequest body) {
        userService.resetPassword(id, body.getNewPassword());
        return ApiResponse.ok("密码重置成功", null);
    }

    @GetMapping("/teachers")
    public ApiResponse<List<UserView>> listTeachers() {
        return ApiResponse.ok(userService.listActiveTeachers());
    }
}
