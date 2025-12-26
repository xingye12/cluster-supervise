package com.example.supervise.server.net;

import org.jboss.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端Channel管理器（WebServer）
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
     * 根据IP获取客户端Channel
     */
    public Channel getClientChannelByIp(String clientIp) {
        for (java.util.Map.Entry<String, Channel> entry : clientChannels.entrySet()) {
            Channel channel = entry.getValue();
            // 从Channel的attachment中获取Client对象
            if (channel.getAttachment() instanceof com.example.supervise.common.data.Client) {
                com.example.supervise.common.data.Client client =
                    (com.example.supervise.common.data.Client) channel.getAttachment();
                if (clientIp.equals(client.getIp())) {
                    return channel;
                }
            }
        }
        return null;
    }

    /**
     * 向指定IP的客户端发送消息
     */
    public boolean sendToClient(String clientIp, String message) {
        Channel channel = getClientChannelByIp(clientIp);
        if (channel != null && channel.isConnected()) {
            try {
                channel.write(message + "\n");
                logger.info("消息已发送到客户端: IP={}, Message={}", clientIp, message);
                return true;
            } catch (Exception e) {
                logger.error("发送消息到客户端失败: IP={}", clientIp, e);
                return false;
            }
        }
        logger.warn("客户端Channel不可用: IP={}", clientIp);
        return false;
    }
}
