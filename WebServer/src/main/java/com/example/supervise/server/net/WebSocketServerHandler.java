package com.example.supervise.server.net;

import com.example.supervise.server.service.WebSocketService;
import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.jboss.netty.channel.*;
import org.jboss.netty.handler.codec.http.*;
import org.jboss.netty.handler.codec.http.websocketx.*;
import org.jboss.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WebSocket处理器：处理前端握手、消息、断开事件
 * 调用WebSocketService管理WebSocket连接和消息推送
 */
@Component
public class WebSocketServerHandler extends SimpleChannelHandler {
    private static final Logger logger = LoggerFactory.getLogger(WebSocketServerHandler.class);
    private static final String WEBSOCKET_PATH = "/ws"; // WebSocket访问路径
    private WebSocketServerHandshaker handshaker;

    // 解析前端clientId的正则（假设前端连接时带?clientId=xxx）
    private static final Pattern CLIENT_ID_PATTERN = Pattern.compile("clientId=([^&]+)");

    @Autowired
    private WebSocketService webSocketService;

    /**
     * 处理HTTP请求（WebSocket握手阶段）/ WebSocket消息
     */
    @Override
    public void messageReceived(ChannelHandlerContext ctx, MessageEvent e) throws Exception {
        Object msg = e.getMessage();
        // 1. 处理WebSocket握手（HTTP请求）
        if (msg instanceof HttpRequest) {
            handleHttpRequest(ctx, (HttpRequest) msg, e.getChannel());
        }
        // 2. 处理WebSocket消息（前端发送的指令）
        else if (msg instanceof WebSocketFrame) {
            handleWebSocketFrame(ctx, (WebSocketFrame) msg, e.getChannel());
        }
    }

    /**
     * 处理HTTP握手请求，升级为WebSocket连接
     */
    private void handleHttpRequest(ChannelHandlerContext ctx, HttpRequest req, Channel channel) throws Exception {
        // 校验请求：非GET/非WebSocket升级请求，返回400
        if (!req.getMethod().equals(HttpMethod.GET) || !"websocket".equals(req.getHeader(HttpHeaders.Names.UPGRADE))) {
            sendHttpResponse(channel, req, new DefaultHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.BAD_REQUEST));
            return;
        }

        // 解析前端clientId（可选，用于单播）
        String clientId = null;
        String uri = req.getUri();
        if (uri.contains("?")) {
            Matcher matcher = CLIENT_ID_PATTERN.matcher(uri);
            if (matcher.find()) {
                clientId = matcher.group(1);
            }
        }

        // 执行WebSocket握手
        WebSocketServerHandshakerFactory factory = new WebSocketServerHandshakerFactory(
                "ws://" + req.getHeader(HttpHeaders.Names.HOST) + WEBSOCKET_PATH,
                null, false);
        handshaker = factory.newHandshaker(req);

        if (handshaker == null) {
            // 非静态调用：通过factory实例返回不支持的版本响应
            factory.sendUnsupportedWebSocketVersionResponse(channel);
        } else {
            handshaker.handshake(channel, req);
            // 握手成功：通过Service层管理连接
            webSocketService.addClient(clientId, channel);
            logger.info("前端客户端 [{}] WebSocket连接成功，当前在线数：{}",
                    clientId, webSocketService.getOnlineClientCount());
        }
    }

    /**
     * 处理前端发送的WebSocket消息（如心跳、指令）
     */
    private void handleWebSocketFrame(ChannelHandlerContext ctx, WebSocketFrame frame, Channel channel) {
        // 1. 关闭帧：前端主动断开
        if (frame instanceof CloseWebSocketFrame) {
            handshaker.close(channel, (CloseWebSocketFrame) frame);
            return;
        }
        // 2. 心跳帧：返回PONG（保持连接）
        if (frame instanceof PingWebSocketFrame) {
            channel.write(new PongWebSocketFrame(frame.getBinaryData()));
            return;
        }
        // 3. 文本帧：处理前端发送的指令（如订阅指定监控数据）
        if (frame instanceof TextWebSocketFrame) {
            String request = ((TextWebSocketFrame) frame).getText();
            logger.info("收到前端 [{}] 指令：{}", channel.getId(), request);
            // 示例：响应前端指令
            channel.write(new TextWebSocketFrame("已收到指令：" + request));
        }
        // 忽略二进制帧（前端一般用文本帧）
        else {
            logger.warn("不支持的WebSocket帧类型：{}", frame.getClass().getName());
        }
    }

    /**
     * 发送HTTP响应（握手失败时调用）
     */
    private void sendHttpResponse(Channel channel, HttpRequest req, HttpResponse res) {
        // 设置响应头（内容长度、编码）
        res.setHeader(HttpHeaders.Names.CONTENT_TYPE, "text/plain; charset=UTF-8");
        ChannelBuffer buffer = ChannelBuffers.copiedBuffer(res.getStatus().toString(), CharsetUtil.UTF_8);
        res.setContent(buffer);
        res.setHeader(HttpHeaders.Names.CONTENT_LENGTH, buffer.readableBytes());

        // 发送响应并关闭通道
        ChannelFuture future = channel.write(res);
        future.addListener(ChannelFutureListener.CLOSE);
    }

    /**
     * 连接关闭：通过Service层移除连接
     */
    @Override
    public void channelClosed(ChannelHandlerContext ctx, ChannelStateEvent e) throws Exception {
        Channel channel = e.getChannel();
        // 通过Service层移除连接
        webSocketService.removeClient(null, channel);
        logger.info("前端WebSocket连接关闭，当前在线数：{}", webSocketService.getOnlineClientCount());
        super.channelClosed(ctx, e);
    }

    /**
     * 异常处理：关闭连接+移除
     */
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, ExceptionEvent e) throws Exception {
        Channel channel = e.getChannel();
        logger.error("前端WebSocket连接异常", e.getCause());
        // 通过Service层移除连接
        webSocketService.removeClient(null, channel);
        channel.close();
    }

    // 以下为可选重写方法（保持默认实现即可）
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
