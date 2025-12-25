package com.example.supervise.client.controller;

import com.alibaba.fastjson.JSON;
import com.example.supervise.client.MainClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

/**
 * 客户端上线控制器
 * 接收来自 SocketServer 的 HTTP 上线请求
 */
@org.springframework.stereotype.Controller
@RequestMapping("/client")
public class OnlineController {

    private static final Logger logger = LoggerFactory.getLogger(OnlineController.class);

    @Autowired
    private MainClient mainClient;

    /**
     * 接收上线请求
     * @param action 动作，应该是 "on"
     * @return 处理结果
     */
    @RequestMapping(value = "/online", method = RequestMethod.POST)
    @ResponseBody
    public String handleOnlineRequest(@RequestParam String action) {
        Map<String, Object> result = new HashMap<>();

        try {
            logger.info("收到上线请求：action={}", action);

            if (!"on".equals(action)) {
                result.put("success", false);
                result.put("message", "无效的动作参数，期望 'on'");
                return JSON.toJSONString(result);
            }

            // 调用 MainClient 的重新上线方法
            boolean success = mainClient.bringOnline();

            if (success) {
                result.put("success", true);
                result.put("message", "客户端正在上线...");
            } else {
                result.put("success", false);
                result.put("message", "客户端上线失败，可能已经在运行中");
            }

        } catch (Exception e) {
            logger.error("处理上线请求失败", e);
            result.put("success", false);
            result.put("message", "处理上线请求失败: " + e.getMessage());
        }

        return JSON.toJSONString(result);
    }
}
