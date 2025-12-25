package com.example.supervise.socketserver.service;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Client;
import com.example.supervise.common.data.Server;
import com.example.supervise.socketserver.data.Common;
import com.example.supervise.socketserver.net.ClientChannelManager;
import org.jboss.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 服务器管理服务层（SocketServer模块）
 * 负责服务器相关的业务逻辑处理
 */
@Service
public class ServerService {

    private static final Logger logger = LoggerFactory.getLogger(ServerService.class);

    @Autowired
    private ClientChannelManager clientChannelManager;

    /**
     * 获取所有服务器列表
     */
    public List<Server> getAllServers() {
        return new ArrayList<>(Common.SERVERS.getServers().values());
    }

    /**
     * 根据ID获取服务器信息
     */
    public Server getServerById(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        return Common.SERVERS.getServers().get(id);
    }

    /**
     * 处理服务器上线
     * @param serverIp 服务器IP地址
     * @param channel Netty通道
     * @return 创建的服务器对象
     */
    public Server handleServerOnline(String serverIp, Channel channel) {
        Server server = new Server();
        server.setId(Common.SERVER_ID.getAndAdd(1));
        server.setIp(serverIp);

        // 将服务器加入全局服务器集合
        Common.SERVERS.getServers().put(String.valueOf(server.getId()), server);

        logger.info("服务器上线 - ID: {}, IP: {}", server.getId(), serverIp);

        return server;
    }

    /**
     * 处理客户端注册请求
     * 向客户端返回可用的服务器信息，并保存客户端Channel和客户端信息
     * @param client 客户端信息
     * @param channel Netty通道
     * @return 是否找到可用服务器
     */
    public boolean handleClientRegister(Client client, Channel channel) {
        boolean hasServer = false;

        // 1. 保存客户端信息到 Common.CLIENTS
        Common.CLIENTS.getClients().put(client.getName(), client);
        logger.info("客户端信息已保存 - Name: {}, IP: {}", client.getName(), client.getIp());

        // 2. 保存客户端Channel到ClientChannelManager
        clientChannelManager.addClientChannel(client.getName(), channel);
        logger.info("客户端Channel已保存 - Name: {}, IP: {}", client.getName(), client.getIp());

        // 3. 遍历所有服务器，返回第一个可用的服务器
        for (Map.Entry<String, Server> entry : Common.SERVERS.getServers().entrySet()) {
            Server server = entry.getValue();
            channel.write(server.toString());
            hasServer = true;
            logger.info("客户端注册，分配服务器 - Client: {}, Server ID: {}, Server IP: {}",
                       client.getName(), server.getId(), server.getIp());
            break;
        }

        if (!hasServer) {
            channel.write("No Server");
            logger.warn("客户端注册失败：无可用服务器 - Client: {}", client.getName());
        }

        return hasServer;
    }
}
