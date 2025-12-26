package com.example.supervise.server.service;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Client;
import com.example.supervise.common.data.Report;
import com.example.supervise.server.data.Common;
import com.example.supervise.server.data.Record;
import org.jboss.netty.channel.Channel;
import org.jboss.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * 客户端管理服务层
 * 负责客户端相关的业务逻辑处理
 */
@Service
public class ClientService {

    private static final Logger logger = LoggerFactory.getLogger(ClientService.class);



    @Autowired
    private WebSocketService webSocketService;

    /**
     * 获取所有客户端列表
     */
    public List<Client> getAllClients() {
        return new ArrayList<>(Common.clients.getClients().values());
    }

    /**
     * 更新客户端名称（由 SocketServer 调用）
     * @param clientIp 客户端IP
     * @param newName 新名称
     * @return 是否更新成功
     */
    public boolean updateClientName(String clientIp, String newName) {
        try {
            logger.info("========== 开始更新客户端名称 ==========");
            logger.info("参数 - IP: {}, NewName: {}", clientIp, newName);

            // 打印当前所有客户端
            logger.info("当前 WebServer 客户端列表（更新前）:");
            for (Client client : Common.clients.getClients().values()) {
                logger.info("  - Name: {}, IP: {}", client.getName(), client.getIp());
            }

            // 根据 IP 查找客户端
            Client clientToUpdate = null;
            String oldName = null;

            for (Client client : Common.clients.getClients().values()) {
                if (clientIp.equals(client.getIp())) {
                    clientToUpdate = client;
                    oldName = client.getName();
                    break;
                }
            }

            if (clientToUpdate == null) {
                logger.warn("未找到IP为 {} 的客户端，无法更新名称", clientIp);
                logger.warn("========== 更新客户端名称失败 ==========");
                return false;
            }

            logger.info("找到客户端 - OldName: {}, IP: {}", oldName, clientIp);

            // 更新客户端名称
            // 因为客户端是以 name 为 key 存储的，需要删除旧key，插入新key
            Client removed = Common.clients.getClients().remove(oldName);
            logger.info("从 Map 中移除旧key: {}, 移除结果: {}", oldName, (removed != null));

            clientToUpdate.setName(newName);
            logger.info("设置 Client 对象的 name 为: {} (实际值: {})", newName, clientToUpdate.getName());

            Common.clients.getClients().put(newName, clientToUpdate);
            logger.info("用新key: {} 插入 Client 对象", newName);

            // 更新数据库中所有历史记录的名称
            updateHistoryRecordName(oldName, newName);
            logger.info("已更新数据库中所有历史记录的名称: {} -> {}", oldName, newName);

            // 更新ClientChannelManager中的Channel映射
            try {
                com.example.supervise.server.net.ClientChannelManager channelManager =
                    com.example.supervise.server.utils.SpringContextUtils.getBean(com.example.supervise.server.net.ClientChannelManager.class);
                if (channelManager != null) {
                    channelManager.updateClientName(oldName, newName);
                    logger.info("已更新ClientChannelManager中的Channel映射: {} -> {}", oldName, newName);
                }
            } catch (Exception ex) {
                logger.warn("更新ClientChannelManager失败: {}", ex.getMessage());
            }

            // 验证更新
            Client verifyClient = Common.clients.getClients().get(newName);
            if (verifyClient != null && newName.equals(verifyClient.getName())) {
                logger.info("验证成功 - 客户端名称已正确更新为: {}", verifyClient.getName());
            } else {
                logger.warn("验证失败 - 客户端名称可能未正确更新");
            }

            logger.info("当前 WebServer 客户端列表（更新后）:");
            for (Client client : Common.clients.getClients().values()) {
                logger.info("  - Name: {}, IP: {}", client.getName(), client.getIp());
            }

            logger.info("WebServer 客户端名称已更新 - OldName: {}, NewName: {}, IP: {}",
                       oldName, newName, clientIp);
            logger.info("========== 更新客户端名称成功 ==========");

            return true;

        } catch (Exception e) {
            logger.error("更新客户端名称失败: IP={}, NewName={}", clientIp, newName, e);
            logger.error("========== 更新客户端名称失败 ==========");
            return false;
        }
    }

    /**
     * 获取指定客户端的监控记录
     */
    public List<Record> getClientRecords(String name, long start, long end) {
        return Common.recordRepository.getRecords(name, start, end);
    }

    /**
     * 删除指定客户端
     */
    public void deleteClient(String name) {
        Common.clients.getClients().remove(name);
        logger.info("客户端 [{}] 已删除", name);
    }

    /**
     * 获取所有离线客户端
     */
    public List<Client> getOfflineClients() {
        LinkedList<Client> offlineClients = new LinkedList<>();
        for (Client client : Common.clients.getClients().values()) {
            if (!client.isOnline()) {
                offlineClients.add(client);
            }
        }
        return offlineClients;
    }

    /**
     * 处理客户端上线
     */
    public void handleClientOnline(Client client, String clientIp) {
        // 保留客户端自己设置的IP（192.168.3.xxx），不使用网络获取的真实IP
        // 只有当客户端没有设置IP时，才使用网络获取的IP
        if (client.getIp() == null || client.getIp().isEmpty()) {
            client.setIp(clientIp);
        }

        // 检查是否已存在该IP的客户端（用于恢复客户端重启后的名称）
        Client existingClient = null;
        String existingClientName = null;
        for (Client c : Common.clients.getClients().values()) {
            if (client.getIp().equals(c.getIp())) {
                existingClient = c;
                existingClientName = c.getName();
                break;
            }
        }

        // 如果该IP的客户端已存在，使用旧名称而不是客户端发送的新名称
        if (existingClient != null) {
            logger.info("检测到客户端 [{}] 重新上线，恢复旧名称: {}", client.getIp(), existingClientName);
            client.setName(existingClientName);
            // 更新客户端的其他信息（如硬件信息）
            existingClient.setOnline(true);
            // 用更新后的客户端对象替换旧的
            Common.clients.getClients().put(existingClientName, existingClient);
        } else {
            // 新客户端，直接添加
            client.setOnline(true);
            Common.clients.getClients().put(client.getName(), client);
        }

        logger.info("客户端 [{}] 上线! IP: {}", client.getName(), client.getIp());

        // 通过WebSocket向前端推送客户端上线消息
        pushClientOnlineToFront(client);
    }

    /**
     * 保存客户端上报的监控数据
     */
    public void saveClientReport(Report report) {
        Record record = new Record();
        record.setAvgload(report.getLoad());
        record.setCpunum(report.getCpus());
        record.setName(report.getName());
        record.setTimestamp(System.currentTimeMillis());
        record.setOs(report.getOS());
        record.setMemoryUsage(report.getMemoryUsage());
        record.setCpuUsage(report.getCpuUsage());
        record.setDiskStorage(report.getDiskStorage());
        record.setMemory(report.getMemory());

        Common.recordRepository.save(record);
        logger.debug("保存客户端 [{}] 监控数据: {}", report.getName(), JSON.toJSONString(record));
    }

    /**
     * 更新数据库中所有历史记录的客户端名称
     * @param oldName 旧名称
     * @param newName 新名称
     */
    private void updateHistoryRecordName(String oldName, String newName) {
        try {
            // 查询所有旧名称的记录
            List<Record> oldRecords = Common.recordRepository.getList().stream()
                .filter(r -> oldName.equals(r.getName()))
                .collect(java.util.stream.Collectors.toList());

            logger.info("找到 {} 条需要更新名称的历史记录", oldRecords.size());

            // 更新每条记录的名称
            for (Record record : oldRecords) {
                record.setName(newName);
                Common.recordRepository.save(record);
            }

            logger.info("成功更新 {} 条历史记录的名称", oldRecords.size());
        } catch (Exception e) {
            logger.error("更新历史记录名称失败: oldName={}, newName={}", oldName, newName, e);
        }
    }

    /**
     * 处理客户端下线
     */
    public void handleClientOffline(Client client) {
        if (client != null) {
            // 使用IP查找客户端（因为重命名后客户端可能使用旧名称）
            Client storedClient = null;
            for (Client c : Common.clients.getClients().values()) {
                if (client.getIp().equals(c.getIp())) {
                    storedClient = c;
                    break;
                }
            }

            if (storedClient != null) {
                storedClient.setOnline(false);
                logger.info("客户端 [{}] 下线! IP: {}", storedClient.getName(), client.getIp());
            } else {
                logger.warn("未找到匹配的客户端: Name={}, IP={}", client.getName(), client.getIp());
            }

            // 向前端推送客户端下线消息（使用正确的新名称）
            if (storedClient != null) {
                pushClientOfflineToFront(storedClient);
            } else {
                pushClientOfflineToFront(client);
            }
        }
    }

    /**
     * 向前端推送客户端上线消息
     */
    private void pushClientOnlineToFront(Client client) {
        ClientPushDTO pushDTO = new ClientPushDTO();
        pushDTO.setType("CLIENT_ONLINE");
        pushDTO.setIp(client.getIp());
        pushDTO.setName(client.getName());

        String pushMsg = JSON.toJSONString(pushDTO);
        webSocketService.broadcast(pushMsg);
        logger.info("已向前端推送客户端上线消息：{}", pushMsg);
    }

    /**
     * 向前端推送客户端下线消息
     */
    private void pushClientOfflineToFront(Client client) {
        ClientPushDTO pushDTO = new ClientPushDTO();
        pushDTO.setType("CLIENT_OFFLINE");
        pushDTO.setIp(client.getIp());
        pushDTO.setName(client.getName());

        String pushMsg = JSON.toJSONString(pushDTO);
        webSocketService.broadcast(new TextWebSocketFrame(pushMsg));
        logger.info("已向前端推送客户端下线消息：{}", pushMsg);
    }


    private static class ClientPushDTO {
        private String type;
        private String ip;
        private String name;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getIp() {
            return ip;
        }

        public void setIp(String ip) {
            this.ip = ip;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
