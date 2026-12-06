package com.todoflow.common;

import lombok.Getter;

/**
 * 当前登录用户上下文：拦截器解析令牌后写入，请求结束时清理
 * 用 ThreadLocal 而不是往每个方法传参，避免 Service 层被 userId 污染
 */
public final class UserContext {

    private static final ThreadLocal<Holder> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId, String username, String role) {
        HOLDER.set(new Holder(userId, username, role));
    }

    public static Long getUserId() {
        Holder holder = HOLDER.get();
        if (holder == null || holder.userId == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        return holder.userId;
    }

    public static String getUsername() {
        Holder holder = HOLDER.get();
        return holder == null ? null : holder.username;
    }

    public static String getRole() {
        Holder holder = HOLDER.get();
        return holder == null ? null : holder.role;
    }

    public static boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(getRole());
    }

    public static void clear() {
        HOLDER.remove();
    }

    @Getter
    private static final class Holder {
        private final Long userId;
        private final String username;
        private final String role;

        private Holder(Long userId, String username, String role) {
            this.userId = userId;
            this.username = username;
            this.role = role;
        }
    }
}
