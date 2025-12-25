

package com.example.supervise.server.data;

public class Common {
    public static final Clients clients = new Clients();

    public static RecordRepository recordRepository = null;

    // SocketServer 配置（用于转发控制请求）
    // 注意：这是 SocketServer 的 HTTP 端口，不是 Netty 端口
    public static String socketServerIp = "127.0.0.1";
    public static int socketServerPort = 10640;  // SocketServer 的 Spring Boot Web 端口
}
