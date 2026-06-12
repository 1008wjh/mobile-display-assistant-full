package com.mobile.assistant.common.sms;

public interface SmsService {

    void sendVerifyCode(String phone, String code);
}