package com.agent4j.wechatbot.media;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agent4j.wechatbot.protocol.WeChatBotApi;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class MediaServiceTest {
    @Test
    void shouldDecryptCdnPayload() throws Exception {
        byte[] aesKeyBytes = new byte[] {
                0x00, 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77,
                (byte) 0x88, (byte) 0x99, (byte) 0xaa, (byte) 0xbb, (byte) 0xcc, (byte) 0xdd, (byte) 0xee, (byte) 0xff
        };
        String directHex = "00112233445566778899aabbccddeeff";
        String base64Raw = java.util.Base64.getEncoder().encodeToString(aesKeyBytes);
        String base64HexString = java.util.Base64.getEncoder().encodeToString(directHex.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        byte[] plain = "hello-media".getBytes();
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aesKeyBytes, "AES"));
        byte[] encrypted = cipher.doFinal(plain);

        MediaService mediaService = new MediaService(new NoopApi());
        assertEquals("hello-media", new String(mediaService.decryptCdnPayload(encrypted, directHex)));
        assertEquals("hello-media", new String(mediaService.decryptCdnPayload(encrypted, base64Raw)));
        assertEquals("hello-media", new String(mediaService.decryptCdnPayload(encrypted, base64HexString)));
    }

    @Test
    void shouldRequireAesKeyForDownloadAndDecrypt() {
        MediaService mediaService = new MediaService(new NoopApi());
        assertThrows(IllegalArgumentException.class, () -> mediaService.downloadAndDecrypt("m1", ""));
    }

    private static final class NoopApi implements WeChatBotApi {
        @Override
        public com.agent4j.wechatbot.protocol.Model.LoginResponse login() {
            return new com.agent4j.wechatbot.protocol.Model.LoginResponse("", "");
        }

        @Override
        public com.agent4j.wechatbot.protocol.Model.PollResult pollMessages(String sessionToken, String cursor) {
            return new com.agent4j.wechatbot.protocol.Model.PollResult(java.util.List.of(), cursor);
        }

        @Override
        public void sendText(String sessionToken, String conversationId, String text) {
        }

        @Override
        public void sendTyping(String sessionToken, String userId, int status) {
        }
    }
}
