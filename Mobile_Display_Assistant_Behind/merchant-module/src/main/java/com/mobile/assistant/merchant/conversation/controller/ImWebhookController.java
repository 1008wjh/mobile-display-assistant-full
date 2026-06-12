package com.mobile.assistant.merchant.conversation.controller;

import com.google.gson.Gson;
import com.mobile.assistant.common.im.dto.BeforeSendMsgResponse;
import com.mobile.assistant.common.im.dto.CallbackRequest;
import com.mobile.assistant.common.im.enums.CallbackCommandEnum;
import com.mobile.assistant.common.im.service.ImCallbackService;
import com.mobile.assistant.common.im.service.impl.ImWebhookCallbackServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/v1/im")
@RequiredArgsConstructor
public class ImWebhookController {

    private final ImWebhookCallbackServiceImpl imCallbackService;
    private final Gson gson = new Gson();

    /**
     * 腾讯云IM统一回调入口
     * 根据CallbackCommand分发到不同的处理方法
     */
    @PostMapping("/webhook")
    public String handleCallback(@RequestBody String body,
                                 @RequestParam(value = "SdkAppid", required = false) String sdkAppid,
                                 @RequestParam(value = "CallbackCommand", required = false) String callbackCommand,
                                 @RequestParam(value = "contenttype", required = false) String contenttype,
                                 @RequestHeader(value = "X-TC-Callback", required = false) String callbackSig) {
        
        log.info("[IM Webhook] 收到回调请求, sdkAppid={}, callbackCommand={}", sdkAppid, callbackCommand);
        log.debug("[IM Webhook] 请求体: {}", body);

        try {
            CallbackRequest request = gson.fromJson(body, CallbackRequest.class);
            
            if (callbackCommand == null && request != null) {
                callbackCommand = request.getCallbackCommand();
            }

            if (callbackCommand == null) {
                log.warn("[IM Webhook] CallbackCommand为空，无法处理");
                return "{\"ActionStatus\":\"OK\",\"ErrCode\":0}";
            }

            CallbackCommandEnum command = CallbackCommandEnum.fromCommand(callbackCommand);
            
            if (command == null) {
                log.info("[IM Webhook] 忽略未知回调类型: {}", callbackCommand);
                return "{\"ActionStatus\":\"OK\",\"ErrCode\":0}";
            }

            switch (command) {
                case C2C_CALLBACK_BEFORE_SEND_MSG:
                    return handleBeforeSendMsg(request);
                case C2C_CALLBACK_AFTER_SEND_MSG:
                    return handleAfterSendMsg(request);
                default:
                    log.info("[IM Webhook] 暂不支持的回调类型: {}", callbackCommand);
                    return "{\"ActionStatus\":\"OK\",\"ErrCode\":0}";
            }

        } catch (Exception e) {
            log.error("[IM Webhook] 处理回调异常", e);
            return "{\"ActionStatus\":\"Fail\",\"ErrCode\":1,\"ErrMsg\":\"处理异常\"}";
        }
    }

    /**
     * 处理发送前回调
     * 违禁词检测和替换
     */
    private String handleBeforeSendMsg(CallbackRequest request) {
        try {
            BeforeSendMsgResponse response = imCallbackService.processBeforeSendMsg(request);
            
            if (response.getMsgBody() != null && !response.getMsgBody().isEmpty()) {
                Map<String, Object> result = new HashMap<>();
                result.put("ActionStatus", response.getActionStatus());
                result.put("ErrCode", response.getErrCode());
                result.put("MsgBody", response.getMsgBody());
                return gson.toJson(result);
            } else {
                return "{\"ActionStatus\":\"OK\",\"ErrCode\":0}";
            }
        } catch (Exception e) {
            log.error("[事前回调] 处理异常", e);
            return "{\"ActionStatus\":\"OK\",\"ErrCode\":0}";
        }
    }

    /**
     * 处理发送后回调
     * 消息持久化到数据库
     */
    private String handleAfterSendMsg(CallbackRequest request) {
        try {
            boolean success = imCallbackService.processAfterSendMsg(request);
            
            if (success) {
                return "{\"ActionStatus\":\"OK\",\"ErrCode\":0}";
            } else {
                return "{\"ActionStatus\":\"Fail\",\"ErrCode\":1}";
            }
        } catch (Exception e) {
            log.error("[事后回调] 处理异常", e);
            return "{\"ActionStatus\":\"Fail\",\"ErrCode\":1}";
        }
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("service", "IM Webhook");
        result.put("timestamp", System.currentTimeMillis());
        return result;
    }
}
