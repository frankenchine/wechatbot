package com.agent4j.wechatbot.core;

import com.agent4j.wechatbot.auth.AuthService;
import com.agent4j.wechatbot.auth.LoginResult;
import com.agent4j.wechatbot.core.login.LoginState;
import com.agent4j.wechatbot.protocol.BotException;
import com.agent4j.wechatbot.protocol.Model;
import com.agent4j.wechatbot.protocol.WeChatBotApi;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WeChatBotClient implements AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(WeChatBotClient.class);
    private static final long BASE_POLL_SLEEP_MS = Duration.ofSeconds(1).toMillis();
    private static final long MAX_BACKOFF_MS = Duration.ofSeconds(10).toMillis();
    private static final int MAX_RECENT_MESSAGE_IDS = 2000;

    private final WeChatBotApi api;
    private final PollService pollService;
    private final MessageService messageService;
    private final AuthService authService;
    private final LoginState loginState;
    private final List<MessageHandler> handlers = new CopyOnWriteArrayList<>();
    private final Set<String> recentMessageIds = Collections.synchronizedSet(new LinkedHashSet<>());
    private final ExecutorService poller = Executors.newSingleThreadExecutor();
    private volatile boolean running;
    private volatile String sessionToken;

    public WeChatBotClient(WeChatBotApi api, AuthService authService) {
        this(api, authService, null);
    }

    public WeChatBotClient(WeChatBotApi api, AuthService authService, LoginState loginState) {
        this.api = api;
        this.authService = authService;
        this.pollService = new PollService(api);
        this.messageService = new MessageService(api, authService);
        this.loginState = loginState;
    }

    public LoginResult login() {
        return login(false);
    }

    /**
     * Login or restore session. When forceRelogin is true, ignores persisted session and returns a fresh QR code URL.
     */
    public LoginResult login(boolean forceRelogin) {
        LoginResult result = authService.loginOrRestore(forceRelogin);
        if (result.sessionToken() != null && !result.sessionToken().isBlank()) {
            this.sessionToken = result.sessionToken();
            if (loginState != null) {
                loginState.update(LoginState.Status.restored, "", "restored");
            }
            return result;
        }

        // no restored token: blocking QR login (refresh QR on expired, aligned with reference SDK)
        long deadline = System.currentTimeMillis() + Duration.ofMinutes(30).toMillis();
        String lastPrintedQrUrl = "";
        while (System.currentTimeMillis() < deadline) {
            Model.QrCode qr = api.getQrCode();
            if (qr.qrCodeUrl() != null && !qr.qrCodeUrl().isBlank() && !qr.qrCodeUrl().equals(lastPrintedQrUrl)) {
                log.info("WeChat QR URL: {}", qr.qrCodeUrl());
                lastPrintedQrUrl = qr.qrCodeUrl();
            }
            if (loginState != null) {
                loginState.update(LoginState.Status.wait, qr.qrCodeUrl(), "wait");
            }
            if (qr.token() == null || qr.token().isBlank()) {
                if (loginState != null) {
                    loginState.update(LoginState.Status.error, qr.qrCodeUrl(), "missing qrcode token");
                }
                throw new BotException(-2, "Missing qrcode token");
            }
            for (;;) {
                if (System.currentTimeMillis() >= deadline) {
                    break;
                }
                Model.QrCodeStatusResult status = api.getQrCodeStatus(qr.token());
                if (loginState != null) {
                    loginState.update(mapStatus(status.status()), qr.qrCodeUrl(), status.status().name());
                }
                if (status.status() == Model.QrCodeStatus.confirmed) {
                    if (status.botToken() == null || status.botToken().isBlank()) {
                        if (loginState != null) {
                            loginState.update(LoginState.Status.error, qr.qrCodeUrl(), "missing bot_token");
                        }
                        throw new BotException(-2, "Missing bot_token on confirmed status");
                    }
                    authService.saveSessionToken(status.botToken());
                    this.sessionToken = status.botToken();
                    if (loginState != null) {
                        loginState.update(LoginState.Status.confirmed, "", "confirmed");
                    }
                    return new LoginResult(qr.qrCodeUrl(), status.botToken());
                }
                if (status.status() == Model.QrCodeStatus.expired) {
                    if (loginState != null) {
                        loginState.update(LoginState.Status.wait, qr.qrCodeUrl(), "expired, refreshing QR");
                    }
                    break;
                }
                sleepSafely(1000);
            }
        }
        if (loginState != null) {
            loginState.update(LoginState.Status.timeout, "", "timeout");
        }
        throw new BotException(-1, "Login timeout");
    }

    private LoginState.Status mapStatus(Model.QrCodeStatus status) {
        return switch (status) {
            case wait -> LoginState.Status.wait;
            case scaned -> LoginState.Status.scaned;
            case confirmed -> LoginState.Status.confirmed;
            case expired -> LoginState.Status.expired;
        };
    }

    public void onMessage(MessageHandler handler) {
        handlers.add(handler);
    }

    public void start() {
        if (running) {
            return;
        }
        if (sessionToken == null || sessionToken.isBlank()) {
            login();
        }
        running = true;
        poller.submit(this::pollLoop);
    }

    public void stop() {
        running = false;
    }

    public void reply(Model.IncomingMessage incomingMessage, String text) {
        // Stop typing indicator before sending a reply (aligns with typical WeChatBot behavior).
        try {
            api.sendTyping(sessionToken, incomingMessage.userId(), 2);
        } catch (Exception ignored) {
            // typing is best-effort
        }
        api.sendText(sessionToken, incomingMessage.conversationId(), text, incomingMessage.contextToken());
    }

    public void sendText(String conversationId, String text) {
        messageService.sendText(sessionToken, conversationId, text);
    }

    public String sessionToken() {
        if (sessionToken == null || sessionToken.isBlank()) {
            login();
        }
        return sessionToken;
    }

    public void sendImage(String conversationId, String mediaId) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.image(mediaId)));
    }

    public void sendImage(String conversationId, String mediaId, String aesKey) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.image(mediaId, aesKey)));
    }

    public void sendVoice(String conversationId, String mediaId) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.voice(mediaId)));
    }

    public void sendVoice(String conversationId, String mediaId, String aesKey) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.voice(mediaId, aesKey)));
    }

    public void sendFile(String conversationId, String mediaId, String fileName, String mimeType) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.file(mediaId, fileName, mimeType)));
    }

    public void sendFile(String conversationId, String mediaId, String fileName, String mimeType, String aesKey) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.file(mediaId, fileName, mimeType, aesKey)));
    }

    public void sendVideo(String conversationId, String mediaId) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.video(mediaId)));
    }

    public void sendVideo(String conversationId, String mediaId, String aesKey) {
        messageService.sendItems(sessionToken, conversationId, List.of(Model.MessageItem.video(mediaId, aesKey)));
    }

    private void pollLoop() {
        String cursor = authService.loadCursor();
        long backoffMs = BASE_POLL_SLEEP_MS;
        while (running) {
            try {
                Model.PollResult result = pollService.poll(sessionToken, cursor);
                for (Model.IncomingMessage message : result.messages()) {
                    if (isDuplicateMessage(message.messageId())) {
                        continue;
                    }
                    // cache inbound context_token for proactive sends
                    authService.saveContextToken(message.userId(), message.contextToken());
                    for (MessageHandler handler : handlers) {
                        handler.onMessage(message);
                    }
                }
                cursor = result.nextCursor();
                authService.saveCursor(cursor);
                backoffMs = BASE_POLL_SLEEP_MS;
                TimeUnit.MILLISECONDS.sleep(backoffMs);
            } catch (BotException ex) {
                if (ex.getCode() == -14) {
                    log.warn("Session expired, re-login.");
                    loginForce();
                    backoffMs = BASE_POLL_SLEEP_MS;
                } else {
                    log.error("Polling failed: {}", ex.getMessage());
                    backoffMs = Math.min(backoffMs * 2, MAX_BACKOFF_MS);
                    sleepSafely(backoffMs);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void loginForce() {
        login(true);
        synchronized (recentMessageIds) {
            recentMessageIds.clear();
        }
    }

    private boolean isDuplicateMessage(String messageId) {
        if (messageId == null || messageId.isBlank()) {
            return false;
        }
        synchronized (recentMessageIds) {
            if (recentMessageIds.contains(messageId)) {
                return true;
            }
            recentMessageIds.add(messageId);
            if (recentMessageIds.size() > MAX_RECENT_MESSAGE_IDS) {
                String oldest = recentMessageIds.iterator().next();
                recentMessageIds.remove(oldest);
            }
            return false;
        }
    }

    private void sleepSafely(long millis) {
        try {
            TimeUnit.MILLISECONDS.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void close() {
        stop();
        poller.shutdown();
        try {
            poller.awaitTermination(3, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
