package com.mobile.assistant.common.im.enums;

public enum CallbackCommandEnum {
    C2C_CALLBACK_BEFORE_SEND_MSG("C2C.CallbackBeforeSendMsg", "C2C发送前回调"),
    C2C_CALLBACK_AFTER_SEND_MSG("C2C.CallbackAfterSendMsg", "C2C发送后回调"),
    GROUP_CALLBACK_BEFORE_SEND_MSG("Group.CallbackBeforeSendMsg", "群聊发送前回调"),
    GROUP_CALLBACK_AFTER_SEND_MSG("Group.CallbackAfterSendMsg", "群聊发送后回调");

    private final String command;
    private final String description;

    CallbackCommandEnum(String command, String description) {
        this.command = command;
        this.description = description;
    }

    public String getCommand() { return command; }
    public String getDescription() { return description; }

    public static CallbackCommandEnum fromCommand(String command) {
        for (CallbackCommandEnum e : values()) {
            if (e.command.equals(command)) {
                return e;
            }
        }
        return null;
    }
}
