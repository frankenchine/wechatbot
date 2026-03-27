package com.agent4j.wechatbot.spring;

import com.agent4j.wechatbot.core.login.LoginState;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/wechatbot")
public class WeChatBotLoginController {
    private final WeChatBotLoginService loginService;

    public WeChatBotLoginController(WeChatBotLoginService loginService) {
        this.loginService = loginService;
    }

    @GetMapping("/qrcode")
    public LoginState qrcode() {
        return loginService.getState();
    }

    @GetMapping("/login/status")
    public LoginState status() {
        return loginService.getState();
    }

    @PostMapping("/login/start")
    public LoginState start() {
        loginService.startLogin();
        return loginService.getState();
    }
}

