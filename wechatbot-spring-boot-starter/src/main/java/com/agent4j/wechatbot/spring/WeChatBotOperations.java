package com.agent4j.wechatbot.spring;

import com.agent4j.wechatbot.core.WeChatBotClient;
import com.agent4j.wechatbot.media.MediaService;
import com.agent4j.wechatbot.media.MediaUploadResult;
import com.agent4j.wechatbot.protocol.Model;

public class WeChatBotOperations {
    private final WeChatBotClient client;
    private final MediaService mediaService;

    public WeChatBotOperations(WeChatBotClient client, MediaService mediaService) {
        this.client = client;
        this.mediaService = mediaService;
    }

    public void sendImage(String conversationId, byte[] bytes, String fileName) {
        MediaUploadResult result = mediaService.uploadForCdn(client.sessionToken(), conversationId, bytes, fileName);
        client.sendImage(conversationId, result.encryptedQueryParam(), result.aesKeyHex());
    }

    public void sendVoice(String conversationId, byte[] bytes, String fileName) {
        MediaUploadResult result = mediaService.uploadForCdn(client.sessionToken(), conversationId, bytes, fileName);
        client.sendVoice(conversationId, result.encryptedQueryParam(), result.aesKeyHex());
    }

    public void sendVideo(String conversationId, byte[] bytes, String fileName) {
        MediaUploadResult result = mediaService.uploadForCdn(client.sessionToken(), conversationId, bytes, fileName);
        client.sendVideo(conversationId, result.encryptedQueryParam(), result.aesKeyHex());
    }

    public void sendFile(String conversationId, byte[] bytes, String fileName, String mimeType) {
        MediaUploadResult result = mediaService.uploadForCdn(client.sessionToken(), conversationId, bytes, fileName);
        client.sendFile(conversationId, result.encryptedQueryParam(), fileName, mimeType, result.aesKeyHex());
    }

    public byte[] downloadAndDecrypt(Model.MessageItem mediaItem) {
        return mediaService.downloadAndDecrypt(mediaItem);
    }
}
