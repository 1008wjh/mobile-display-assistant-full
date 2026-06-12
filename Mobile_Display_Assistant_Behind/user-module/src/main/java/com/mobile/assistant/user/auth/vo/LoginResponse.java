package com.mobile.assistant.user.auth.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    private String token;

    private Boolean isNewUser;

    private UserInfoVO userInfo;

    private String userSig;

    private String sdkAppId;
}