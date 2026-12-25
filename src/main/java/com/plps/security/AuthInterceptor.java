package com.plps.security;

import com.plps.common.BusinessException;
import com.plps.user.entity.SysUser;
import com.plps.user.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final SysUserMapper sysUserMapper;

    public AuthInterceptor(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        LoginUser sessionUser = session == null ? null : (LoginUser) session.getAttribute(UserContext.SESSION_KEY);

        if (sessionUser == null) {
            return rejectUnauthenticated(request, response);
        }

        // 实时核验账号状态与最新角色（防止停用账号继续操作）
        SysUser dbUser = sysUserMapper.selectById(sessionUser.getId());
        if (dbUser == null || dbUser.getStatus() == null || dbUser.getStatus() != 1) {
            session.invalidate();
            return rejectUnauthenticated(request, response);
        }

        LoginUser refreshed = new LoginUser(dbUser.getId(), dbUser.getUsername(), dbUser.getRealName(), dbUser.getRole());
        session.setAttribute(UserContext.SESSION_KEY, refreshed);
        UserContext.set(refreshed);

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null) {
            boolean allowed = Arrays.asList(requireRole.value()).contains(refreshed.getRole());
            if (!allowed) {
                throw BusinessException.forbidden("当前角色无权访问该页面或接口");
            }
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean rejectUnauthenticated(HttpServletRequest request, HttpServletResponse response) throws Exception {
        String uri = request.getRequestURI();
        if (uri != null && uri.startsWith("/api/")) {
            throw BusinessException.unauthorized("未登录或会话已过期，请重新登录");
        }
        String query = request.getQueryString();
        String target = (uri == null ? "/" : uri) + (query != null && !query.isBlank() ? "?" + query : "");
        String encoded = URLEncoder.encode(target, StandardCharsets.UTF_8);
        response.sendRedirect("/login?next=" + encoded);
        return false;
    }
}
