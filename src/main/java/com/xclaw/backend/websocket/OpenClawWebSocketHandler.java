package com.xclaw.backend.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xclaw.backend.entity.XclawInstance;
import com.xclaw.backend.service.XclawInstanceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;

import jakarta.annotation.Resource;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OpenClaw插件WebSocket处理器
 * 处理路径: /xclaw/ws/openclaw?ip=xxx&port=xxx&containerId=xxx&deployType=xxx
 *
 * 接收OpenClaw插件的流式输出，转发给对应的前端用户
 * 接收前端用户的消息请求，转发给OpenClaw插件
 */
@Slf4j
@Component
public class OpenClawWebSocketHandler implements WebSocketHandler {

    @Resource
    private WebSocketSessionManager sessionManager;

    @Resource
    private ObjectMapper objectMapper;

    @Resource
    private XclawInstanceService instanceService;

    /**
     * 会话到instanceId的映射
     */
    private final Map<String, Long> sessionToInstanceId = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        URI uri = session.getUri();
        String query = uri.getQuery();

        // 解析query参数
        Map<String, String> params = parseQueryParams(query);
        String ip = params.get("ip");
        String portStr = params.get("port");
        String containerId = params.get("containerId");
        String deployType = params.get("deployType");

        log.info("[OpenClawWebSocket] 插件连接请求: ip={}, port={}, containerId={}, deployType={}",
                ip, portStr, containerId, deployType);

        // 通过ip+port或containerId查找instanceId（先查内存映射，再查数据库）
        Long instanceId = null;
        
        // 1. 先查内存映射
        if (containerId != null && !containerId.isEmpty()) {
            instanceId = sessionManager.getInstanceIdByContainerId(containerId);
        }
        if (instanceId == null && ip != null && portStr != null) {
            try {
                Integer port = Integer.parseInt(portStr);
                instanceId = sessionManager.getInstanceIdByIpPort(ip, port);
            } catch (NumberFormatException e) {
                log.warn("[OpenClawWebSocket] 无效的port: {}", portStr);
            }
        }

        // 2. 内存没找到，查数据库
        if (instanceId == null) {
            XclawInstance instance = null;
            if (containerId != null && !containerId.isEmpty()) {
                instance = instanceService.getOne(
                    new LambdaQueryWrapper<XclawInstance>()
                        .eq(XclawInstance::getContainerId, containerId)
                        .eq(XclawInstance::getDeleted, 0)
                        .last("LIMIT 1")
                );
            }
            if (instance == null && ip != null && portStr != null) {
                try {
                    Integer port = Integer.parseInt(portStr);
                    instance = instanceService.getOne(
                        new LambdaQueryWrapper<XclawInstance>()
                            .eq(XclawInstance::getIp, ip)
                            .eq(XclawInstance::getPort, port)
                            .eq(XclawInstance::getDeleted, 0)
                            .last("LIMIT 1")
                    );
                } catch (NumberFormatException e) {
                    log.warn("[OpenClawWebSocket] 无效的port: {}", portStr);
                }
            }
            if (instance != null) {
                instanceId = instance.getId();
                log.info("[OpenClawWebSocket] 从数据库找到实例: instanceId={}, name={}", 
                    instanceId, instance.getName());
            }
        }

        if (instanceId == null) {
            // 未找到对应的实例，暂时用0作为占位符
            log.warn("[OpenClawWebSocket] 未找到对应的实例: ip={}, port={}, containerId={}",
                    ip, portStr, containerId);
            instanceId = 0L;
        }

        sessionToInstanceId.put(session.getId(), instanceId);
        sessionManager.registerOpenClawSession(instanceId, session);

        // 注册映射关系
        if (containerId != null && !containerId.isEmpty()) {
            sessionManager.registerContainerMapping(containerId, instanceId);
        }
        if (ip != null && portStr != null) {
            try {
                Integer port = Integer.parseInt(portStr);
                sessionManager.registerIpPortMapping(ip, port, instanceId);
            } catch (NumberFormatException ignored) {
            }
        }

        log.info("[OpenClawWebSocket] 插件连接建立: instanceId={}, sessionId={}",
                instanceId, session.getId());
    }

    @Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) throws Exception {
        Long instanceId = sessionToInstanceId.get(session.getId());
        if (instanceId == null) {
            log.warn("[OpenClawWebSocket] 未找到会话对应的instanceId");
            return;
        }

        try {
            String payload = message.getPayload().toString();
            Map<String, Object> msgMap = objectMapper.readValue(payload, Map.class);

            String type = (String) msgMap.get("type");
            log.debug("[OpenClawWebSocket] 收到消息: instanceId={}, type={}", instanceId, type);

            if ("event".equals(type) && "chat".equals(msgMap.get("event"))) {
                // OpenClaw流式输出 - 转发给前端用户
                handleChatEvent(instanceId, msgMap);
            } else if ("status".equals(type)) {
                // 插件状态消息
                log.info("[OpenClawWebSocket] 插件状态: instanceId={}, status={}",
                        instanceId, msgMap.get("status"));
            } else if ("response".equals(type)) {
                // 插件响应消息（agent列表、会话历史等）
                handlePluginResponse(instanceId, msgMap);
            } else if ("pong".equals(type)) {
                // 心跳响应，忽略
            }
        } catch (Exception e) {
            log.error("[OpenClawWebSocket] 处理消息失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 处理OpenClaw流式输出事件
     */
    private void handleChatEvent(Long instanceId, Map<String, Object> msgMap) {
        // 转发给对应的前端用户
        WebSocketSession frontSession = sessionManager.getFrontSession(instanceId);
        if (frontSession != null && frontSession.isOpen()) {
            try {
                sendMessage(frontSession, msgMap);
                log.debug("[OpenClawWebSocket] 流式输出已转发到前端: instanceId={}", instanceId);
            } catch (Exception e) {
                log.error("[OpenClawWebSocket] 转发流式输出失败: {}", e.getMessage());
            }
        } else {
            log.debug("[OpenClawWebSocket] 前端未连接，消息暂存或丢弃: instanceId={}", instanceId);
        }
    }

    /**
     * 处理插件响应消息（agent列表、会话历史等）
     */
    private void handlePluginResponse(Long instanceId, Map<String, Object> msgMap) {
        String action = (String) msgMap.get("action");
        log.info("[OpenClawWebSocket] 收到插件响应: action={}, instanceId={}", action, instanceId);

        // 转发给前端用户
        WebSocketSession frontSession = sessionManager.getFrontSession(instanceId);
        if (frontSession != null && frontSession.isOpen()) {
            try {
                sendMessage(frontSession, msgMap);
            } catch (Exception e) {
                log.error("[OpenClawWebSocket] 转发插件响应失败: {}", e.getMessage());
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        Long instanceId = sessionToInstanceId.get(session.getId());
        log.error("[OpenClawWebSocket] 传输错误: instanceId={}, error={}",
                instanceId, exception.getMessage());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) throws Exception {
        Long instanceId = sessionToInstanceId.remove(session.getId());
        if (instanceId != null) {
            sessionManager.removeOpenClawSession(instanceId);
        }
        log.info("[OpenClawWebSocket] 插件连接关闭: instanceId={}, status={}", instanceId, closeStatus);
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;
    }

    /**
     * 解析query参数
     */
    private Map<String, String> parseQueryParams(String query) {
        Map<String, String> params = new ConcurrentHashMap<>();
        if (query == null || query.isEmpty()) {
            return params;
        }

        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=");
            if (keyValue.length == 2) {
                params.put(keyValue[0], keyValue[1]);
            }
        }
        return params;
    }

    /**
     * 发送WebSocket消息
     */
    private void sendMessage(WebSocketSession session, Object message) throws Exception {
        String json = objectMapper.writeValueAsString(message);
        session.sendMessage(new TextMessage(json));
    }
}
