package com.agent4j.wechatbot.store.file;

import com.agent4j.wechatbot.store.SessionState;
import com.agent4j.wechatbot.store.SessionStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class FileSessionStore implements SessionStore {
    private final Path stateFile;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FileSessionStore() {
        this(Path.of(System.getProperty("user.home"), ".wechatbot", "java-session-state.json"));
    }

    public FileSessionStore(Path stateFile) {
        this.stateFile = stateFile;
    }

    @Override
    public Optional<SessionState> load() {
        if (!Files.exists(stateFile)) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(Files.readString(stateFile), SessionState.class));
        } catch (IOException ex) {
            return Optional.empty();
        }
    }

    @Override
    public void save(SessionState state) {
        try {
            Files.createDirectories(stateFile.getParent());
            Files.writeString(stateFile, objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(state));
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist session state", ex);
        }
    }
}
