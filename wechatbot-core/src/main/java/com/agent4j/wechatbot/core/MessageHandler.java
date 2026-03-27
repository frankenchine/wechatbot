package com.agent4j.wechatbot.core;

import com.agent4j.wechatbot.protocol.Model;

@FunctionalInterface
public interface MessageHandler {
    void onMessage(Model.IncomingMessage message);
}
