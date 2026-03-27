package com.agent4j.wechatbot.store;

import java.util.Optional;

public interface SessionStore {
    Optional<SessionState> load();

    void save(SessionState state);
}
