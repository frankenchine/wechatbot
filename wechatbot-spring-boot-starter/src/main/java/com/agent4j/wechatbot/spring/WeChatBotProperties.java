package com.agent4j.wechatbot.spring;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wechatbot")
public class WeChatBotProperties {
    private String baseUrl = "https://ilinkai.weixin.qq.com";
    private String cdnBaseUrl = "https://novac2c.cdn.weixin.qq.com/c2c";
    private boolean autoStart;
    private final Protocol protocol = new Protocol();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public boolean isAutoStart() {
        return autoStart;
    }

    public String getCdnBaseUrl() {
        return cdnBaseUrl;
    }

    public void setCdnBaseUrl(String cdnBaseUrl) {
        this.cdnBaseUrl = cdnBaseUrl;
    }

    public void setAutoStart(boolean autoStart) {
        this.autoStart = autoStart;
    }

    public Protocol getProtocol() {
        return protocol;
    }

    public static class Protocol {
        private String loginPath = "/ilink/bot/get_bot_qrcode?bot_type=3";
        private String loginStatusPath = "/ilink/bot/get_qrcode_status";
        private String pollPath = "/ilink/bot/getupdates";
        private String sendTextPath = "/ilink/bot/sendmessage";
        private String sendTypingPath = "/ilink/bot/sendtyping";
        private String mediaUploadPath = "/ilink/bot/getuploadurl";
        private String mediaDownloadPath = "/ilink/bot/download";
        private String tokenRefreshPath = "/ilink/bot/getconfig";
        private int maxRetries = 2;

        public String getLoginPath() {
            return loginPath;
        }

        public void setLoginPath(String loginPath) {
            this.loginPath = loginPath;
        }

        public String getPollPath() {
            return pollPath;
        }

        public void setPollPath(String pollPath) {
            this.pollPath = pollPath;
        }

        public String getLoginStatusPath() {
            return loginStatusPath;
        }

        public void setLoginStatusPath(String loginStatusPath) {
            this.loginStatusPath = loginStatusPath;
        }

        public String getSendTextPath() {
            return sendTextPath;
        }

        public void setSendTextPath(String sendTextPath) {
            this.sendTextPath = sendTextPath;
        }

        public String getSendTypingPath() {
            return sendTypingPath;
        }

        public void setSendTypingPath(String sendTypingPath) {
            this.sendTypingPath = sendTypingPath;
        }

        public String getMediaUploadPath() {
            return mediaUploadPath;
        }

        public void setMediaUploadPath(String mediaUploadPath) {
            this.mediaUploadPath = mediaUploadPath;
        }

        public String getMediaDownloadPath() {
            return mediaDownloadPath;
        }

        public void setMediaDownloadPath(String mediaDownloadPath) {
            this.mediaDownloadPath = mediaDownloadPath;
        }

        public String getTokenRefreshPath() {
            return tokenRefreshPath;
        }

        public void setTokenRefreshPath(String tokenRefreshPath) {
            this.tokenRefreshPath = tokenRefreshPath;
        }

        public int getMaxRetries() {
            return maxRetries;
        }

        public void setMaxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
        }
    }
}
