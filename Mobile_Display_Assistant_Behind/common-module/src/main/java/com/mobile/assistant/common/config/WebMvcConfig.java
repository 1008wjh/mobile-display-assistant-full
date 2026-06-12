package com.mobile.assistant.common.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC配置（仅在业务模块启用，admin模块有自己的拦截器配置）
 */
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.module-type", havingValue = "business", matchIfMissing = true)
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Value("${app.cors.allowed-origins:http://localhost:*,http://127.0.0.1:*}")
    private String[] allowedOrigins;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/v1/**")
                .excludePathPatterns(
                        "/v1/sms/send-code",
                        "/v1/auth/phone/login",
                        "/v1/auth/wechat/login",
                        "/v1/auth/password/login",
                        "/v1/dict/**",
                        "/v1/phones/**",
                        "/v1/merchants/**",
                        "/v1/home/**",
                        "/v1/spu/**",
                        "/v1/im/webhook",
                        "/v1/im/health",
                        "/v1/ai/**"
                )
                .order(1);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns(allowedOrigins)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
