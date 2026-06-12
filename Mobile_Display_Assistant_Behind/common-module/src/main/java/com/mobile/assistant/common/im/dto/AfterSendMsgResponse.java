package com.mobile.assistant.common.im.dto;

import lombok.Data;

@Data
public class AfterSendMsgResponse {
    private String ActionStatus;
    private Integer ErrCode;

    public static AfterSendMsgResponse success() {
        AfterSendMsgResponse response = new AfterSendMsgResponse();
        response.setActionStatus("OK");
        response.setErrCode(0);
        return response;
    }

    public static AfterSendMsgResponse fail() {
        AfterSendMsgResponse response = new AfterSendMsgResponse();
        response.setActionStatus("Fail");
        response.setErrCode(1);
        return response;
    }
}
