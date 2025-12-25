package com.example.supervise.server.net;

import com.example.supervise.server.service.WebSocketService;
import org.jboss.netty.bootstrap.ServerBootstrap;
import org.jboss.netty.channel.ChannelFactory;
import org.jboss.netty.channel.socket.nio.NioServerSocketChannelFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * WebSocket服务器：用于向前端推送实时监控数据
 */
@Component
public class WebSocketNettyServer {
    private static final Logger logger = LoggerFactory.getLogger(WebSocketNettyServer.class);

    @Autowired
    private WebSocketService webSocketService;

    // 独立端口（配置文件可覆盖，默认9092）
    @Value("${websocket.server.port:9092}")
    private int wsPort;

    private ChannelFactory factory;

    /**
     * Spring容器初始化后启动WebSocket服务器
     */
    @PostConstruct
    public void start() {
        logger.info("开始启动WebSocket服务器，端口：{}", wsPort);

        // 1. 创建NIO通道工厂（boss/worker线程池）
        factory = new NioServerSocketChannelFactory(
                Executors.newCachedThreadPool(), // boss线程：处理连接握手
                Executors.newCachedThreadPool()  // worker线程：处理IO读写
        );

        // 2. 配置服务器启动器
        ServerBootstrap bootstrap = new ServerBootstrap(factory);
        // 3. 绑定WebSocket流水线工厂
        bootstrap.setPipelineFactory(new WebSocketPipelineFactory());

        // 4. 配置TCP参数
        bootstrap.setOption("child.tcpNoDelay", true); // 禁用Nagle算法，降低延迟
        bootstrap.setOption("child.keepAlive", true);  // 开启TCP保活
        bootstrap.setOption("reuseAddress", true);     // 端口复用（重启时快速绑定）

        // 5. 绑定端口并启动
        bootstrap.bind(new InetSocketAddress(wsPort));
        logger.info("WebSocket服务器启动成功，监听端口：{}", wsPort);
    }

    /**
     * Spring容器销毁前关闭服务器
     */
    @PreDestroy
    public void stop() {
        logger.info("开始关闭WebSocket服务器，端口：{}", wsPort);
        if (factory != null) {
            factory.shutdown(); // 释放线程池、端口资源
        }
        logger.info("WebSocket服务器已关闭，端口：{}", wsPort);
    }
}
