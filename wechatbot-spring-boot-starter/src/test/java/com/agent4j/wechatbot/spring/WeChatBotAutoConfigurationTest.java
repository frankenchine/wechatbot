package com.agent4j.wechatbot.spring;

import static org.assertj.core.api.Assertions.assertThat;

import com.agent4j.wechatbot.core.WeChatBotClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class WeChatBotAutoConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(WeChatBotAutoConfiguration.class));

    @Test
    void shouldCreateClientBean() {
        contextRunner.run(ctx -> {
            assertThat(ctx).hasSingleBean(WeChatBotClient.class);
            assertThat(ctx).hasSingleBean(WeChatBotOperations.class);
            assertThat(ctx).hasSingleBean(WeChatBotLoginService.class);
            assertThat(ctx).hasSingleBean(WeChatBotLoginController.class);
        });
    }
}
