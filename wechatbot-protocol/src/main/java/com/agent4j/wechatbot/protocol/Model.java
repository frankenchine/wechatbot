package com.agent4j.wechatbot.protocol;

import java.util.List;

public final class Model {
    private Model() {
    }

    public record LoginResponse(String qrCodeUrl, String sessionToken) {
    }

    public enum QrCodeStatus {
        wait,
        scaned,
        confirmed,
        expired
    }

    public record QrCode(String token, String qrCodeUrl) {
    }

    public record QrCodeStatusResult(QrCodeStatus status, String botToken) {
    }

    public record IncomingMessage(
            String messageId,
            String conversationId,
            String userId,
            String text,
            String type,
            String contextToken,
            List<MessageItem> items
    ) {
    }

    public record MessageItem(
            int type,
            String text,
            String mediaId,
            String fileName,
            String mimeType,
            String aesKey
    ) {
        public static MessageItem text(String text) {
            return new MessageItem(1, text, "", "", "text/plain", "");
        }

        public static MessageItem image(String mediaId) {
            return image(mediaId, "");
        }

        public static MessageItem image(String mediaId, String aesKey) {
            return new MessageItem(2, "", mediaId, "", "image/*", aesKey);
        }

        public static MessageItem voice(String mediaId) {
            return voice(mediaId, "");
        }

        public static MessageItem voice(String mediaId, String aesKey) {
            return new MessageItem(3, "", mediaId, "", "audio/*", aesKey);
        }

        public static MessageItem file(String mediaId, String fileName, String mimeType) {
            return file(mediaId, fileName, mimeType, "");
        }

        public static MessageItem file(String mediaId, String fileName, String mimeType, String aesKey) {
            return new MessageItem(4, "", mediaId, fileName, mimeType, aesKey);
        }

        public static MessageItem video(String mediaId) {
            return video(mediaId, "");
        }

        public static MessageItem video(String mediaId, String aesKey) {
            return new MessageItem(5, "", mediaId, "", "video/*", aesKey);
        }
    }

    public record PollResult(List<IncomingMessage> messages, String nextCursor) {
    }

    public record UploadUrl(String uploadParam) {
    }
}
