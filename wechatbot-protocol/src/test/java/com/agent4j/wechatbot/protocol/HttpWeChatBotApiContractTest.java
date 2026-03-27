package com.agent4j.wechatbot.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class HttpWeChatBotApiContractTest {
    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendItemsShouldIncludeAesKeyForMedia() throws Exception {
        AtomicReference<String> bodyRef = new AtomicReference<>("");
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/sendmessage", ex -> {
            bodyRef.set(readBody(ex));
            writeJson(ex, "{\"ret\":0}");
        });
        server.start();

        ProtocolConfig cfg = new ProtocolConfig("/login", "/poll-login", "/poll", "/sendmessage", "/sendtyping", "/upload", "/download", "/getconfig", 0);
        HttpWeChatBotApi api = new HttpWeChatBotApi("http://127.0.0.1:" + server.getAddress().getPort(), cfg);
        api.sendItems("token", "u1", List.of(Model.MessageItem.image("enc-1", "00112233445566778899aabbccddeeff")), "ctx-1");

        JsonNode root = new ObjectMapper().readTree(bodyRef.get());
        JsonNode image = root.path("msg").path("item_list").get(0).path("image_item");
        assertEquals("enc-1", image.path("media_id").asText());
        assertEquals("00112233445566778899aabbccddeeff", image.path("aes_key").asText());
    }

    @Test
    void getUploadUrlShouldSendRawMediaFields() throws Exception {
        AtomicReference<String> bodyRef = new AtomicReference<>("");
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/getuploadurl", ex -> {
            bodyRef.set(readBody(ex));
            writeJson(ex, "{\"upload_param\":\"up-1\"}");
        });
        server.start();

        ProtocolConfig cfg = new ProtocolConfig("/login", "/poll-login", "/poll", "/sendmessage", "/sendtyping", "/getuploadurl", "/download", "/getconfig", 0);
        HttpWeChatBotApi api = new HttpWeChatBotApi("http://127.0.0.1:" + server.getAddress().getPort(), cfg);
        Model.UploadUrl result = api.getUploadUrl("token", "u1", "a.png", 128, 128, "md5hex", "fileKey1", "aesHex", 2);

        JsonNode req = new ObjectMapper().readTree(bodyRef.get());
        assertEquals("up-1", result.uploadParam());
        assertEquals(128, req.path("rawsize").asInt());
        assertEquals(128, req.path("filesize").asInt());
        assertEquals("md5hex", req.path("rawfilemd5").asText());
        assertEquals("fileKey1", req.path("filekey").asText());
        assertEquals("aesHex", req.path("aeskey").asText());
        assertEquals(2, req.path("media_type").asInt());
        assertTrue(req.has("base_info"));
    }

    @Test
    void qrLoginApisShouldMapFields() throws Exception {
        AtomicReference<String> statusPathRef = new AtomicReference<>("");
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/get_bot_qrcode", ex -> writeJson(ex, "{\"qrcode\":\"t1\",\"qrcode_img_content\":\"u1\"}"));
        server.createContext("/get_qrcode_status", ex -> {
            statusPathRef.set(ex.getRequestURI().toString());
            writeJson(ex, "{\"status\":\"confirmed\",\"bot_token\":\"bt1\"}");
        });
        server.start();

        ProtocolConfig cfg = new ProtocolConfig(
                "/get_bot_qrcode",
                "/get_qrcode_status",
                "/poll",
                "/sendmessage",
                "/sendtyping",
                "/getuploadurl",
                "/download",
                "/getconfig",
                0
        );
        HttpWeChatBotApi api = new HttpWeChatBotApi("http://127.0.0.1:" + server.getAddress().getPort(), cfg);
        Model.QrCode qr = api.getQrCode();
        assertEquals("t1", qr.token());
        assertEquals("u1", qr.qrCodeUrl());

        Model.QrCodeStatusResult status = api.getQrCodeStatus("t1");
        assertEquals(Model.QrCodeStatus.confirmed, status.status());
        assertEquals("bt1", status.botToken());
        assertTrue(statusPathRef.get().contains("qrcode=t1"));
    }

    @Test
    void loginShouldRefreshQrWhenExpiredThenConfirmed() throws Exception {
        java.util.concurrent.atomic.AtomicInteger qrCalls = new java.util.concurrent.atomic.AtomicInteger();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/get_bot_qrcode", ex -> {
            qrCalls.incrementAndGet();
            writeJson(ex, "{\"qrcode\":\"t" + qrCalls.get() + "\",\"qrcode_img_content\":\"u\"}");
        });
        java.util.concurrent.atomic.AtomicInteger statusCalls = new java.util.concurrent.atomic.AtomicInteger();
        server.createContext("/get_qrcode_status", ex -> {
            int n = statusCalls.incrementAndGet();
            if (n == 1) {
                writeJson(ex, "{\"status\":\"expired\"}");
            } else {
                writeJson(ex, "{\"status\":\"confirmed\",\"bot_token\":\"btok\"}");
            }
        });
        server.start();

        ProtocolConfig cfg = new ProtocolConfig(
                "/get_bot_qrcode",
                "/get_qrcode_status",
                "/poll",
                "/sendmessage",
                "/sendtyping",
                "/getuploadurl",
                "/download",
                "/getconfig",
                0
        );
        HttpWeChatBotApi api = new HttpWeChatBotApi("http://127.0.0.1:" + server.getAddress().getPort(), cfg);
        Model.LoginResponse resp = api.login();
        assertEquals("btok", resp.sessionToken());
        assertEquals(2, qrCalls.get());
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void writeJson(HttpExchange ex, String body) throws IOException {
        ex.getResponseHeaders().add("Content-Type", "application/json");
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}

