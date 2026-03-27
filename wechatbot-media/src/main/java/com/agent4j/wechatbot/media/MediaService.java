package com.agent4j.wechatbot.media;

import com.agent4j.wechatbot.protocol.Model;
import com.agent4j.wechatbot.protocol.WeChatBotApi;
import java.io.IOException;
import java.util.Base64;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

public class MediaService {
    // From protocol reference:
    // https://novac2c.cdn.weixin.qq.com/c2c
    private static final String DEFAULT_CDN_BASE_URL = "https://novac2c.cdn.weixin.qq.com/c2c";
    private static final Pattern HEX_32 = Pattern.compile("^[0-9a-fA-F]{32}$");

    private final WeChatBotApi api;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build();
    private final String cdnBaseUrl;

    public MediaService(WeChatBotApi api) {
        this(api, DEFAULT_CDN_BASE_URL);
    }

    public MediaService(WeChatBotApi api, String cdnBaseUrl) {
        this.api = api;
        this.cdnBaseUrl = cdnBaseUrl;
    }

    public String upload(String sessionToken, String conversationId, byte[] content, String fileName) {
        MediaUploadResult result = uploadForCdn(sessionToken, conversationId, content, fileName);
        return result.encryptedQueryParam();
    }

    public byte[] download(String sessionToken, String mediaId) {
        return api.downloadMedia(sessionToken, mediaId);
    }

    public byte[] decryptCdnPayload(byte[] encrypted, String key) {
        try {
            byte[] rawKey = normalizeKey(key);
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(rawKey, "AES"));
            return cipher.doFinal(encrypted);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decrypt CDN payload", ex);
        }
    }

    public byte[] downloadAndDecrypt(String encryptedQueryParam, String aesKey) {
        if (aesKey == null || aesKey.isBlank()) {
            throw new IllegalArgumentException("aesKey is required for media decryption");
        }
        try {
            String url = cdnBaseUrl + "/download?encrypted_query_param=" + URLEncoder.encode(encryptedQueryParam, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(30))
                    .GET()
                    .build();
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("CDN download failed: " + response.statusCode());
            }
            return decryptCdnPayload(response.body(), aesKey);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("CDN download interrupted", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("CDN download failed", ex);
        }
    }

    public byte[] downloadAndDecrypt(Model.MessageItem item) {
        if (item == null) {
            throw new IllegalArgumentException("message item is required");
        }
        return downloadAndDecrypt(item.mediaId(), item.aesKey());
    }

    public MediaUploadResult uploadForCdn(String sessionToken, String conversationId, byte[] content, String fileName) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("content is required");
        }
        String fileKey = UUID.randomUUID().toString().replace("-", "");
        String aesKeyHex = randomAesKeyHex();
        Model.UploadUrl uploadUrl = api.getUploadUrl(
                sessionToken,
                conversationId,
                fileName,
                content.length,
                content.length,
                md5Hex(content),
                fileKey,
                aesKeyHex,
                guessMediaType(fileName)
        );
        if (uploadUrl.uploadParam() == null || uploadUrl.uploadParam().isBlank()) {
            throw new IllegalStateException("Missing upload_param from getuploadurl");
        }

        byte[] encryptedBytes = encryptCdnPayload(content, aesKeyHex);
        String url = cdnBaseUrl
                + "/upload?encrypted_query_param=" + urlEncode(uploadUrl.uploadParam())
                + "&filekey=" + urlEncode(fileKey);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(30))
                    .header("Content-Type", "application/octet-stream")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(encryptedBytes))
                    .build();
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 400) {
                throw new IllegalStateException("CDN upload failed: " + response.statusCode());
            }
            String downloadParam = response.headers().firstValue("x-encrypted-param").orElse("");
            if (downloadParam.isBlank()) {
                // Some environments return it in body; fallback to use upload_param
                downloadParam = uploadUrl.uploadParam();
            }
            return new MediaUploadResult(downloadParam, aesKeyHex, fileKey, md5Hex(content));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("CDN upload interrupted", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("CDN upload failed", ex);
        }
    }

    private byte[] normalizeKey(String key) {
        if (key == null) {
            throw new IllegalArgumentException("key is required");
        }
        String trimmed = key.trim();

        // Direct hex (32 chars) -> 16 bytes
        if (HEX_32.matcher(trimmed).matches()) {
            return hexToBytes(trimmed);
        }

        // base64 formats
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported key format (not hex32 nor base64)", ex);
        }

        // base64(raw 16 bytes)
        if (decoded.length == 16) {
            return decoded;
        }

        // base64(hex string) where decoded bytes are ASCII hex (32 chars)
        if (decoded.length == 32) {
            String asHex = new String(decoded, StandardCharsets.UTF_8).trim();
            if (HEX_32.matcher(asHex).matches()) {
                return hexToBytes(asHex);
            }
        }

        throw new IllegalArgumentException("Unsupported key format after decode");
    }

    private byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            out[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return out;
    }

    private byte[] encryptCdnPayload(byte[] plain, String key) {
        try {
            byte[] rawKey = normalizeKey(key);
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(rawKey, "AES"));
            return cipher.doFinal(plain);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encrypt CDN payload", ex);
        }
    }

    private String randomAesKeyHex() {
        byte[] key = new byte[16];
        java.util.concurrent.ThreadLocalRandom.current().nextBytes(key);
        return HexFormat.of().formatHex(key);
    }

    private String md5Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (Exception ex) {
            throw new IllegalStateException("md5 failed", ex);
        }
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private int guessMediaType(String fileName) {
        if (fileName == null) {
            return 4;
        }
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".gif") || lower.endsWith(".webp")) {
            return 2;
        }
        if (lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".m4a") || lower.endsWith(".ogg")) {
            return 3;
        }
        if (lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm")) {
            return 5;
        }
        return 4;
    }
}
