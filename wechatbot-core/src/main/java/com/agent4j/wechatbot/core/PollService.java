package com.agent4j.wechatbot.core;

import com.agent4j.wechatbot.protocol.Model;
import com.agent4j.wechatbot.protocol.WeChatBotApi;

public class PollService {
    private final WeChatBotApi api;

    public PollService(WeChatBotApi api) {
        this.api = api;
    }

    public Model.PollResult poll(String sessionToken, String cursor) {
        return api.pollMessages(sessionToken, cursor);
    }
}
