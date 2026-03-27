package com.agent4j.wechatbot.store;

import java.util.HashMap;
import java.util.Map;

public class SessionState {
    private String sessionToken;
    private String cursor;
    private final Map<String, String> contextTokens = new HashMap<>();
    private final Map<String, String> tickets = new HashMap<>();

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public String getCursor() {
        return cursor;
    }

    public void setCursor(String cursor) {
        this.cursor = cursor;
    }

    public Map<String, String> getContextTokens() {
        return contextTokens;
    }

    public Map<String, String> getTickets() {
        return tickets;
    }

    // context_token 生命周期由上层在 session 失效（-14）时清理；这里不做自动刷新。
}
