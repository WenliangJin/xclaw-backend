package com.xclaw.backend.websocket;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket Session Manager
 * 管理前端会话和OpenClaw插件会话的映射关系
 */
@Slf4j
@Component
public class WebSocketSessionManager {

    /**
     * 前端用户会话映射: instanceId -> WebSocketSession
     */
    private final Map<Long, WebSocketSession> frontSessions = new ConcurrentHashMap<>();

    /**
     * OpenClaw插件会话映射: instanceId -> WebSocketSession
     */
    private final Map<Long, WebSocketSession> openClawSessions = new ConcurrentHashMap<>();

    /**
     * containerId映射到instanceId: containerId -> instanceId
     */
    private final Map<String, Long> containerToInstanceId = new ConcurrentHashMap<>();

    /**
     * ip:port映射到instanceId: ip:port -> instanceId
     */
    private final Map<String, Long> ipPortToInstanceId = new ConcurrentHashMap<>();

    /**
     * 注册前端会话
     */
    public void registerFrontSession(Long instanceId, WebSocketSession session) {
        frontSessions.put(instanceId, session);
        log.info("[WebSocket] 前端会话已注册: instanceId={}, 当前前端连接数={}",
                instanceId, frontSessions.size());
    }

    /**
     * 移除前端会话
     */
    public void removeFrontSession(Long instanceId) {
        frontSessions.remove(instanceId);
        log.info("[WebSocket] 前端会话已移除: instanceId={}, 当前前端连接数={}",
                instanceId, frontSessions.size());
    }

    /**
     * 注册OpenClaw插件会话
     */
    public void registerOpenClawSession(Long instanceId, WebSocketSession session) {
        openClawSessions.put(instanceId, session);
        log.info("[WebSocket] OpenClaw插件会话已注册: instanceId={}, 当前插件连接数={}",
                instanceId, openClawSessions.size());
    }

    /**
     * 移除OpenClaw插件会话
     */
    public void removeOpenClawSession(Long instanceId) {
        openClawSessions.remove(instanceId);
        log.info("[WebSocket] OpenClaw插件会话已移除: instanceId={}, 当前插件连接数={}",
                instanceId, openClawSessions.size());
    }

    /**
     * 注册containerId映射
     */
    public void registerContainerMapping(String containerId, Long instanceId) {
        containerToInstanceId.put(containerId, instanceId);
    }

    /**
     * 注册ip:port映射
     */
    public void registerIpPortMapping(String ip, Integer port, Long instanceId) {
        String key = ip + ":" + port;
        ipPortToInstanceId.put(key, instanceId);
    }

    /**
     * 通过containerId获取instanceId
     */
    public Long getInstanceIdByContainerId(String containerId) {
        return containerToInstanceId.get(containerId);
    }

    /**
     * 通过ip和port获取instanceId
     */
    public Long getInstanceIdByIpPort(String ip, Integer port) {
        String key = ip + ":" + port;
        return ipPortToInstanceId.get(key);
    }

    /**
     * 获取前端会话
     */
    public WebSocketSession getFrontSession(Long instanceId) {
        return frontSessions.get(instanceId);
    }

    /**
     * 获取OpenClaw插件会话
     */
    public WebSocketSession getOpenClawSession(Long instanceId) {
        return openClawSessions.get(instanceId);
    }

    /**
     * 检查前端会话是否存在
     */
    public boolean hasFrontSession(Long instanceId) {
        return frontSessions.containsKey(instanceId);
    }

    /**
     * 检查OpenClaw插件会话是否存在
     */
    public boolean hasOpenClawSession(Long instanceId) {
        return openClawSessions.containsKey(instanceId);
    }
}
