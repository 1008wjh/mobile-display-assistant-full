package com.mobile.assistant.merchant.auth.service;

import com.mobile.assistant.merchant.auth.dto.PhoneLoginRequest;
import com.mobile.assistant.merchant.auth.dto.SmsCodeRequest;
import com.mobile.assistant.merchant.auth.dto.WechatLoginRequest;
import com.mobile.assistant.merchant.auth.vo.LoginResponse;

/**
 * 认证服务接口
 */
public interface AuthService {

    /**
     * 发送短信验证码
     *
     * @param request 短信请求
     */
    void sendSmsCode(SmsCodeRequest request);

    /**
     * 手机号+验证码登录
     *
     * @param request 登录请求
     * @return 登录响应
     */
    LoginResponse loginByPhone(PhoneLoginRequest request);

    LoginResponse loginByWechat(WechatLoginRequest request);

    /**
     * 退出登录
     *
     * @param token 当前Token
     */
    void logout(String token);
}
