package com.mobile.assistant.common.im.enums;

public enum SenderTypeEnum {
    USER(1, "用户"),
    MERCHANT(2, "商家");

    private final Integer code;
    private final String description;

    SenderTypeEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public Integer getCode() { return code; }
    public String getDescription() { return description; }

    public static SenderTypeEnum fromCode(Integer code) {
        for (SenderTypeEnum e : values()) {
            if (e.code.equals(code)) {
                return e;
            }
        }
        return USER;
    }
}
