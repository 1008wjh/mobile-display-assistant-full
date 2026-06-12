package com.mobile.assistant.admin.config;

public class AdminContext {

    private static final ThreadLocal<Long> ADMIN_ID_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<String> TOKEN_HOLDER = new ThreadLocal<>();

    private AdminContext() {
    }

    public static void set(Long adminId, String role) {
        ADMIN_ID_HOLDER.set(adminId);
        ROLE_HOLDER.set(role);
    }

    public static void setToken(String token) {
        TOKEN_HOLDER.set(token);
    }

    public static Long getAdminId() {
        return ADMIN_ID_HOLDER.get();
    }

    public static String getRole() {
        return ROLE_HOLDER.get();
    }

    public static String getToken() {
        return TOKEN_HOLDER.get();
    }

    public static long requiredAdminId() {
        Long adminId = ADMIN_ID_HOLDER.get();
        if (adminId == null) {
            throw new RuntimeException("未登录或登录已过期");
        }
        return adminId;
    }

    public static boolean isSuperAdmin() {
        return "super_admin".equals(ROLE_HOLDER.get());
    }

    public static void clear() {
        ADMIN_ID_HOLDER.remove();
        ROLE_HOLDER.remove();
        TOKEN_HOLDER.remove();
    }
}
