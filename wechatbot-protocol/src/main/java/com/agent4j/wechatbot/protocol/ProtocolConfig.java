package com.agent4j.wechatbot.protocol;

public record ProtocolConfig(
        String loginPath,
        String loginStatusPath,
        String pollPath,
        String sendTextPath,
        String sendTypingPath,
        String mediaUploadPath,
        String mediaDownloadPath,
        String tokenRefreshPath,
        int maxRetries
) {
    public static ProtocolConfig defaults() {
        return new ProtocolConfig(
                "/ilink/bot/get_bot_qrcode?bot_type=3",
                "/ilink/bot/get_qrcode_status",
                "/ilink/bot/getupdates",
                "/ilink/bot/sendmessage",
                "/ilink/bot/sendtyping",
                "/ilink/bot/getuploadurl",
                "/ilink/bot/download",
                "/ilink/bot/getconfig",
                2
        );
    }
}
