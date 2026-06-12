package com.mobile.assistant.common.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.net.URI;
import java.util.Map;

@Slf4j
@Service
public class SmsServiceImpl implements SmsService {

    private final SmsProperties smsProperties;
    private final RestTemplate restTemplate;

    public SmsServiceImpl(SmsProperties smsProperties) {
        this.smsProperties = smsProperties;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(15000);
        factory.setReadTimeout(30000);
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public void sendVerifyCode(String phone, String code) {
        if (false && smsProperties.isDevMode()) {
            log.info("[SMS] 开发模式，跳过真实发送: phone={}, code={}", phone, code);
            return;
        }

        try {
            URI uri = org.springframework.web.util.UriComponentsBuilder
                    .fromHttpUrl(smsProperties.getUrl())
                    .queryParam("key", smsProperties.getAppKey())
                    .queryParam("mobile", phone)
                    .queryParam("tpl_id", smsProperties.getTplId())
                    .queryParam("tpl_value", "#" + smsProperties.getVarName() + "#=" + code)
                    .build()
                    .toUri();

            log.info("[SMS] 请求聚合短信平台: {}", uri);

            @SuppressWarnings("unchecked")
            Map<String, Object> resp = restTemplate.getForObject(uri, Map.class);
            log.info("[SMS] 聚合平台响应: {}", resp);

            if (resp == null) {
                throw new RuntimeException("短信接口无响应");
            }

            Object errorCode = resp.get("error_code");
            if (errorCode == null || !errorCode.toString().equals("0")) {
                String reason = resp.getOrDefault("reason", "未知错误").toString();
                log.error("[SMS] 聚合短信发送失败, error_code={}, reason={}", errorCode, reason);
                throw new RuntimeException("短信发送失败: " + reason);
            }

            log.info("[SMS] 聚合短信发送成功, phone={}", phone);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("[SMS] 调用聚合短信接口异常: {}", e.getMessage(), e);
            throw new RuntimeException("短信服务异常，请稍后重试");
        }
    }
}
