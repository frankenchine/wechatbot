package com.agent4j.wechatbot.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.agent4j.wechatbot.auth.AuthService;
import com.agent4j.wechatbot.protocol.Model;
import com.agent4j.wechatbot.protocol.WeChatBotApi;
import com.agent4j.wechatbot.store.SessionState;
import com.agent4j.wechatbot.store.SessionStore;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class WeChatBotClientTest {
    @Test
    void shouldReceivePolledMessage() throws Exception {
        InMemoryStore store = new InMemoryStore();
        FakeApi api = new FakeApi();
        WeChatBotClient client = new WeChatBotClient(api, new AuthService(store));
        AtomicInteger counter = new AtomicInteger();
        client.onMessage(msg -> counter.incrementAndGet());
        client.login();
        client.start();
        Thread.sleep(1200L);
        client.close();
        assertEquals(1, counter.get());
    }

    private static final class InMemoryStore implements SessionStore {
        private SessionState state;

        @Override
        public Optional<SessionState> load() {
            return Optional.ofNullable(state);
        }

        @Override
        public void save(SessionState state) {
            this.state = state;
        }
    }

    private static final class FakeApi implements WeChatBotApi {
        @Override
        public Model.QrCode getQrCode() {
            return new Model.QrCode("t", "qr");
        }

        @Override
        public Model.QrCodeStatusResult getQrCodeStatus(String token) {
            return new Model.QrCodeStatusResult(Model.QrCodeStatus.confirmed, "token");
        }

        @Override
        public Model.LoginResponse login() {
            return new Model.LoginResponse("qr", "token");
        }

        @Override
        public Model.PollResult pollMessages(String sessionToken, String cursor) {
            return new Model.PollResult(List.of(
                    new Model.IncomingMessage("m1", "u1", "u1", "hello", "text", "ctx-1", List.of(Model.MessageItem.text("hello")))), "next");
        }

        @Override
        public void sendText(String sessionToken, String conversationId, String text) {
        }

        @Override
        public void sendTyping(String sessionToken, String userId, int status) {
        }
    }
}
