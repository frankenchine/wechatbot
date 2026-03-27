package com.agent4j.wechatbot.protocol;

public class BotException extends RuntimeException {
    private final int code;

    public BotException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
