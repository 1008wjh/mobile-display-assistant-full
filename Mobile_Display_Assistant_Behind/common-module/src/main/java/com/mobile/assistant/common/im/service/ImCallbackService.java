package com.mobile.assistant.common.im.service;

import com.mobile.assistant.common.im.dto.BeforeSendMsgResponse;
import com.mobile.assistant.common.im.dto.CallbackRequest;

public interface ImCallbackService {

    /**
     * 处理发送前回调（违禁词检测和替换）
     * @param request 回调请求
     * @return 响应（允许发送或拒绝）
     */
    BeforeSendMsgResponse processBeforeSendMsg(CallbackRequest request);

    /**
     * 处理发送后回调（消息持久化）
     * @param request 回调请求
     * @return 是否处理成功
     */
    boolean processAfterSendMsg(CallbackRequest request);
}
