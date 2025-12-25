package com.example.supervise.socketserver.utils;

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
 * 用于向 Client 发送上线请求
 */
public class HttpUtil {

    private static final Logger logger = LoggerFactory.getLogger(HttpUtil.class);

    /**
     * 发送 GET 请求
     * @param urlString 请求URL
     * @return 响应内容
     */
    public static String sendGet(String urlString) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);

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
                logger.debug("GET 请求成功: {} -> {}", urlString, response.toString());
            } else {
                logger.warn("GET 请求失败: {} -> {}", urlString, responseCode);
                response.append("{\"error\":\"HTTP ").append(responseCode).append("\"}");
            }

            return response.toString();

        } catch (Exception e) {
            logger.error("GET 请求异常: {} -> {}", urlString, e.getMessage());
            return "{\"error\":\"" + e.getMessage() + "\"}";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 发送 POST 请求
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
                logger.debug("POST 请求成功: {} -> {}", url, response.toString());
            } else {
                logger.warn("POST 请求失败: {} -> {}", url, responseCode);
                response.append("{\"error\":\"HTTP ").append(responseCode).append("\"}");
            }

            return response.toString();

        } catch (Exception e) {
            logger.error("POST 请求异常: {} -> {}", url, e.getMessage());
            return "{\"error\":\"" + e.getMessage() + "\"}";
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 向 Client 发送上线请求
     * @param clientIp 客户端IP
     * @return 响应内容
     */
    public static String sendClientOnlineRequest(String clientIp) {
        // 默认使用端口 8081（Client 的 HTTP 服务端口）
        String clientUrl = String.format("http://%s:8081/client/online?action=on", clientIp);

        logger.info("发送上线请求到 Client: {} - IP: {}", clientUrl, clientIp);

        return sendPost(clientUrl, "");
    }
}
