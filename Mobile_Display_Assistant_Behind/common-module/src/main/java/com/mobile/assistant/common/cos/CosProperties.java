package com.mobile.assistant.common.cos;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 腾讯云 COS 配置属性
 * 绑定 application.yml 中的 cos.* 配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "cos")
public class CosProperties {

    /** SecretId */
    private String secretId;

    /** SecretKey */
    private String secretKey;

    /** 存储桶所在地域，如 ap-beijing */
    private String region;

    /** 存储桶名称，如 displayphone-1254057461 */
    private String bucket;

    /** 自定义访问域名（可选），如 https://displayphone-1254057461.cos.ap-beijing.myqcloud.com */
    private String domain;
}
