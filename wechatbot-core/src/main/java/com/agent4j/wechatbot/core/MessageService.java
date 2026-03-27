package com.agent4j.wechatbot.core;

import com.agent4j.wechatbot.auth.AuthService;
import com.agent4j.wechatbot.protocol.Model;
import com.agent4j.wechatbot.protocol.WeChatBotApi;
import java.util.List;

public class MessageService {
    private final WeChatBotApi api;
    private final AuthService authService;

    public MessageService(WeChatBotApi api, AuthService authService) {
        this.api = api;
        this.authService = authService;
    }

    public void sendText(String sessionToken, String conversationId, String text) {
        String contextToken = authService.getContextToken(conversationId);
        List<Model.MessageItem> items = new MessageBuilder().paragraphAwareText(text, 500).buildItems();
        api.sendItems(sessionToken, conversationId, items, contextToken);
    }

    public void sendItems(String sessionToken, String conversationId, List<Model.MessageItem> items) {
        String contextToken = authService.getContextToken(conversationId);
        api.sendItems(sessionToken, conversationId, items, contextToken);
    }
}
