package com.mobile.assistant.merchant.auth.controller;

import com.mobile.assistant.common.result.Result;
import com.mobile.assistant.merchant.auth.dto.PhoneLoginRequest;
import com.mobile.assistant.merchant.auth.dto.SmsCodeRequest;
import com.mobile.assistant.merchant.auth.dto.WechatLoginRequest;
import com.mobile.assistant.merchant.auth.service.AuthService;
import com.mobile.assistant.merchant.auth.vo.LoginResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 */
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 发送短信验证码
     */
    @PostMapping("/sms/send-code")
    public Result<Void> sendSmsCode(@Valid @RequestBody SmsCodeRequest request) {
        authService.sendSmsCode(request);
        return Result.success(null, "验证码已发送");
    }

    /**
     * 手机号+验证码登录
     */
    @PostMapping("/auth/phone/login")
    public Result<LoginResponse> loginByPhone(@Valid @RequestBody PhoneLoginRequest request) {
        LoginResponse response = authService.loginByPhone(request);
        return Result.success(response, "登录成功");
    }

    /**
     * 退出登录
     */
    @PostMapping("/auth/wechat/login")
    public Result<LoginResponse> loginByWechat(@Valid @RequestBody WechatLoginRequest request) {
        LoginResponse response = authService.loginByWechat(request);
        return Result.success(response, "登录成功");
    }

    @PostMapping("/auth/logout")
    public Result<Void> logout(@RequestHeader("Authorization") String token) {
        authService.logout(token);
        return Result.success(null, "退出成功");
    }
}
