package com.plps.common;

import java.util.Set;

public final class RoleConstants {

    public static final String STUDENT = "STUDENT";
    public static final String TEACHER = "TEACHER";
    public static final String ADMIN = "ADMIN";

    public static final Set<String> ALL_ROLES = Set.of(STUDENT, TEACHER, ADMIN);

    private RoleConstants() {
    }

    public static String labelOf(String role) {
        if (role == null) {
            return "未知角色";
        }
        return switch (role) {
            case STUDENT -> "学员";
            case TEACHER -> "教师（导师）";
            case ADMIN -> "系统管理员";
            default -> role;
        };
    }
}
