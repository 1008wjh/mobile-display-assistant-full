package com.mobile.assistant.admin.auth.util;

import com.mobile.assistant.common.util.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 管理员密码加密工具
 * 优先使用 BCrypt 验证，回退到 SHA-256（兼容旧数据）
 */
public class AdminPasswordEncoder {

    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder();

    private AdminPasswordEncoder() {
    }

    public static String encode(String rawPassword) {
        return BCRYPT.encode(rawPassword);
    }

    public static boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        // BCrypt 哈希以 $2a$ 开头
        if (encodedPassword.startsWith("$2a$") || encodedPassword.startsWith("$2b$")) {
            return BCRYPT.matches(rawPassword, encodedPassword);
        }
        // 回退到 SHA-256
        return PasswordEncoder.matches(rawPassword, encodedPassword);
    }
}
