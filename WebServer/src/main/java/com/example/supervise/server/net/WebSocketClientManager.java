package com.example.supervise.server.net;

import org.jboss.netty.channel.Channel;
import org.jboss.netty.channel.group.ChannelGroup;
import org.jboss.netty.channel.group.DefaultChannelGroup;
import org.jboss.netty.handler.codec.http.websocketx.TextWebSocketFrame; // 必须是Netty 3.x包
import org.jboss.netty.util.internal.ConcurrentHashMap;

public class WebSocketClientManager {
    // 存储所有在线前端连接
    public static final ChannelGroup ONLINE_FRONT_CLIENTS = new DefaultChannelGroup();
    // 按客户端ID绑定连接（可选）
    public static final ConcurrentHashMap<String, Channel> CLIENT_MAP = new ConcurrentHashMap<>();

    // 重载1：接收TextWebSocketFrame（适配你传入的类型）
    public static void broadcast(TextWebSocketFrame frame) {
        if (ONLINE_FRONT_CLIENTS.isEmpty()) {
            return;
        }
        ONLINE_FRONT_CLIENTS.write(frame); // Netty 3.x ChannelGroup支持直接写Frame
    }

    // 重载2：接收String（简化调用）
    public static void broadcast(String message) {
        if (ONLINE_FRONT_CLIENTS.isEmpty()) {
            return;
        }
        TextWebSocketFrame frame = new TextWebSocketFrame(message);
        ONLINE_FRONT_CLIENTS.write(frame);
    }

    // 单播、添加/移除连接方法保持不变
    public static void unicast(String clientId, String message) {
        Channel channel = CLIENT_MAP.get(clientId);
        if (channel != null && channel.isConnected()) {
            channel.write(new TextWebSocketFrame(message));
        }
    }

    public static void addClient(String clientId, Channel channel) {
        ONLINE_FRONT_CLIENTS.add(channel);
        if (clientId != null) {
            CLIENT_MAP.put(clientId, channel);
        }
    }

    public static void removeClient(String clientId, Channel channel) {
        ONLINE_FRONT_CLIENTS.remove(channel);
        if (clientId != null) {
            CLIENT_MAP.remove(clientId);
        }
    }
}