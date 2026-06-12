package com.mobile.assistant.common.im.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class CallbackRequest {
    private String CallbackCommand;
    private String From_Account;
    private String To_Account;
    private List<Map<String, Object>> MsgBody;
    private Long MsgTime;
    private String MsgKey;
    private Integer random;
    private Integer seq;
}
