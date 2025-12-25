package com.example.supervise.server.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * HTTP 工具类
 * 用于向 SocketServer 转发控制请求
 */
public class HttpUtil {

    private static final Logger logger = LoggerFactory.getLogger(HttpUtil.class);

    /**
     * 向 SocketServer 发送 POST 请求
     * @param url 请求URL
     * @param jsonBody JSON格式的请求体
     * @return 响应内容
     */
    public static String sendPost(String url, String jsonBody) {
        HttpURLConnection conn = null;
        try {
            URL requestUrl = new URL(url);
            conn = (HttpURLConnection) requestUrl.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

            // 发送请求体
            try (OutputStreamWriter writer = new OutputStreamWriter(conn.getOutputStream(), StandardCharsets.UTF_8)) {
                writer.write(jsonBody);
                writer.flush();
            }

            // 读取响应
            int responseCode = conn.getResponseCode();
            StringBuilder response = new StringBuilder();

            if (responseCode == HttpURLConnection.HTTP_OK) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
                logger.debug("HTTP 请求成功: {} -> {}", url, response.toString());
            } else {
                logger.warn("HTTP 请求失败: {} -> {}", url, responseCode);
                response.append("{\"error\":\"HTTP ").append(responseCode).append("\"}");
            }

            return response.toString();

        } catch (Exception e) {
            logger.error("HTTP 请求异常: {} -> {}", url, e.getMessage());
            return "{\"error\":\"" + e.getMessage() + "\"}";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 向 SocketServer 转发客户端控制请求
     * @param clientIp 客户端IP
     * @param action 控制动作（on/off）
     * @return 响应内容
     */
    public static String forwardClientControl(String clientIp, String action) {
        String socketServerUrl = String.format("http://%s:%d/client-control",
                com.example.supervise.server.data.Common.socketServerIp,
                com.example.supervise.server.data.Common.socketServerPort);

        String jsonBody = String.format("{\"clientIp\":\"%s\",\"action\":\"%s\"}", clientIp, action);

        logger.info("转发控制请求到 SocketServer: {} - IP: {}, Action: {}", socketServerUrl, clientIp, action);

        return sendPost(socketServerUrl, jsonBody);
    }

    /**
     * 向 SocketServer 转发客户端重命名请求
     * @param clientIp 客户端IP
     * @param newName 新的客户端名称
     * @return 响应内容
     */
    public static String forwardClientRename(String clientIp, String newName) {
        String socketServerUrl = String.format("http://%s:%d/client/rename",
                com.example.supervise.server.data.Common.socketServerIp,
                com.example.supervise.server.data.Common.socketServerPort);

        String jsonBody = String.format("{\"clientIp\":\"%s\",\"newName\":\"%s\"}", clientIp, newName);

        logger.info("转发重命名请求到 SocketServer: {} - IP: {}, NewName: {}", socketServerUrl, clientIp, newName);

        return sendPost(socketServerUrl, jsonBody);
    }
}
