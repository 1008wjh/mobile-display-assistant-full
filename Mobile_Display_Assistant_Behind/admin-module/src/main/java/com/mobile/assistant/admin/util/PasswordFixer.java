package com.mobile.assistant.admin.util;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * 密码修复工具 - 修复admin用户密码
 */
public class PasswordFixer {
    public static void main(String[] args) {
        try {
            // 1. 生成BCrypt hash
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            String password = "admin123456";
            String hash = encoder.encode(password);

            System.out.println("密码: " + password);
            System.out.println("BCrypt Hash: " + hash);
            System.out.println("验证结果: " + encoder.matches(password, hash));

            // 2. 数据库连接配置
            String url = "jdbc:mysql://localhost:3306/mobile_display_assistant?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
            String dbUser = "root";
            String dbPassword = "mxz070116";

            // 3. 更新数据库
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = DriverManager.getConnection(url, dbUser, dbPassword);
                 Statement stmt = conn.createStatement()) {

                String sql = String.format(
                    "UPDATE `admins` SET `password_hash` = '%s' WHERE `username` = 'admin'",
                    hash
                );

                int rows = stmt.executeUpdate(sql);
                if (rows > 0) {
                    System.out.println("✅ 数据库密码已更新成功！");
                    System.out.println("现在可以使用 admin / admin123456 登录了。");
                } else {
                    System.out.println("⚠️ 未找到admin用户，请先运行V11__create_admin_tables.sql脚本");
                }
            }
        } catch (Exception e) {
            System.err.println("❌ 密码修复失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
