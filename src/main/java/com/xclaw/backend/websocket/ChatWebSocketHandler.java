package com.xclaw.backend.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;

import jakarta.annotation.Resource;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 前端用户WebSocket处理器
 * 处理路径: /xclaw/ws/chat/{instanceId}
 *
 * 接收用户输入的消息，转发给对应的OpenClaw插件
 */
@Slf4j
@Component
public class ChatWebSocketHandler implements WebSocketHandler {

    @Resource
    private WebSocketSessionManager sessionManager;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 会话到instanceId的映射
     */
    private final Map<String, Long> sessionToInstanceId = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 从路径中获取instanceId
        String path = session.getUri().getPath();
        String[] parts = path.split("/");
        String instanceIdStr = parts[parts.length - 1];

        try {
            Long instanceId = Long.parseLong(instanceIdStr);
            sessionToInstanceId.put(session.getId(), instanceId);
            sessionManager.registerFrontSession(instanceId, session);

            // 发送连接成功消息
            sendMessage(session, Map.of(
                    "type", "system",
                    "status", "connected",
                    "message", "WebSocket连接成功",
                    "instanceId", instanceId
            ));

            log.info("[ChatWebSocket] 连接建立: instanceId={}, sessionId={}",
                    instanceId, session.getId());
        } catch (NumberFormatException e) {
            log.error("[ChatWebSocket] 无效的instanceId: {}", instanceIdStr);
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Invalid instanceId"));
        }
    }

    @Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) throws Exception {
        Long instanceId = sessionToInstanceId.get(session.getId());
        if (instanceId == null) {
            log.warn("[ChatWebSocket] 未找到会话对应的instanceId");
            return;
        }

        try {
            String payload = message.getPayload().toString();
            Map<String, Object> msgMap = objectMapper.readValue(payload, Map.class);

            String type = (String) msgMap.get("type");
            log.info("[ChatWebSocket] 收到消息: instanceId={}, type={}", instanceId, type);

            if ("message".equals(type)) {
                // 用户发送消息 - 转发给OpenClaw插件
                handleUserMessage(instanceId, msgMap);
            } else if ("ping".equals(type)) {
                // 心跳响应
                sendMessage(session, Map.of("type", "pong"));
            } else if ("agent_list".equals(type)) {
                // 获取Agent列表
                handleAgentListRequest(instanceId);
            } else if ("session_history".equals(type)) {
                // 获取会话历史
                handleSessionHistoryRequest(instanceId, msgMap);
            }
        } catch (Exception e) {
            log.error("[ChatWebSocket] 处理消息失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 处理用户发送的消息
     */
    private void handleUserMessage(Long instanceId, Map<String, Object> msgMap) {
        String content = (String) msgMap.get("content");
        String sessionKey = (String) msgMap.get("sessionKey");

        // 构建转发给OpenClaw插件的消息
        Map<String, Object> forwardMsg = Map.of(
                "type", "message",
                "action", "send",
                "content", content,
                "sessionKey", sessionKey != null ? sessionKey : "default",
                "instanceId", instanceId
        );

        // 发送给对应的OpenClaw插件
        WebSocketSession openClawSession = sessionManager.getOpenClawSession(instanceId);
        if (openClawSession != null && openClawSession.isOpen()) {
            try {
                sendMessage(openClawSession, forwardMsg);
                log.info("[ChatWebSocket] 消息已转发到OpenClaw插件: instanceId={}", instanceId);
            } catch (Exception e) {
                log.error("[ChatWebSocket] 转发消息失败: {}", e.getMessage(), e);
            }
        } else {
            log.warn("[ChatWebSocket] OpenClaw插件未连接: instanceId={}", instanceId);
            // 向前端发送错误消息
            WebSocketSession frontSession = sessionManager.getFrontSession(instanceId);
            if (frontSession != null && frontSession.isOpen()) {
                try {
                    sendMessage(frontSession, Map.of(
                            "type", "error",
                            "message", "OpenClaw实例未连接，请稍后重试"
                    ));
                } catch (Exception e) {
                    log.error("[ChatWebSocket] 发送错误消息失败: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * 处理Agent列表请求
     */
    private void handleAgentListRequest(Long instanceId) {
        Map<String, Object> forwardMsg = Map.of(
                "type", "request",
                "action", "agent_list",
                "instanceId", instanceId
        );

        WebSocketSession openClawSession = sessionManager.getOpenClawSession(instanceId);
        if (openClawSession != null && openClawSession.isOpen()) {
            try {
                sendMessage(openClawSession, forwardMsg);
            } catch (Exception e) {
                log.error("[ChatWebSocket] 转发Agent列表请求失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 处理会话历史请求
     */
    private void handleSessionHistoryRequest(Long instanceId, Map<String, Object> msgMap) {
        String sessionKey = (String) msgMap.get("sessionKey");
        Map<String, Object> forwardMsg = Map.of(
                "type", "request",
                "action", "session_history",
                "sessionKey", sessionKey != null ? sessionKey : "default",
                "instanceId", instanceId
        );

        WebSocketSession openClawSession = sessionManager.getOpenClawSession(instanceId);
        if (openClawSession != null && openClawSession.isOpen()) {
            try {
                sendMessage(openClawSession, forwardMsg);
            } catch (Exception e) {
                log.error("[ChatWebSocket] 转发会话历史请求失败: {}", e.getMessage());
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        Long instanceId = sessionToInstanceId.get(session.getId());
        log.error("[ChatWebSocket] 传输错误: instanceId={}, error={}", instanceId, exception.getMessage());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) throws Exception {
        Long instanceId = sessionToInstanceId.remove(session.getId());
        if (instanceId != null) {
            sessionManager.removeFrontSession(instanceId);
        }
        log.info("[ChatWebSocket] 连接关闭: instanceId={}, status={}", instanceId, closeStatus);
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;
    }

    /**
     * 发送WebSocket消息
     */
    private void sendMessage(WebSocketSession session, Object message) throws Exception {
        String json = objectMapper.writeValueAsString(message);
        session.sendMessage(new TextMessage(json));
    }
}
