package com.example.supervise.socketserver.net;

import org.jboss.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端Channel管理器
 * 维护客户端名称到Netty Channel的映射关系
 */
@Component
public class ClientChannelManager {

    private static final Logger logger = LoggerFactory.getLogger(ClientChannelManager.class);

    /**
     * 客户端名称 -> Channel 的映射
     */
    private final ConcurrentHashMap<String, Channel> clientChannels = new ConcurrentHashMap<>();

    /**
     * 添加或更新客户端Channel
     */
    public void addClientChannel(String clientName, Channel channel) {
        clientChannels.put(clientName, channel);
        logger.info("客户端Channel已添加: Name={}, Channel={}", clientName, channel.getId());
    }

    /**
     * 移除客户端Channel
     */
    public void removeClientChannel(String clientName) {
        Channel removed = clientChannels.remove(clientName);
        if (removed != null) {
            logger.info("客户端Channel已移除: Name={}", clientName);
        }
    }

    /**
     * 更新客户端名称
     * @param oldName 旧的客户端名称
     * @param newName 新的客户端名称
     */
    public void updateClientName(String oldName, String newName) {
        Channel channel = clientChannels.remove(oldName);
        if (channel != null) {
            clientChannels.put(newName, channel);
            logger.info("客户端Channel名称已更新: OldName={}, NewName={}", oldName, newName);
        } else {
            logger.warn("更新客户端名称失败：未找到旧名称 - OldName={}", oldName);
        }
    }

    /**
     * 根据客户端名称获取Channel
     */
    public Channel getClientChannel(String clientName) {
        return clientChannels.get(clientName);
    }

    /**
     * 检查客户端是否在线
     */
    public boolean isClientOnline(String clientName) {
        Channel channel = clientChannels.get(clientName);
        return channel != null && channel.isConnected();
    }

    /**
     * 获取所有在线客户端数量
     */
    public int getOnlineClientCount() {
        int count = 0;
        for (Channel channel : clientChannels.values()) {
            if (channel.isConnected()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 清理所有已断开的Channel
     */
    public void cleanupDisconnectedChannels() {
        clientChannels.entrySet().removeIf(entry -> {
            boolean disconnected = !entry.getValue().isConnected();
            if (disconnected) {
                logger.info("清理已断开的客户端Channel: Name={}", entry.getKey());
            }
            return disconnected;
        });
    }
}
