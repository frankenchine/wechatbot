package com.agent4j.wechatbot.spring;

import com.agent4j.wechatbot.core.WeChatBotClient;
import com.agent4j.wechatbot.core.login.LoginState;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class WeChatBotLoginService {
    private final WeChatBotClient client;
    private final LoginState loginState;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile Future<?> running;

    public WeChatBotLoginService(WeChatBotClient client, LoginState loginState) {
        this.client = client;
        this.loginState = loginState;
    }

    public synchronized void startLogin() {
        if (running != null && !running.isDone()) {
            return;
        }
        running = executor.submit(() -> {
            try {
                client.login(true);
                client.start();
            } catch (Exception ex) {
                loginState.update(LoginState.Status.error, loginState.getQrCodeUrl(), ex.getMessage());
            }
        });
    }

    public LoginState getState() {
        return loginState;
    }
}

