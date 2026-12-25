package com.plps.web;

import com.plps.common.BusinessException;
import com.plps.common.RoleConstants;
import com.plps.security.DataScopeChecker;
import com.plps.security.RequireRole;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 服务端页面路由守卫：所有业务页面 HTML 存放在 classpath:/pages/ 下，
 * 只能经由本控制器校验登录态、角色与数据范围后下发，确保直接输入地址同样受限。
 */
@Controller
public class PageRouteController {

    private final DataScopeChecker dataScopeChecker;

    public PageRouteController(DataScopeChecker dataScopeChecker) {
        this.dataScopeChecker = dataScopeChecker;
    }

    @GetMapping("/login")
    public ResponseEntity<String> loginPage() {
        return servePage("pages/login.html");
    }

    @GetMapping({"/", "/messages"})
    public ResponseEntity<String> commonAppPages() {
        return servePage("pages/app.html");
    }

    @GetMapping({
            "/student/assessment",
            "/student/path",
            "/student/checkin",
            "/student/reports"
    })
    @RequireRole(RoleConstants.STUDENT)
    public ResponseEntity<String> studentPages() {
        return servePage("pages/app.html");
    }

    @GetMapping({
            "/teacher/paths",
            "/teacher/warnings",
            "/teacher/students"
    })
    @RequireRole({RoleConstants.TEACHER, RoleConstants.ADMIN})
    public ResponseEntity<String> teacherPages() {
        return servePage("pages/app.html");
    }

    @GetMapping({
            "/admin/users",
            "/admin/content",
            "/admin/dashboard",
            "/admin/system"
    })
    @RequireRole(RoleConstants.ADMIN)
    public ResponseEntity<String> adminPages() {
        return servePage("pages/app.html");
    }

    @GetMapping("/students/{studentId}/archive")
    public ResponseEntity<String> studentArchivePage(@PathVariable Long studentId) {
        dataScopeChecker.assertCanAccessStudent(studentId);
        return servePage("pages/app.html");
    }

    private ResponseEntity<String> servePage(String classpathLocation) {
        try {
            ClassPathResource resource = new ClassPathResource(classpathLocation);
            String html = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
                    .body(html);
        } catch (IOException ex) {
            throw BusinessException.notFound("页面资源加载失败");
        }
    }
}
