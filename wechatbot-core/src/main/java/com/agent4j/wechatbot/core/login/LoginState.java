package com.agent4j.wechatbot.core.login;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

public class LoginState {
    public enum Status {
        idle,
        wait,
        scaned,
        confirmed,
        expired,
        timeout,
        error,
        restored
    }

    private final AtomicReference<Status> status = new AtomicReference<>(Status.idle);
    private final AtomicReference<String> qrCodeUrl = new AtomicReference<>("");
    private final AtomicReference<String> message = new AtomicReference<>("");
    private final AtomicReference<Instant> updatedAt = new AtomicReference<>(Instant.now());

    public Status getStatus() {
        return status.get();
    }

    public String getQrCodeUrl() {
        return qrCodeUrl.get();
    }

    public String getMessage() {
        return message.get();
    }

    public Instant getUpdatedAt() {
        return updatedAt.get();
    }

    public void update(Status status, String qrCodeUrl, String message) {
        this.status.set(status);
        if (qrCodeUrl != null) {
            this.qrCodeUrl.set(qrCodeUrl);
        }
        if (message != null) {
            this.message.set(message);
        }
        this.updatedAt.set(Instant.now());
    }
}

