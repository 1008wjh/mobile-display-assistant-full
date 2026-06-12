package com.mobile.assistant.admin.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 密码验证测试工具
 * 用于测试BCrypt hash是否正确
 */
public class TestBcryptHash {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        // 测试密码
        String password = "admin123456";

        // 生成一个新的hash
        String newHash = encoder.encode(password);
        System.out.println("========================================");
        System.out.println("密码: " + password);
        System.out.println("新生成的Hash: " + newHash);
        System.out.println("验证结果: " + encoder.matches(password, newHash));
        System.out.println("========================================");

        // 测试当前数据库中的hash
        String dbHash = "$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW";
        System.out.println("\n数据库中的Hash: " + dbHash);
        System.out.println("数据库Hash验证结果: " + encoder.matches(password, dbHash));
        System.out.println("========================================");

        // 输出用于更新数据库的SQL
        System.out.println("\n更新SQL:");
        System.out.println("UPDATE admins SET password_hash = '" + newHash + "' WHERE username = 'admin';");
    }
}
