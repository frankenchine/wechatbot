package com.agent4j.wechatbot.media;

public record MediaUploadResult(
        String encryptedQueryParam,
        String aesKeyHex,
        String fileKey,
        String md5Hex
) {
}

