package com.xclaw.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import com.xclaw.backend.websocket.ChatWebSocketHandler;
import com.xclaw.backend.websocket.OpenClawWebSocketHandler;

import jakarta.annotation.Resource;

/**
 * WebSocket Configuration
 * 配置两个WebSocket端点：
 * 1. /xclaw/ws/chat/{instanceId} - 前端用户连接
 * 2. /xclaw/ws/openclaw - OpenClaw插件连接
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Resource
    private ChatWebSocketHandler chatWebSocketHandler;

    @Resource
    private OpenClawWebSocketHandler openClawWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 前端用户WebSocket连接
        registry.addHandler(chatWebSocketHandler, "/xclaw/ws/chat/{instanceId}")
                .setAllowedOrigins("*");

        // OpenClaw插件WebSocket连接
        registry.addHandler(openClawWebSocketHandler, "/xclaw/ws/openclaw")
                .setAllowedOrigins("*");
    }
}
