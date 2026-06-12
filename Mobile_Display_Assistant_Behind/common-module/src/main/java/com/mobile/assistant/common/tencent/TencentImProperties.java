package com.mobile.assistant.common.tencent;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "tencent-im")
public class TencentImProperties {

    private long sdkAppId;

    private String secretKey;

    private int expireSeconds = 604800;

    private String callbackUrl;

    private String callbackToken;

    private String adminIdentifier = "administrator";

    public String getSdkAppIdStr() {
        return String.valueOf(sdkAppId);
    }
}
