package com.mobile.assistant.merchant;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * 商家端应用启动类
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.mobile.assistant"})
@MapperScan({"com.mobile.assistant.merchant.**.mapper", "com.mobile.assistant.common.auth.mapper", "com.mobile.assistant.common.im.mapper", "com.mobile.assistant.common.ai.mapper"})
public class MerchantApplication {

    public static void main(String[] args) {
        SpringApplication.run(MerchantApplication.class, args);
    }
}
