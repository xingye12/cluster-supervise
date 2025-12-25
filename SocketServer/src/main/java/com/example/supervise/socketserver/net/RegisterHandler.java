package com.example.supervise.socketserver.net;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Client;
import com.example.supervise.common.data.Command;
import com.example.supervise.common.data.CommandType;
import com.example.supervise.common.data.Server;
import com.example.supervise.socketserver.service.ServerService;
import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.channel.*;
import org.jboss.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 注册处理器
 * 负责处理服务器上线、客户端注册等Netty消息，调用Service层处理业务逻辑
 */
@Component
public class RegisterHandler extends SimpleChannelHandler {

    private static final Logger logger = LoggerFactory.getLogger(RegisterHandler.class);

    @Autowired
    private ServerService serverService;

    @Override
    public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) {
        try {
            // 检查 MessageEvent 和消息是否为 null
            if (e == null || e.getMessage() == null) {
                logger.warn("收到空消息，跳过处理");
                return;
            }

            Object msg = e.getMessage();
            String jsonStr;

            // 处理不同类型的消息
            if (msg instanceof ChannelBuffer) {
                ChannelBuffer buffer = (ChannelBuffer) msg;
                if (!buffer.readable()) {
                    logger.warn("收到空的ChannelBuffer，跳过处理");
                    return;
                }
                jsonStr = buffer.toString(CharsetUtil.UTF_8);
            } else if (msg instanceof String) {
                jsonStr = (String) msg;
            } else {
                jsonStr = msg.toString();
            }

            // 检查解析后的字符串是否为空
            if (jsonStr == null || jsonStr.trim().isEmpty()) {
                logger.warn("解析后的消息字符串为空，跳过处理");
                return;
            }

            logger.info("收到原始消息: {}", jsonStr);

            // 解析 JSON 命令
            Command command = JSON.parseObject(jsonStr, Command.class);
            if (command == null) {
                logger.warn("命令解析失败，解析结果为 null");
                return;
            }

            logger.info("解析成功 - 命令类型: {}, 内容: {}", command.getType(), command.getContents());

            switch (command.getType()) {
                case CommandType.SERVER_ONLINE: {
                    handleServerOnline(ctx, command);
                    break;
                }
                case CommandType.CLIENT_REGIST: {
                    handleClientRegister(ctx, command);
                    break;
                }
                default: {
                    logger.warn("未知的命令类型：{}", command.getType());
                    break;
                }
            }
        } catch (Exception ex) {
            logger.error("处理命令失败 - MessageEvent: {}", e, ex);
        }
    }

    /**
     * 处理服务器上线
     */
    private void handleServerOnline(ChannelHandlerContext ctx, Command command) {
        try {
            String serverIp = command.getContents().get("ip");

            // 调用Service层处理服务器上线
            Server server = serverService.handleServerOnline(serverIp, ctx.getChannel());

            // 向服务器返回其ID信息
            ctx.getChannel().write(server.toString());

            logger.info("服务器上线处理完成 - ID: {}, IP: {}", server.getId(), serverIp);

        } catch (Exception ex) {
            logger.error("处理服务器上线失败", ex);
        }
    }

    /**
     * 处理客户端注册请求
     */
    private void handleClientRegister(ChannelHandlerContext ctx, Command command) {
        try {
            // 检查命令和内容是否为空
            if (command == null || command.getContents() == null) {
                logger.error("客户端注册失败：命令或内容为空");
                return;
            }

            // 从Command中提取客户端信息
            String clientJson = command.getContents().get("client");
            if (clientJson == null || clientJson.trim().isEmpty()) {
                logger.error("客户端注册失败：客户端信息为空");
                return;
            }

            logger.info("收到客户端注册请求，JSON: {}", clientJson);

            Client client = JSON.parseObject(clientJson, Client.class);
            if (client == null) {
                logger.error("客户端注册失败：解析客户端信息失败");
                return;
            }

            logger.info("解析客户端信息成功 - Name: {}, IP: {}", client.getName(), client.getIp());

            // 调用Service层处理客户端注册，分配服务器并保存Channel
            boolean hasServer = serverService.handleClientRegister(client, ctx.getChannel());

            if (!hasServer) {
                logger.warn("客户端注册失败：无可用服务器 - Name: {}", client.getName());
            } else {
                logger.info("客户端注册成功 - Name: {}, IP: {}", client.getName(), client.getIp());
            }

        } catch (Exception ex) {
            logger.error("处理客户端注册失败", ex);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
        logger.error("通道处理异常", e.getCause());
        e.getCause().printStackTrace();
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

