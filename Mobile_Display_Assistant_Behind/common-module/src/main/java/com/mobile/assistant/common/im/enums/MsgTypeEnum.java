package com.mobile.assistant.common.im.enums;

public enum MsgTypeEnum {
    TEXT(1, "TIMTextElem", "文本消息"),
    IMAGE(2, "TIMImageElem", "图片消息"),
    AUDIO(3, "TIMAudioElem", "语音消息"),
    VIDEO(4, "TIMVideoElem", "视频消息"),
    FILE(5, "TIMFileElem", "文件消息"),
    CUSTOM(6, "TIMCustomElem", "自定义消息");

    private final Integer code;
    private final String type;
    private final String description;

    MsgTypeEnum(Integer code, String type, String description) {
        this.code = code;
        this.type = type;
        this.description = description;
    }

    public Integer getCode() { return code; }
    public String getType() { return type; }
    public String getDescription() { return description; }

    public static MsgTypeEnum fromType(String type) {
        for (MsgTypeEnum e : values()) {
            if (e.type.equals(type)) {
                return e;
            }
        }
        return TEXT;
    }

    public static MsgTypeEnum fromCode(Integer code) {
        for (MsgTypeEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return TEXT;
    }
}
