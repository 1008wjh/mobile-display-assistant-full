package com.mobile.assistant.common.im.dto;

import lombok.Data;
import java.util.List;

@Data
public class BeforeSendMsgResponse {
    private String ActionStatus;
    private Integer ErrCode;
    private List<MsgContent> MsgBody;

    public static BeforeSendMsgResponse success() {
        BeforeSendMsgResponse response = new BeforeSendMsgResponse();
        response.setActionStatus("OK");
        response.setErrCode(0);
        return response;
    }

    public static BeforeSendMsgResponse reject() {
        BeforeSendMsgResponse response = new BeforeSendMsgResponse();
        response.setActionStatus("Fail");
        response.setErrCode(1);
        return response;
    }

    @Data
    public static class MsgContent {
        private String MsgType;
        private MsgText MsgContent;

        @Data
        public static class MsgText {
            private String Text;
        }
    }
}
