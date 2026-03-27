package com.agent4j.wechatbot.spring;

import com.agent4j.wechatbot.auth.AuthService;
import com.agent4j.wechatbot.core.WeChatBotClient;
import com.agent4j.wechatbot.core.login.LoginState;
import com.agent4j.wechatbot.media.MediaService;
import com.agent4j.wechatbot.protocol.HttpWeChatBotApi;
import com.agent4j.wechatbot.protocol.ProtocolConfig;
import com.agent4j.wechatbot.protocol.WeChatBotApi;
import com.agent4j.wechatbot.store.SessionStore;
import com.agent4j.wechatbot.store.file.FileSessionStore;
import com.agent4j.wechatbot.typing.TypingService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.RestController;

@AutoConfiguration
@EnableConfigurationProperties(WeChatBotProperties.class)
public class WeChatBotAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public SessionStore sessionStore() {
        return new FileSessionStore();
    }

    @Bean
    @ConditionalOnMissingBean
    public WeChatBotApi weChatBotApi(WeChatBotProperties properties) {
        WeChatBotProperties.Protocol p = properties.getProtocol();
        ProtocolConfig config = new ProtocolConfig(
                p.getLoginPath(),
                p.getLoginStatusPath(),
                p.getPollPath(),
                p.getSendTextPath(),
                p.getSendTypingPath(),
                p.getMediaUploadPath(),
                p.getMediaDownloadPath(),
                p.getTokenRefreshPath(),
                p.getMaxRetries()
        );
        return new HttpWeChatBotApi(properties.getBaseUrl(), config);
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthService authService(SessionStore sessionStore) {
        return new AuthService(sessionStore);
    }

    @Bean
    @ConditionalOnMissingBean
    public MediaService mediaService(WeChatBotApi api, WeChatBotProperties properties) {
        return new MediaService(api, properties.getCdnBaseUrl());
    }

    @Bean
    @ConditionalOnMissingBean
    public TypingService typingService(WeChatBotApi api, SessionStore sessionStore) {
        return new TypingService(api, sessionStore);
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnMissingBean
    public WeChatBotClient weChatBotClient(AuthService authService, WeChatBotApi api, LoginState loginState) {
        return new WeChatBotClient(api, authService, loginState);
    }

    /**
     * Runs after the web server is listening so /wechatbot/qrcode can be opened while login() blocks on QR.
     */
    @Bean
    @ConditionalOnProperty(prefix = "wechatbot", name = "auto-start", havingValue = "true")
    public ApplicationListener<ApplicationReadyEvent> weChatBotApplicationReadyListener(WeChatBotClient client) {
        return event -> client.start();
    }

    @Bean
    @ConditionalOnMissingBean
    public LoginState loginState() {
        return new LoginState();
    }

    @Bean
    @ConditionalOnMissingBean
    public WeChatBotLoginService weChatBotLoginService(WeChatBotClient client, LoginState loginState) {
        return new WeChatBotLoginService(client, loginState);
    }

    @Bean
    @ConditionalOnClass(RestController.class)
    @ConditionalOnMissingBean
    public WeChatBotLoginController weChatBotLoginController(WeChatBotLoginService loginService) {
        return new WeChatBotLoginController(loginService);
    }

    @Bean
    @ConditionalOnMissingBean
    public WeChatBotOperations weChatBotOperations(WeChatBotClient client, MediaService mediaService) {
        return new WeChatBotOperations(client, mediaService);
    }
}
