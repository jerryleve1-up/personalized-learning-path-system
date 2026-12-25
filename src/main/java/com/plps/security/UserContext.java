package com.plps.security;

import com.plps.common.BusinessException;

public final class UserContext {

    public static final String SESSION_KEY = "PLPS_LOGIN_USER";

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw BusinessException.unauthorized("请先登录系统");
        }
        return user;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
