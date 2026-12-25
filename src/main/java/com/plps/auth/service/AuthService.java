package com.plps.auth.service;

import com.plps.auth.dto.LoginRequest;
import com.plps.auth.dto.LoginResponse;
import com.plps.auth.dto.LoginResponse.MenuItem;
import com.plps.common.BusinessException;
import com.plps.common.RoleConstants;
import com.plps.security.LoginUser;
import com.plps.security.UserContext;
import com.plps.user.entity.StudentProfile;
import com.plps.user.entity.SysUser;
import com.plps.user.mapper.StudentProfileMapper;
import com.plps.user.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final StudentProfileMapper studentProfileMapper;
    private final PasswordEncoder passwordEncoder;

    public AuthService(SysUserMapper sysUserMapper,
                       StudentProfileMapper studentProfileMapper,
                       PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.studentProfileMapper = studentProfileMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String username = request.getUsername().trim();
        SysUser user = sysUserMapper.selectByUsername(username);
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw BusinessException.forbidden("该账号已被停用，请联系系统管理员");
        }

        HttpSession oldSession = httpRequest.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = httpRequest.getSession(true);
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getRealName(), user.getRole());
        session.setAttribute(UserContext.SESSION_KEY, loginUser);

        return buildLoginResponse(user);
    }

    public void logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        UserContext.clear();
    }

    public LoginResponse currentUserProfile() {
        LoginUser current = UserContext.require();
        SysUser user = sysUserMapper.selectById(current.getId());
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在或已失效");
        }
        return buildLoginResponse(user);
    }

    public LoginResponse buildLoginResponse(SysUser user) {
        LoginResponse resp = new LoginResponse();
        resp.setId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setRealName(user.getRealName());
        resp.setRole(user.getRole());
        resp.setRoleLabel(RoleConstants.labelOf(user.getRole()));
        resp.setEmail(user.getEmail());
        resp.setPhone(user.getPhone());

        if (RoleConstants.STUDENT.equals(user.getRole())) {
            StudentProfile profile = studentProfileMapper.selectByStudentId(user.getId());
            resp.setEntranceAssessed(profile != null && Integer.valueOf(1).equals(profile.getEntranceAssessed()));
        }

        resp.setMenus(buildMenusForRole(user.getRole()));
        return resp;
    }

    public List<MenuItem> buildMenusForRole(String role) {
        if (RoleConstants.STUDENT.equals(role)) {
            return List.of(
                    new MenuItem("workbench", "工作台首页", "/", null, true),
                    new MenuItem("assessment", "入学测评", "/student/assessment", "阶段3", false),
                    new MenuItem("my-path", "我的学习路径", "/student/path", "阶段3", false),
                    new MenuItem("checkin", "学习打卡与测验", "/student/checkin", "阶段4", false),
                    new MenuItem("reports", "学习报告与档案", "/student/reports", "阶段4", false),
                    new MenuItem("messages", "消息中心", "/messages", "阶段3", false)
            );
        }
        if (RoleConstants.TEACHER.equals(role)) {
            return List.of(
                    new MenuItem("workbench", "工作台首页", "/", null, true),
                    new MenuItem("teacher-paths", "路径审核与管理", "/teacher/paths", "阶段3", false),
                    new MenuItem("teacher-warnings", "进度预警与干预", "/teacher/warnings", "阶段5", false),
                    new MenuItem("teacher-students", "所辖学员档案", "/teacher/students", null, true),
                    new MenuItem("messages", "消息中心", "/messages", "阶段3", false)
            );
        }
        return List.of(
                new MenuItem("workbench", "工作台首页", "/", null, true),
                new MenuItem("admin-users", "用户与权限管理", "/admin/users", null, true),
                new MenuItem("admin-content", "课程与内容管理", "/admin/content", "阶段2", false),
                new MenuItem("admin-dashboard", "全局数据看板", "/admin/dashboard", "阶段5", false),
                new MenuItem("admin-system", "预警规则与系统设置", "/admin/system", "阶段2", false),
                new MenuItem("messages", "消息中心", "/messages", "阶段3", false)
        );
    }
}
