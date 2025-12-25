package com.example.supervise.socketserver.service;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Client;
import com.example.supervise.common.data.Command;
import com.example.supervise.common.data.CommandType;
import com.example.supervise.socketserver.data.Common;
import com.example.supervise.socketserver.net.ClientChannelManager;
import com.example.supervise.socketserver.utils.HttpUtil;
import org.jboss.netty.channel.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 客户端控制服务
 * 负责向指定IP的客户端发送控制命令（启动/关闭）
 */
@Service
public class ClientControlService {

    private static final Logger logger = LoggerFactory.getLogger(ClientControlService.class);

    @Autowired
    private ClientChannelManager clientChannelManager;

    /**
     * 根据客户端IP控制客户端（启动/关闭）
     * 注意：on 和 off 都使用 Socket 连接，Client 会保持与 SocketServer 的连接
     *
     * @param clientIp 客户端IP地址（如：192.168.3.1）
     * @param action 控制动作：on=启动，off=关闭
     * @return 控制结果
     */
    public Map<String, Object> controlClientByIp(String clientIp, String action) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 参数验证
            if (clientIp == null || clientIp.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "客户端IP不能为空");
                logger.warn("控制客户端失败：客户端IP为空");
                return result;
            }

            if (action == null || (!action.equals("on") && !action.equals("off"))) {
                result.put("success", false);
                result.put("message", "动作参数必须是 on 或 off");
                logger.warn("控制客户端失败：无效的动作参数 - IP={}, Action={}", clientIp, action);
                return result;
            }

            logger.info("开始控制客户端: IP={}, Action={}", clientIp, action);

            // 1. 根据IP查找客户端
            Client client = findClientByIp(clientIp);

            if (client == null) {
                result.put("success", false);
                result.put("message", "未找到IP为 " + clientIp + " 的客户端");
                logger.warn("未找到客户端: IP={}", clientIp);
                return result;
            }

            logger.info("找到客户端: Name={}, IP={}", client.getName(), client.getIp());

            // 2. 获取客户端对应的Channel
            Channel clientChannel = clientChannelManager.getClientChannel(client.getName());

            if (clientChannel == null) {
                result.put("success", false);
                result.put("message", "客户端 " + client.getIp() + " 的Channel不存在");
                logger.warn("客户端Channel不存在: IP={}, Name={}", client.getIp(), client.getName());
                return result;
            }

            if (!clientChannel.isConnected()) {
                result.put("success", false);
                result.put("message", "客户端 " + client.getIp() + " 未连接");
                logger.warn("客户端未连接: IP={}, Name={}", client.getIp(), client.getName());
                return result;
            }

            // 3. 构建控制命令
            Command controlCommand = new Command();
            controlCommand.setType(CommandType.CLIENT_CONTROL);

            HashMap<String, String> contents = new HashMap<>();
            contents.put("action", action);
            contents.put("clientName", client.getName());
            controlCommand.setContents(contents);

            // 4. 发送控制命令到客户端
            String commandJson = controlCommand.toString();
            logger.info("准备发送控制命令: {}", commandJson.trim());

            clientChannel.write(commandJson);

            logger.info("已向客户端发送控制命令: IP={}, Name={}, Action={}",
                       client.getIp(), client.getName(), action);

            result.put("success", true);
            result.put("message", "控制命令已发送到客户端 " + client.getIp());
            result.put("clientIp", client.getIp());
            result.put("action", action);
            result.put("clientName", client.getName());

        } catch (Exception e) {
            logger.error("控制客户端失败: IP={}, Action={}", clientIp, action, e);
            result.put("success", false);
            result.put("message", "控制失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 修改客户端名称
     *
     * @param clientIp 客户端IP地址
     * @param newName 新的客户端名称
     * @return 修改结果
     */
    public Map<String, Object> renameClient(String clientIp, String newName) {
        Map<String, Object> result = new HashMap<>();

        try {
            // 参数验证
            if (clientIp == null || clientIp.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "客户端IP不能为空");
                logger.warn("重命名客户端失败：客户端IP为空");
                return result;
            }

            if (newName == null || newName.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "新名称不能为空");
                logger.warn("重命名客户端失败：新名称为空");
                return result;
            }

            logger.info("开始重命名客户端: IP={}, NewName={}", clientIp, newName);

            // 1. 根据IP查找客户端
            Client client = findClientByIp(clientIp);

            if (client == null) {
                result.put("success", false);
                result.put("message", "未找到IP为 " + clientIp + " 的客户端");
                logger.warn("未找到客户端: IP={}", clientIp);
                return result;
            }

            String oldName = client.getName();
            logger.info("找到客户端: OldName={}, IP={}", oldName, client.getIp());

            // 2. 更新客户端名称
            client.setName(newName);

            // 3. 更新 Common.CLIENTS 中的客户端信息
            // 因为客户端是以 name 为 key 存储的，需要删除旧key，插入新key
            Common.CLIENTS.getClients().remove(oldName);
            Common.CLIENTS.getClients().put(newName, client);

            // 4. 更新 ClientChannelManager 中的映射
            clientChannelManager.updateClientName(oldName, newName);

            logger.info("客户端重命名成功 - OldName: {}, NewName: {}, IP: {}", oldName, newName, clientIp);

            // 5. 通知 WebServer 更新客户端名称
            try {
                String webServerUrl = String.format("http://127.0.0.1:10641/update-name?ip=%s&name=%s",
                    clientIp, newName.replace(" ", "%20"));

                String response = com.example.supervise.socketserver.utils.HttpUtil.sendGet(webServerUrl);

                logger.info("已通知 WebServer 更新客户端名称: {}", response);
            } catch (Exception e) {
                logger.error("通知 WebServer 更新客户端名称失败", e);
                // 不影响重命名的成功，只是记录日志
            }

            result.put("success", true);
            result.put("message", "客户端名称已从 " + oldName + " 修改为 " + newName);
            result.put("clientIp", clientIp);
            result.put("oldName", oldName);
            result.put("newName", newName);

        } catch (Exception e) {
            logger.error("重命名客户端失败: IP={}, NewName={}", clientIp, newName, e);
            result.put("success", false);
            result.put("message", "重命名失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 根据IP查找客户端
     */
    private Client findClientByIp(String clientIp) {
        if (Common.CLIENTS != null && Common.CLIENTS.getClients() != null) {
            logger.info("开始查找客户端 - 目标IP: {}, 当前客户端数量: {}",
                       clientIp, Common.CLIENTS.getClients().size());

            // 打印所有已注册的客户端信息
            for (Client client : Common.CLIENTS.getClients().values()) {
                logger.info("  已注册客户端 - Name: {}, IP: '{}'", client.getName(), client.getIp());

                if (clientIp != null && clientIp.equals(client.getIp())) {
                    logger.info("找到匹配的客户端 - Name: {}, IP: {}", client.getName(), client.getIp());
                    return client;
                }
            }

            logger.warn("未找到匹配的客户端 - 目标IP: '{}'", clientIp);

            // 尝试模糊匹配（防止有空格等问题）
            for (Client client : Common.CLIENTS.getClients().values()) {
                if (clientIp != null && clientIp.trim().equals(client.getIp().trim())) {
                    logger.info("通过trim找到匹配的客户端 - Name: {}, IP: '{}'", client.getName(), client.getIp());
                    return client;
                }
            }
        }
        return null;
    }
}
