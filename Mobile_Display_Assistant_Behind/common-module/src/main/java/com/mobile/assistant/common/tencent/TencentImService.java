package com.mobile.assistant.common.tencent;

public interface TencentImService {

    String genUserSig(Long userId);

    String genUserSig(String userId);

    void ensureAccountImported(String userId);

    long getSdkAppId();

    String getSdkAppIdStr();
}
