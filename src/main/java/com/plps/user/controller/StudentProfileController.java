package com.plps.user.controller;

import com.plps.common.ApiResponse;
import com.plps.common.RoleConstants;
import com.plps.security.RequireRole;
import com.plps.user.dto.StudentProfileView;
import com.plps.user.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class StudentProfileController {

    private final UserService userService;

    public StudentProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/api/students/{studentId}/profile")
    public ApiResponse<StudentProfileView> getProfile(@PathVariable Long studentId) {
        return ApiResponse.ok(userService.getStudentProfile(studentId));
    }

    @GetMapping("/api/teacher/students")
    @RequireRole({RoleConstants.TEACHER, RoleConstants.ADMIN})
    public ApiResponse<List<StudentProfileView>> listManagedStudents() {
        return ApiResponse.ok(userService.listManagedStudents());
    }
}
