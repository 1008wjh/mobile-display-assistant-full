package com.mobile.assistant.common.tencent;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class TencentImServiceImpl implements TencentImService {

    private final TencentImProperties properties;
    private final RestTemplate restTemplate = new RestTemplate();
    private final Set<String> importedAccounts = ConcurrentHashMap.newKeySet();

    @Override
    public String genUserSig(Long userId) {
        return genUserSig(String.valueOf(userId));
    }

    @Override
    public String genUserSig(String userId) {
        ensureAccountImported(userId);
        log.info("[IM] 生成UserSig: sdkAppId={}, userId={}", properties.getSdkAppId(), userId);
        return TencentImUtil.genUserSig(properties.getSdkAppId(), properties.getSecretKey(), userId, properties.getExpireSeconds());
    }

    @Override
    public void ensureAccountImported(String userId) {
        if (userId == null || userId.isBlank() || importedAccounts.contains(userId)) {
            return;
        }

        try {
            String admin = properties.getAdminIdentifier();
            String adminSig = TencentImUtil.genUserSig(properties.getSdkAppId(), properties.getSecretKey(), admin, properties.getExpireSeconds());
            String url = String.format(
                    "https://console.tim.qq.com/v4/im_open_login_svc/account_import?sdkappid=%d&identifier=%s&usersig=%s&random=%s&contenttype=json",
                    properties.getSdkAppId(),
                    encode(admin),
                    encode(adminSig),
                    TencentImUtil.genRandomString(12)
            );
            Map<String, String> body = Map.of(
                    "UserID", userId,
                    "Nick", userId
            );
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(url, body, Map.class);
            String status = response == null ? null : String.valueOf(response.get("ActionStatus"));
            Object errorCode = response == null ? null : response.get("ErrorCode");
            if ("OK".equalsIgnoreCase(status) || "0".equals(String.valueOf(errorCode))) {
                importedAccounts.add(userId);
                log.info("[IM] Account imported: {}", userId);
            } else {
                log.warn("[IM] Account import failed: userId={}, response={}", userId, response);
            }
        } catch (Exception e) {
            log.warn("[IM] Account import failed: userId={}, reason={}", userId, e.getMessage());
        }
    }

    @Override
    public long getSdkAppId() {
        return properties.getSdkAppId();
    }

    @Override
    public String getSdkAppIdStr() {
        return properties.getSdkAppIdStr();
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
