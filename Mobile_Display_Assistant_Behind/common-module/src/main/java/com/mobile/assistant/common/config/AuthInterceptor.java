package com.mobile.assistant.common.config;

import com.mobile.assistant.common.exception.BusinessException;
import com.mobile.assistant.common.result.ResultCode;
import com.mobile.assistant.common.util.JwtUtil;
import com.mobile.assistant.common.util.UserContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证拦截器
 * 验证JWT Token并将用户ID设置到UserContext中
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // OPTIONS请求放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 从请求头中获取Token
        String token = request.getHeader("Authorization");
        if (!StringUtils.hasText(token) || !token.startsWith("Bearer ")) {
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }

        token = token.substring(7);

        // 验证Token
        if (!jwtUtil.validateToken(token)) {
            throw new BusinessException(ResultCode.TOKEN_EXPIRED);
        }

        try {
            // 解析Token获取用户ID
            Claims claims = jwtUtil.parse(token);
            Long userId = Long.parseLong(claims.getSubject());

            // 将用户ID设置到上下文中
            UserContext.setUserId(userId);
            return true;
        } catch (Exception e) {
            log.error("Token解析失败", e);
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 请求结束后清理上下文
        UserContext.clear();
    }
}
