package com.agent4j.wechatbot.core;

import com.agent4j.wechatbot.protocol.Model;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MessageBuilder {
    private final List<String> chunks = new ArrayList<>();
    private final List<Model.MessageItem> items = new ArrayList<>();

    public MessageBuilder text(String text) {
        chunks.add(text);
        items.add(Model.MessageItem.text(text));
        return this;
    }

    public MessageBuilder image(String mediaId) {
        items.add(Model.MessageItem.image(mediaId));
        return this;
    }

    public MessageBuilder voice(String mediaId) {
        items.add(Model.MessageItem.voice(mediaId));
        return this;
    }

    public MessageBuilder video(String mediaId) {
        items.add(Model.MessageItem.video(mediaId));
        return this;
    }

    public MessageBuilder file(String mediaId, String fileName, String mimeType) {
        items.add(Model.MessageItem.file(mediaId, fileName, mimeType));
        return this;
    }

    public MessageBuilder paragraphAwareText(String text, int maxLen) {
        if (text == null || text.isBlank()) {
            return this;
        }
        String[] paragraphs = text.split("\\n\\n");
        for (String p : paragraphs) {
            if (p.length() <= maxLen) {
                chunks.add(p);
                items.add(Model.MessageItem.text(p));
            } else {
                splitByLineOrWord(p, maxLen);
            }
        }
        return this;
    }

    private void splitByLineOrWord(String text, int maxLen) {
        for (String line : text.split("\\n")) {
            if (line.length() <= maxLen) {
                chunks.add(line);
                items.add(Model.MessageItem.text(line));
                continue;
            }
            StringBuilder current = new StringBuilder();
            for (String word : line.split(" ")) {
                if (current.length() + word.length() + 1 > maxLen && current.length() > 0) {
                    chunks.add(current.toString());
                    items.add(Model.MessageItem.text(current.toString()));
                    current.setLength(0);
                }
                if (current.length() > 0) {
                    current.append(' ');
                }
                current.append(word);
            }
            if (current.length() > 0) {
                chunks.add(current.toString());
                items.add(Model.MessageItem.text(current.toString()));
            }
        }
    }

    public List<String> build() {
        return Collections.unmodifiableList(chunks);
    }

    public List<Model.MessageItem> buildItems() {
        return Collections.unmodifiableList(items);
    }
}
