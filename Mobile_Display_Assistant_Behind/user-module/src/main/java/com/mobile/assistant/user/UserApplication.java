package com.mobile.assistant.user;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 用户端应用启动类
 */
@SpringBootApplication(scanBasePackages = {"com.mobile.assistant.user", "com.mobile.assistant.common", "com.mobile.assistant.phone"})
@ComponentScan(basePackages = {"com.mobile.assistant.user", "com.mobile.assistant.common", "com.mobile.assistant.phone"})
@MapperScan({"com.mobile.assistant.user.mapper", "com.mobile.assistant.user.cart.mapper", "com.mobile.assistant.phone.mapper", "com.mobile.assistant.common.auth.mapper", "com.mobile.assistant.common.conversation.mapper", "com.mobile.assistant.common.im.mapper", "com.mobile.assistant.common.ai.mapper"})
public class UserApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
    }
}
