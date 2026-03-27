package com.agent4j.wechatbot.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class MessageBuilderTest {
    @Test
    void shouldSplitLongMessageByWord() {
        List<String> chunks = new MessageBuilder()
                .paragraphAwareText("hello world from wechat bot sdk message builder", 10)
                .build();
        assertTrue(chunks.size() > 1);
        assertTrue(chunks.stream().allMatch(it -> it.length() <= 10));
    }
}
