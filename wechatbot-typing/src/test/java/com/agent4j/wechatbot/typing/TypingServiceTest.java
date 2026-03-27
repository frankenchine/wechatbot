package com.agent4j.wechatbot.typing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.agent4j.wechatbot.protocol.Model;
import com.agent4j.wechatbot.protocol.WeChatBotApi;
import com.agent4j.wechatbot.store.SessionState;
import com.agent4j.wechatbot.store.SessionStore;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TypingServiceTest {
    @Test
    void shouldSendTypingStartAndStop() {
        MemoryStore store = new MemoryStore();
        CapturingApi api = new CapturingApi();
        TypingService typingService = new TypingService(api, store);
        typingService.sendTyping("token", "conv-1");
        typingService.sendTyping("token", "conv-1");
        typingService.stopTyping("token", "conv-1");
        assertEquals("conv-1", api.userId);
        assertEquals(1, api.startStatus);
        assertEquals(2, api.stopStatus);
        assertEquals(1, api.ticketFetchCount);
    }

    private static final class MemoryStore implements SessionStore {
        private SessionState state = new SessionState();

        @Override
        public Optional<SessionState> load() {
            return Optional.of(state);
        }

        @Override
        public void save(SessionState state) {
            this.state = state;
        }
    }

    private static final class CapturingApi implements WeChatBotApi {
        private String userId;
        private int startStatus;
        private int stopStatus;
        private int ticketFetchCount;

        @Override
        public Model.LoginResponse login() {
            return new Model.LoginResponse("", "");
        }

        @Override
        public Model.PollResult pollMessages(String sessionToken, String cursor) {
            return new Model.PollResult(java.util.List.of(), "");
        }

        @Override
        public void sendText(String sessionToken, String conversationId, String text) {
        }

        @Override
        public void sendTyping(String sessionToken, String userId, int status) {
            this.userId = userId;
            if (status == 1) {
                this.startStatus = status;
            } else if (status == 2) {
                this.stopStatus = status;
            }
        }

        @Override
        public void sendTyping(String sessionToken, String conversationId, String ticket) {
            this.userId = conversationId;
            this.startStatus = 1;
        }

        @Override
        public String getTypingTicket(String sessionToken) {
            ticketFetchCount++;
            return "ticket-1";
        }
    }
}
