package com.mobile.assistant.common.im.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CallbackResponse {
    private String ActionStatus;
    private Integer ErrCode;
    private String ErrMsg;
    private Object MsgBody;

    public static CallbackResponse success() {
        return new CallbackResponse("OK", 0, null, null);
    }

    public static CallbackResponse successWithReplace(Object msgBody) {
        return new CallbackResponse("OK", 0, null, msgBody);
    }

    public static CallbackResponse reject(String errMsg) {
        return new CallbackResponse("Fail", 1, errMsg, null);
    }
}
