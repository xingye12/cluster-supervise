package com.example.supervise.socketserver.controller;

import com.alibaba.fastjson.JSON;
import com.example.supervise.socketserver.service.ClientControlService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 客户端重命名控制器
 * 接收来自 WebServer 的重命名请求
 */
@Controller
@RequestMapping("/client")
public class ClientRenameController {

    private static final Logger logger = LoggerFactory.getLogger(ClientRenameController.class);

    @Autowired
    private ClientControlService clientControlService;

    /**
     * 重命名客户端
     * @param requestBody 请求体，包含 clientIp 和 newName
     * @return 重命名结果
     */
    @RequestMapping(value = "/rename", method = RequestMethod.POST)
    @ResponseBody
    public String renameClient(@RequestBody String requestBody) {
        try {
            logger.info("收到重命名请求: {}", requestBody);

            // 解析请求参数
            Map<String, String> params = JSON.parseObject(requestBody, Map.class);
            String clientIp = params.get("clientIp");
            String newName = params.get("newName");

            // 调用Service层进行重命名
            Map<String, Object> result = clientControlService.renameClient(clientIp, newName);

            return JSON.toJSONString(result);

        } catch (Exception e) {
            logger.error("处理重命名请求失败", e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("success", false);
            errorResult.put("message", "处理请求失败: " + e.getMessage());
            return JSON.toJSONString(errorResult);
        }
    }
}
