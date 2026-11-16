package com.pathloom.common;

/**
 * 当前请求用户上下文，由 JwtAuthFilter 写入，请求结束必须清理。
 */
public final class UserContext {

    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId) {
        CURRENT.set(userId);
    }

    public static Long get() {
        return CURRENT.get();
    }

    public static Long require() {
        Long userId = CURRENT.get();
        if (userId == null) {
            throw BizException.unauthorized("登录已过期，请重新登录");
        }
        return userId;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
