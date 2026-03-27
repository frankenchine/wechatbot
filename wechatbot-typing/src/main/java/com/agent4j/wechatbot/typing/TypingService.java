package com.agent4j.wechatbot.typing;

import com.agent4j.wechatbot.protocol.WeChatBotApi;
import com.agent4j.wechatbot.store.SessionState;
import com.agent4j.wechatbot.store.SessionStore;

public class TypingService {
    private final WeChatBotApi api;
    private final SessionStore store;

    public TypingService(WeChatBotApi api, SessionStore store) {
        this.api = api;
        this.store = store;
    }

    public void sendTyping(String sessionToken, String conversationId) {
        String ticket = getOrCreateTicket(sessionToken, conversationId);
        api.sendTyping(sessionToken, conversationId, ticket);
    }

    public void stopTyping(String sessionToken, String conversationId) {
        api.sendTyping(sessionToken, conversationId, 2);
    }

    private String getOrCreateTicket(String sessionToken, String conversationId) {
        SessionState state = store.load().orElseGet(SessionState::new);
        String ticket = state.getTickets().get(conversationId);
        if (ticket == null || ticket.isBlank()) {
            ticket = api.getTypingTicket(sessionToken);
            state.getTickets().put(conversationId, ticket);
            store.save(state);
        }
        return ticket;
    }
}
