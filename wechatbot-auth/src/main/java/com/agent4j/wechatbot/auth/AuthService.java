package com.agent4j.wechatbot.auth;

import com.agent4j.wechatbot.protocol.BotException;
import com.agent4j.wechatbot.store.SessionState;
import com.agent4j.wechatbot.store.SessionStore;
import java.util.Optional;

public class AuthService {
    private final SessionStore sessionStore;

    public AuthService(SessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    public LoginResult loginOrRestore() {
        return loginOrRestore(false);
    }

    public LoginResult loginOrRestore(boolean forceRelogin) {
        Optional<SessionState> existing = sessionStore.load();
        if (!forceRelogin && existing.isPresent()) {
            String t = existing.get().getSessionToken();
            if (t != null && !t.isBlank()) {
                return new LoginResult("", t);
            }
        }
        if (forceRelogin) {
            SessionState state = sessionStore.load().orElseGet(SessionState::new);
            state.setSessionToken(null);
            state.getContextTokens().clear();
            state.getTickets().clear();
            sessionStore.save(state);
        }
        // Caller (WeChatBotClient) runs QR polling + LoginState updates; do not call api.login() here.
        return new LoginResult("", "");
    }

    public void saveSessionToken(String sessionToken) {
        SessionState state = sessionStore.load().orElseGet(SessionState::new);
        state.setSessionToken(sessionToken);
        state.getContextTokens().clear();
        state.getTickets().clear();
        sessionStore.save(state);
    }

    public String getContextToken(String userId) {
        SessionState state = sessionStore.load().orElseGet(SessionState::new);
        String contextToken = state.getContextTokens().get(userId);
        if (contextToken == null || contextToken.isBlank()) {
            throw new BotException(-2, "Missing context_token for userId=" + userId);
        }
        return contextToken;
    }

    public void saveContextToken(String userId, String contextToken) {
        SessionState state = sessionStore.load().orElseGet(SessionState::new);
        if (contextToken != null && !contextToken.isBlank()) {
            state.getContextTokens().put(userId, contextToken);
            sessionStore.save(state);
        }
    }

    public void saveCursor(String cursor) {
        SessionState state = sessionStore.load().orElseGet(SessionState::new);
        state.setCursor(cursor);
        sessionStore.save(state);
    }

    public String loadCursor() {
        return sessionStore.load().map(SessionState::getCursor).orElse("");
    }
}
