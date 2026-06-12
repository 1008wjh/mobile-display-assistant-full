package com.mobile.assistant.admin.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 生成BCrypt密码Hash
 * 运行此程序生成admin123456的BCrypt hash
 */
public class GenerateBcryptHash {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String password = "admin123456";
        String hash = encoder.encode(password);

        System.out.println("========================================");
        System.out.println("密码: " + password);
        System.out.println("BCrypt Hash: " + hash);
        System.out.println("========================================");
        System.out.println("\n复制上面的Hash到数据库：");
        System.out.println("UPDATE admins SET password_hash = '" + hash + "' WHERE username = 'admin';");
        System.out.println("========================================");
    }
}
