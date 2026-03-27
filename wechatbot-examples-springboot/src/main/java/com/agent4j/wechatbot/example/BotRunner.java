package com.agent4j.wechatbot.example;

import com.agent4j.wechatbot.core.WeChatBotClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class BotRunner implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(BotRunner.class);
    private final WeChatBotClient client;

    public BotRunner(WeChatBotClient client) {
        this.client = client;
    }

    @Override
    public void run(String... args) {
        client.onMessage(msg -> {
            log.info("Message from {}: {}", msg.userId(), msg.text());
            client.reply(msg, "Echo: " + msg.text());
        });
        client.login();
        client.start();
    }
}
