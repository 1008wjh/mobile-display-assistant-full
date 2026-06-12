package com.mobile.assistant.common.im.enums;

public enum SensitiveWordLevelEnum {
    WARN(1, "警告"),
    REPLACE(2, "替换"),
    BLOCK(3, "拦截");

    private final Integer code;
    private final String description;

    SensitiveWordLevelEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public Integer getCode() { return code; }
    public String getDescription() { return description; }
}
