package com.example.supervise.server.service;

import org.jboss.netty.channel.Channel;
import org.jboss.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket连接管理服务
 * 负责管理前端WebSocket连接和消息推送
 */
@Service
public class WebSocketService {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketService.class);

    /**
     * 在线前端客户端集合：clientId -> Channel
     */
    private final ConcurrentHashMap<String, Channel> onlineFrontClients = new ConcurrentHashMap<>();

    /**
     * 广播消息到所有在线前端客户端
     * @param message 消息内容（String或TextWebSocketFrame）
     */
    public void broadcast(Object message) {
        if (onlineFrontClients.isEmpty()) {
            logger.debug("无在线前端客户端，跳过广播");
            return;
        }

        TextWebSocketFrame frame = message instanceof TextWebSocketFrame
            ? (TextWebSocketFrame) message
            : new TextWebSocketFrame(message.toString());

        int successCount = 0;
        int failCount = 0;

        for (Channel channel : onlineFrontClients.values()) {
            if (channel.isConnected() && channel.isOpen()) {
                try {
                    channel.write(frame);
                    successCount++;
                } catch (Exception e) {
                    logger.error("向前端推送消息失败", e);
                    failCount++;
                }
            } else {
                failCount++;
            }
        }

        logger.debug("广播消息完成：成功{}个，失败{}个", successCount, failCount);
    }

    /**
     * 添加前端客户端连接
     * @param clientId 客户端ID（可为null）
     * @param channel Netty通道
     */
    public void addClient(String clientId, Channel channel) {
        String key = clientId != null ? clientId : channel.getId().toString();
        onlineFrontClients.put(key, channel);
        logger.info("前端客户端 [{}] 加入连接，当前在线数：{}", key, onlineFrontClients.size());
    }

    /**
     * 移除前端客户端连接
     * @param clientId 客户端ID（可为null）
     * @param channel Netty通道
     */
    public void removeClient(String clientId, Channel channel) {
        String key = clientId != null ? clientId : channel.getId().toString();
        Channel removed = onlineFrontClients.remove(key);
        if (removed != null) {
            logger.info("前端客户端 [{}] 断开连接，当前在线数：{}", key, onlineFrontClients.size());
        }
    }

    /**
     * 获取当前在线前端客户端数量
     */
    public int getOnlineClientCount() {
        return onlineFrontClients.size();
    }

    /**
     * 检查指定客户端是否在线
     */
    public boolean isClientOnline(String clientId) {
        Channel channel = onlineFrontClients.get(clientId);
        return channel != null && channel.isConnected() && channel.isOpen();
    }
}
