package com.example.supervise.server.net;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Client;
import com.example.supervise.common.data.Command;
import com.example.supervise.common.data.CommandType;
import com.example.supervise.common.data.Report;
import com.example.supervise.server.service.ClientService;
import org.jboss.netty.channel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 客户端上报数据处理器
 * 负责处理客户端上线、数据上报等Netty消息，调用Service层处理业务逻辑
 */
@Component
public class ReportHandler extends SimpleChannelHandler {

    private static final Logger logger = LoggerFactory.getLogger(ReportHandler.class);

    @Autowired
    private ClientService clientService;

    @Override
    public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) {
        Command command = JSON.parseObject(e.getMessage().toString(), Command.class);
        logger.info("收到命令：{}", command);

        switch (command.getType()) {
            case CommandType.CLIENT_ONLINE: {
                handleClientOnline(ctx, command);
                break;
            }
            case CommandType.CLIENT_REPORT: {
                handleClientReport(ctx, command);
                break;
            }
            case CommandType.CLIENT_OFFLINE: {
                handleClientOffline(ctx, command);
                break;
            }
            default: {
                logger.warn("未知的命令类型：{}", command.getType());
                break;
            }
        }
    }

    /**
     * 处理客户端上线
     */
    private void handleClientOnline(ChannelHandlerContext ctx, Command command) {
        try {
            // 1. 解析客户端基础信息
            Client client = JSON.parseObject(command.getContents().get("client"), Client.class);

            // 2. 从通道中获取客户端的网络连接IP（仅作备用）
            String networkIp = getClientIp(ctx);

            // 3. 调用Service层处理客户端上线逻辑
            // 注意：Service层会优先使用客户端自己设置的IP（192.168.3.xxx）
            // 只有当客户端没有设置IP时，才使用网络IP
            clientService.handleClientOnline(client, networkIp);

            // 4. 绑定客户端到通道上下文
            ctx.setAttachment(client);

            // 5. 保存客户端Channel映射（用于后续控制）
            // 需要从Spring容器获取ClientChannelManager
            try {
                com.example.supervise.server.net.ClientChannelManager channelManager =
                    com.example.supervise.server.utils.SpringContextUtils.getBean(com.example.supervise.server.net.ClientChannelManager.class);
                if (channelManager != null) {
                    channelManager.addClientChannel(client.getName(), ctx.getChannel());
                }
            } catch (Exception ex) {
                logger.warn("保存客户端Channel失败: {}", ex.getMessage());
            }

        } catch (Exception ex) {
            logger.error("处理客户端上线失败", ex);
        }
    }

    /**
     * 处理客户端上报数据
     */
    private void handleClientReport(ChannelHandlerContext ctx, Command command) {
        try {
            // 1. 从上下文获取已注册的客户端
            Client client = (Client) ctx.getAttachment();
            if (client == null) {
                logger.warn("未注册的客户端上报数据，关闭连接");
//                e.getChannel().close();
                return;
            }

            // 2. 解析上报数据
            Report report = JSON.parseObject(command.getContents().get("report"), Report.class);

            // 3. 调用Service层保存数据
            clientService.saveClientReport(report);

            logger.debug("客户端 [{}] 上报数据已保存", report.getName());

        } catch (Exception ex) {
            logger.error("处理客户端上报数据失败", ex);
        }
    }

    /**
     * 处理客户端下线
     */
    private void handleClientOffline(ChannelHandlerContext ctx, Command command) {
        try {
            // 1. 解析客户端基础信息
            Client client = JSON.parseObject(command.getContents().get("client"), Client.class);

            logger.info("收到客户端下线通知：Name={}, IP={}", client.getName(), client.getIp());

            // 2. 调用Service层处理客户端下线逻辑
            clientService.handleClientOffline(client);

            // 3. 关闭连接（channelClosed会作为双重保险被触发）
            ctx.getChannel().close();

        } catch (Exception ex) {
            logger.error("处理客户端下线失败", ex);
        }
    }

    /**
     * 从通道上下文获取客户端的真实IP
     */
    private String getClientIp(ChannelHandlerContext ctx) {
        // 获取通道的远程地址（格式：/192.168.1.100:56789）
        String remoteAddress = ctx.getChannel().getRemoteAddress().toString();
        // 截取IP部分（去掉前缀/和端口）
        if (remoteAddress.contains("/")) {
            remoteAddress = remoteAddress.substring(remoteAddress.indexOf("/") + 1);
        }
        if (remoteAddress.contains(":")) {
            remoteAddress = remoteAddress.substring(0, remoteAddress.indexOf(":"));
        }
        return remoteAddress;
    }

    @Override
    public void channelClosed(ChannelHandlerContext ctx, ChannelStateEvent e) throws Exception {
        try {
            Client client = (Client) ctx.getAttachment();
            if (client != null) {
                // 调用Service层处理客户端下线
                clientService.handleClientOffline(client);
            }
        } finally {
            super.channelClosed(ctx, e);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
        logger.error("通道处理异常", e.getCause());
        // 关闭异常通道
        ctx.getChannel().close();
    }

    @Override
    public void writeRequested(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
        super.writeRequested(ctx, e);
    }

    @Override
    public void handleUpstream(ChannelHandlerContext ctx, ChannelEvent e) throws Exception {
        super.handleUpstream(ctx, e);
    }

    @Override
    public void handleDownstream(ChannelHandlerContext ctx, ChannelEvent e) throws Exception {
        super.handleDownstream(ctx, e);
    }

    @Override
    public void channelConnected(ChannelHandlerContext ctx, ChannelStateEvent e) throws Exception {
        super.channelConnected(ctx, e);
    }
}
