package com.example.supervise.socketserver.controller;

import com.alibaba.fastjson.JSON;
import com.example.supervise.socketserver.service.ClientControlService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 客户端控制控制器
 * 接收WebServer转发的控制请求，调用Service层向客户端发送控制命令
 */
@Controller
@EnableAutoConfiguration
public class ClientControlController {

    private static final Logger logger = LoggerFactory.getLogger(ClientControlController.class);

    @Autowired
    private ClientControlService clientControlService;

    /**
     * 接收WebServer转发的客户端控制请求
     *
     * @param requestBody 请求体（JSON格式）：{"clientIp":"192.168.3.1","action":"on"}
     * @return 控制结果
     */
    @RequestMapping(value = "/client-control", method = RequestMethod.POST)
    @ResponseBody
    public String controlClient(@RequestBody String requestBody) {
        try {
            logger.info("收到WebServer转发的控制请求 - 原始请求体: '{}'", requestBody);

            // 解析请求参数
            Map<String, String> params = JSON.parseObject(requestBody, Map.class);
            String clientIp = params.get("clientIp");
            String action = params.get("action");

            logger.info("解析后的参数 - clientIp: '{}', action: '{}'", clientIp, action);

            // 验证参数
            if (clientIp == null || clientIp.isEmpty()) {
                logger.error("客户端IP为空");
                return buildErrorResponse("客户端IP不能为空");
            }

            if (action == null || (!action.equals("on") && !action.equals("off"))) {
                logger.error("动作参数无效: {}", action);
                return buildErrorResponse("动作参数必须是 on 或 off");
            }

            // 调用Service层进行控制
            Map<String, Object> result = clientControlService.controlClientByIp(clientIp, action);

            logger.info("控制结果: {}", JSON.toJSONString(result));

            return JSON.toJSONString(result);

        } catch (Exception e) {
            logger.error("处理请求失败", e);
            return buildErrorResponse("处理请求失败: " + e.getMessage());
        }
    }

    /**
     * GET方式（方便测试）
     */
    @RequestMapping(value = "/client-control", method = RequestMethod.GET)
    @ResponseBody
    public String controlClientGet(@RequestParam String clientIp, @RequestParam String action) {
        Map<String, Object> result = clientControlService.controlClientByIp(clientIp, action);
        return JSON.toJSONString(result);
    }

    /**
     * 构建错误响应
     */
    private String buildErrorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("message", message);
        return JSON.toJSONString(error);
    }
}
