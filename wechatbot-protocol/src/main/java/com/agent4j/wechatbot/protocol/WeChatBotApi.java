package com.agent4j.wechatbot.protocol;

public interface WeChatBotApi {
    Model.LoginResponse login();

    default Model.QrCode getQrCode() {
        return new Model.QrCode("", "");
    }

    default Model.QrCodeStatusResult getQrCodeStatus(String token) {
        return new Model.QrCodeStatusResult(Model.QrCodeStatus.wait, "");
    }

    Model.PollResult pollMessages(String sessionToken, String cursor);

    void sendText(String sessionToken, String conversationId, String text);

    default void sendText(String sessionToken, String conversationId, String text, String contextToken) {
        sendText(sessionToken, conversationId, text);
    }

    default void sendItems(String sessionToken, String conversationId, java.util.List<Model.MessageItem> items, String contextToken) {
        for (Model.MessageItem item : items) {
            if (item.type() == 1) {
                sendText(sessionToken, conversationId, item.text(), contextToken);
            }
        }
    }

    default String refreshContextToken(String sessionToken, String scope) {
        return sessionToken;
    }

    default String uploadMedia(String sessionToken, String conversationId, byte[] content, String fileName) {
        return "";
    }

    default Model.UploadUrl getUploadUrl(String sessionToken, String conversationId, String fileName, int fileSize, String fileKey, String aesKey) {
        return new Model.UploadUrl("");
    }

    default Model.UploadUrl getUploadUrl(
            String sessionToken,
            String conversationId,
            String fileName,
            long rawSize,
            long fileSize,
            String rawFileMd5,
            String fileKey,
            String aesKey,
            int mediaType
    ) {
        return getUploadUrl(sessionToken, conversationId, fileName, (int) fileSize, fileKey, aesKey);
    }

    default byte[] downloadMedia(String sessionToken, String mediaId) {
        return new byte[0];
    }

    default void sendTyping(String sessionToken, String conversationId, String ticket) {
        // low-level typing-ticket API (optional)
    }

    default String getTypingTicket(String sessionToken) {
        return "";
    }

    void sendTyping(String sessionToken, String userId, int status);
}
