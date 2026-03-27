package com.agent4j.wechatbot.protocol;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class HttpWeChatBotApi implements WeChatBotApi {
    private final URI baseUri;
    private final HttpClient client;
    private final ObjectMapper objectMapper;
    private final ProtocolConfig config;

    public HttpWeChatBotApi(String baseUrl) {
        this(baseUrl, ProtocolConfig.defaults());
    }

    public HttpWeChatBotApi(String baseUrl, ProtocolConfig config) {
        this.baseUri = URI.create(baseUrl);
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.objectMapper = new ObjectMapper();
        this.config = config;
    }

    @Override
    public Model.LoginResponse login() {
        long deadline = System.currentTimeMillis() + Duration.ofMinutes(30).toMillis();
        while (System.currentTimeMillis() < deadline) {
            Model.QrCode qr = getQrCode();
            if (qr.token().isBlank()) {
                throw new BotException(-2, "Missing qrcode token");
            }
            for (;;) {
                if (System.currentTimeMillis() >= deadline) {
                    break;
                }
                Model.QrCodeStatusResult status = getQrCodeStatus(qr.token());
                if (status.status() == Model.QrCodeStatus.confirmed) {
                    if (status.botToken() == null || status.botToken().isBlank()) {
                        throw new BotException(-2, "Missing bot_token on confirmed status");
                    }
                    return new Model.LoginResponse(qr.qrCodeUrl(), status.botToken());
                }
                if (status.status() == Model.QrCodeStatus.expired) {
                    break;
                }
                sleepSilently(1000);
            }
        }
        throw new BotException(-1, "Login timeout");
    }

    @Override
    public Model.QrCode getQrCode() {
        JsonNode qrNode = get(config.loginPath(), null);
        return new Model.QrCode(
                qrNode.path("qrcode").asText(""),
                qrNode.path("qrcode_img_content").asText("")
        );
    }

    @Override
    public Model.QrCodeStatusResult getQrCodeStatus(String token) {
        String statusPath = config.loginStatusPath() + "?qrcode=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        JsonNode statusNode = get(statusPath, null);
        String status = statusNode.path("status").asText("wait").toLowerCase();
        Model.QrCodeStatus st;
        try {
            st = Model.QrCodeStatus.valueOf(status);
        } catch (IllegalArgumentException ex) {
            st = Model.QrCodeStatus.wait;
        }
        return new Model.QrCodeStatusResult(st, statusNode.path("bot_token").asText(""));
    }

    @Override
    public Model.PollResult pollMessages(String sessionToken, String cursor) {
        ObjectNode request = objectMapper.createObjectNode();
        request.put("get_updates_buf", cursor == null ? "" : cursor);
        request.set("base_info", baseInfoNode());
        JsonNode node = post(config.pollPath(), request.toString(), sessionToken);
        int ret = node.path("ret").asInt(0);
        if (ret != 0) {
            throw new BotException(ret, node.path("errmsg").asText("getupdates failed"));
        }
        List<Model.IncomingMessage> messages = new ArrayList<>();
        JsonNode msgList = node.has("msgs") ? node.path("msgs") : node.path("messages");
        for (JsonNode item : msgList) {
            List<Model.MessageItem> parsedItems = parseItems(item.path("item_list"));
            String text = extractText(parsedItems, item);
            String userId = item.path("from_user_id").asText(item.path("userId").asText(""));
            String contextToken = item.path("context_token").asText("");
            messages.add(new Model.IncomingMessage(
                    item.path("id").asText(item.path("messageId").asText("")),
                    userId,
                    userId,
                    text,
                    item.path("msg_type").asText(item.path("type").asText("text")),
                    contextToken,
                    parsedItems
            ));
        }
        return new Model.PollResult(messages, node.path("get_updates_buf").asText(node.path("nextCursor").asText(cursor)));
    }

    @Override
    public void sendText(String sessionToken, String conversationId, String text) {
        sendText(sessionToken, conversationId, text, "");
    }

    @Override
    public void sendText(String sessionToken, String conversationId, String text, String contextToken) {
        sendItems(sessionToken, conversationId, List.of(Model.MessageItem.text(text)), contextToken);
    }

    @Override
    public void sendItems(String sessionToken, String conversationId, List<Model.MessageItem> items, String contextToken) {
        ObjectNode root = objectMapper.createObjectNode();
        ObjectNode msg = root.putObject("msg");
        msg.put("from_user_id", "");
        msg.put("to_user_id", conversationId);
        msg.put("client_id", UUID.randomUUID().toString());
        msg.put("message_type", 2);
        msg.put("message_state", 2);
        msg.put("context_token", contextToken == null ? "" : contextToken);
        ArrayNode itemList = msg.putArray("item_list");
        for (Model.MessageItem item : items) {
            ObjectNode node = itemList.addObject();
            node.put("type", item.type());
            switch (item.type()) {
                case 1 -> node.putObject("text_item").put("text", item.text());
                case 2 -> {
                    ObjectNode image = node.putObject("image_item");
                    image.put("media_id", item.mediaId());
                    if (item.aesKey() != null && !item.aesKey().isBlank()) {
                        image.put("aes_key", item.aesKey());
                    }
                }
                case 3 -> {
                    ObjectNode voice = node.putObject("voice_item");
                    voice.put("media_id", item.mediaId());
                    if (item.aesKey() != null && !item.aesKey().isBlank()) {
                        voice.put("aes_key", item.aesKey());
                    }
                }
                case 4 -> {
                    ObjectNode file = node.putObject("file_item");
                    file.put("media_id", item.mediaId());
                    file.put("file_name", item.fileName());
                    file.put("mime_type", item.mimeType());
                    if (item.aesKey() != null && !item.aesKey().isBlank()) {
                        file.put("aes_key", item.aesKey());
                    }
                }
                case 5 -> {
                    ObjectNode video = node.putObject("video_item");
                    video.put("media_id", item.mediaId());
                    if (item.aesKey() != null && !item.aesKey().isBlank()) {
                        video.put("aes_key", item.aesKey());
                    }
                }
                default -> throw new BotException(-2, "Unsupported message item type: " + item.type());
            }
        }
        root.set("base_info", baseInfoNode());
        post(config.sendTextPath(), root.toString(), sessionToken);
    }

    @Override
    public String refreshContextToken(String sessionToken, String scope) {
        ObjectNode body = objectMapper.createObjectNode();
        body.set("base_info", baseInfoNode());
        JsonNode node = post(config.tokenRefreshPath(), body.toString(), sessionToken);
        return node.path("typing_ticket").asText(sessionToken);
    }

    @Override
    public String uploadMedia(String sessionToken, String conversationId, byte[] content, String fileName) {
        // Legacy: return upload_param only. Full CDN upload is handled in MediaService.
        return getUploadUrl(sessionToken, conversationId, fileName, content.length, "", "").uploadParam();
    }

    @Override
    public Model.UploadUrl getUploadUrl(String sessionToken, String conversationId, String fileName, int fileSize, String fileKey, String aesKey) {
        return getUploadUrl(sessionToken, conversationId, fileName, fileSize, fileSize, "", fileKey, aesKey, 0);
    }

    @Override
    public Model.UploadUrl getUploadUrl(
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
        ObjectNode body = objectMapper.createObjectNode();
        body.put("to_user_id", conversationId);
        body.put("file_name", fileName);
        body.put("rawsize", rawSize);
        body.put("filesize", fileSize);
        if (rawFileMd5 != null && !rawFileMd5.isBlank()) {
            body.put("rawfilemd5", rawFileMd5);
        }
        if (mediaType > 0) {
            body.put("media_type", mediaType);
        }
        if (fileKey != null && !fileKey.isBlank()) {
            body.put("filekey", fileKey);
        }
        if (aesKey != null && !aesKey.isBlank()) {
            body.put("aeskey", aesKey);
        }
        body.set("base_info", baseInfoNode());
        JsonNode node = post(config.mediaUploadPath(), body.toString(), sessionToken);
        return new Model.UploadUrl(node.path("upload_param").asText(""));
    }

    @Override
    public byte[] downloadMedia(String sessionToken, String mediaId) {
        JsonNode node = get(config.mediaDownloadPath() + "?encrypted_query_param=" + urlEncode(mediaId), sessionToken);
        String content = node.path("content").asText("");
        return content.isBlank() ? mediaId.getBytes(StandardCharsets.UTF_8) : java.util.Base64.getDecoder().decode(content);
    }

    @Override
    public void sendTyping(String sessionToken, String conversationId, String ticket) {
        sendTyping(sessionToken, conversationId, 1, ticket);
    }

    @Override
    public void sendTyping(String sessionToken, String userId, int status) {
        String typingTicket = getTypingTicket(sessionToken);
        if (typingTicket.isBlank()) {
            throw new BotException(-2, "Missing typing_ticket from getconfig");
        }
        sendTyping(sessionToken, userId, status, typingTicket);
    }

    @Override
    public String getTypingTicket(String sessionToken) {
        JsonNode node = post(config.tokenRefreshPath(), baseInfoNode().toString(), sessionToken);
        return node.path("typing_ticket").asText("");
    }

    private void sendTyping(String sessionToken, String userId, int status, String typingTicket) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("ilink_user_id", userId);
        body.put("typing_ticket", typingTicket);
        body.put("status", status);
        body.set("base_info", baseInfoNode());
        post(config.sendTypingPath(), body.toString(), sessionToken);
    }

    private JsonNode post(String path, String body) {
        return post(path, body, null);
    }

    private JsonNode get(String path, String sessionToken) {
        int attempts = Math.max(0, config.maxRetries()) + 1;
        BotException lastError = null;
        for (int i = 0; i < attempts; i++) {
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder(baseUri.resolve(path))
                        .timeout(Duration.ofSeconds(35))
                        .GET();
                withCommonHeaders(builder, sessionToken);
                HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 400) {
                    lastError = new BotException(response.statusCode(), "GET failed: " + response.body());
                    if (!isRetryableStatus(response.statusCode()) || i + 1 >= attempts) {
                        throw lastError;
                    }
                    continue;
                }
                return objectMapper.readTree(response.body().isBlank() ? "{}" : response.body());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new BotException(-1, "Protocol call interrupted: " + ex.getMessage());
            } catch (IOException ex) {
                lastError = new BotException(-1, "Protocol call failed: " + ex.getMessage());
                if (i + 1 >= attempts) {
                    throw lastError;
                }
            }
        }
        throw lastError == null ? new BotException(-1, "Protocol call failed") : lastError;
    }

    private JsonNode post(String path, String body, String sessionToken) {
        int attempts = Math.max(0, config.maxRetries()) + 1;
        BotException lastError = null;
        for (int i = 0; i < attempts; i++) {
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder(baseUri.resolve(path))
                        .timeout(Duration.ofSeconds(30))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body));
                withCommonHeaders(builder, sessionToken);
                HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 400) {
                    lastError = new BotException(response.statusCode(), "Request failed: " + response.body());
                    if (!isRetryableStatus(response.statusCode()) || i + 1 >= attempts) {
                        throw lastError;
                    }
                    continue;
                }
                return objectMapper.readTree(response.body().isBlank() ? "{}" : response.body());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new BotException(-1, "Protocol call interrupted: " + ex.getMessage());
            } catch (IOException ex) {
                lastError = new BotException(-1, "Protocol call failed: " + ex.getMessage());
                if (i + 1 >= attempts) {
                    throw lastError;
                }
            }
        }
        throw lastError == null ? new BotException(-1, "Protocol call failed") : lastError;
    }

    private boolean isRetryableStatus(int status) {
        return status == 408 || status == 429 || status >= 500;
    }

    private void withCommonHeaders(HttpRequest.Builder builder, String sessionToken) {
        builder.header("iLink-App-ClientVersion", "1");
        builder.header("AuthorizationType", "ilink_bot_token");
        builder.header("X-WECHAT-UIN", randomUinBase64());
        if (sessionToken != null && !sessionToken.isBlank()) {
            builder.header("Authorization", "Bearer " + sessionToken);
        }
    }

    private ObjectNode baseInfoNode() {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("channel_version", " ");
        return node;
    }

    private String extractText(List<Model.MessageItem> items, JsonNode msg) {
        for (Model.MessageItem item : items) {
            if (item.type() == 1) {
                return item.text();
            }
        }
        return msg.path("text").asText("");
    }

    private List<Model.MessageItem> parseItems(JsonNode items) {
        List<Model.MessageItem> parsed = new ArrayList<>();
        if (items == null || items.isMissingNode()) {
            return parsed;
        }
        for (JsonNode item : items) {
            int type = item.path("type").asInt();
            switch (type) {
                case 1 -> parsed.add(Model.MessageItem.text(item.path("text_item").path("text").asText("")));
                case 2 -> parsed.add(Model.MessageItem.image(
                        item.path("image_item").path("media_id").asText(""),
                        extractAesKey(item.path("image_item"))
                ));
                case 3 -> parsed.add(Model.MessageItem.voice(
                        item.path("voice_item").path("media_id").asText(""),
                        extractAesKey(item.path("voice_item"))
                ));
                case 4 -> parsed.add(Model.MessageItem.file(
                        item.path("file_item").path("media_id").asText(""),
                        item.path("file_item").path("file_name").asText(""),
                        item.path("file_item").path("mime_type").asText("application/octet-stream"),
                        extractAesKey(item.path("file_item"))
                ));
                case 5 -> parsed.add(Model.MessageItem.video(
                        item.path("video_item").path("media_id").asText(""),
                        extractAesKey(item.path("video_item"))
                ));
                default -> {
                    // ignore unknown types for forward compatibility
                }
            }
        }
        return parsed;
    }

    private String extractAesKey(JsonNode node) {
        if (node == null || node.isMissingNode()) {
            return "";
        }
        String aesKey = node.path("aes_key").asText("");
        if (!aesKey.isBlank()) {
            return aesKey;
        }
        return node.path("aeskey").asText("");
    }

    private String randomUinBase64() {
        int value = ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);
        return java.util.Base64.getEncoder().encodeToString(String.valueOf(value).getBytes(StandardCharsets.UTF_8));
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private void sleepSilently(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
