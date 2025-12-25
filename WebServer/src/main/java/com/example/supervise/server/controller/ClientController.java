/*******************************************************************************
 * Copyright © 2016 TangDongxin
 *
 * Permission is hereby granted, free of charge, to any person obtaining
 * a copy of this software and associated documentation files (the "Software"),
 * to deal in the Software without restriction, including without limitation
 * the rights to use, copy, modify, merge, publish, distribute, sublicense,
 * and/or sell copies of the Software, and to permit persons to whom the
 * Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included
 * in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES
 * OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
 * TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE
 * OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 *
 ******************************************************************************/

package com.example.supervise.server.controller;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Client;
import com.example.supervise.server.data.Record;
import com.example.supervise.server.service.ClientService;
import com.example.supervise.server.utils.HttpUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 客户端管理控制器
 * 负责处理HTTP请求，调用Service层处理业务逻辑
 */
@Controller
@EnableAutoConfiguration
public class ClientController {

    private static final Logger logger = LoggerFactory.getLogger(ClientController.class);

    @Autowired
    private ClientService clientService;

    /**
     * 获取所有客户端列表
     */
    @RequestMapping(value = "/clients")
    @ResponseBody
    public String getClientList() {
        List<Client> clients = clientService.getAllClients();
        return JSON.toJSONString(clients);
    }

    /**
     * 获取指定客户端的监控记录
     */
    @RequestMapping(value = "/client", method = RequestMethod.GET)
    @ResponseBody
    public String getClientRecords(@RequestParam(name = "name") String name,
                                   @RequestParam(name = "start") long start,
                                   @RequestParam(name = "end") long end) {
        List<Record> records = clientService.getClientRecords(name, start, end);
        return JSON.toJSONString(records);
    }

    /**
     * 删除指定客户端
     */
    @RequestMapping(value = "/delclient", method = RequestMethod.GET)
    @ResponseBody
    public String deleteClient(@RequestParam(name = "name") String name) {
        clientService.deleteClient(name);
        return "{}";
    }

    /**
     * 获取所有离线客户端（告警列表）
     */
    @RequestMapping(value = "/alert", method = RequestMethod.GET)
    @ResponseBody
    public String alert() {
        List<Client> offlineClients = clientService.getOfflineClients();
        return JSON.toJSONString(offlineClients);
    }

    /**
     * 控制客户端启动/关闭
     * 前端传入参数：ip（客户端IP），action（on/off）
     * WebServer将请求转发给SocketServer，由SocketServer控制Client
     *
     * @param ip 客户端IP地址（如：192.168.3.1）
     * @param action 控制动作：on=启动，off=关闭
     * @return 操作结果
     */
    @RequestMapping(value = "/control", method = RequestMethod.POST)
    @ResponseBody
    public String controlClient(@RequestParam String ip, @RequestParam String action) {
        // 验证参数
        if (ip == null || ip.isEmpty()) {
            return buildErrorResponse("客户端IP不能为空");
        }

        if (!action.equals("on") && !action.equals("off")) {
            return buildErrorResponse("动作参数必须是 on 或 off");
        }

        // 通过HttpUtil转发请求到SocketServer
        String response = HttpUtil.forwardClientControl(ip, action);

        // 记录日志
        logger.info("转发控制请求到SocketServer: IP={}, Action={}, Response={}",
                    ip, action, response);

        return response;
    }

    /**
     * GET 方式的控制接口（方便浏览器测试）
     */
    @RequestMapping(value = "/control", method = RequestMethod.GET)
    @ResponseBody
    public String controlClientGet(@RequestParam String ip, @RequestParam String action) {
        return controlClient(ip, action);
    }

    /**
     * 重命名客户端
     * @param ip 客户端IP
     * @param name 新的客户端名称
     * @return 重命名结果
     */
    @RequestMapping(value = "/rename", method = RequestMethod.POST)
    @ResponseBody
    public String renameClient(@RequestParam String ip, @RequestParam String name) {
        // 验证参数
        if (ip == null || ip.isEmpty()) {
            return buildErrorResponse("客户端IP不能为空");
        }

        if (name == null || name.trim().isEmpty()) {
            return buildErrorResponse("新名称不能为空");
        }

        // 通过HttpUtil转发请求到SocketServer
        String response = HttpUtil.forwardClientRename(ip, name);

        // 记录日志
        logger.info("转发重命名请求到SocketServer: IP={}, NewName={}, Response={}",
                    ip, name, response);

        return response;
    }

    /**
     * GET 方式的重命名接口（方便浏览器测试）
     */
    @RequestMapping(value = "/rename", method = RequestMethod.GET)
    @ResponseBody
    public String renameClientGet(@RequestParam String ip, @RequestParam String name) {
        return renameClient(ip, name);
    }

    /**
     * 接收来自 SocketServer 的客户端名称更新通知
     * @param ip 客户端IP
     * @param name 新名称
     * @return 更新结果
     */
    @RequestMapping(value = "/update-name", method = RequestMethod.GET)
    @ResponseBody
    public String updateClientName(@RequestParam String ip, @RequestParam String name) {
        try {
            logger.info("收到客户端名称更新通知: IP={}, NewName={}", ip, name);

            // 调用 Service 层更新客户端名称
            boolean success = clientService.updateClientName(ip, name);

            Map<String, Object> result = new HashMap<>();
            if (success) {
                result.put("success", true);
                result.put("message", "客户端名称已更新");
            } else {
                result.put("success", false);
                result.put("message", "更新客户端名称失败");
            }

            return JSON.toJSONString(result);

        } catch (Exception e) {
            logger.error("处理客户端名称更新通知失败", e);
            return buildErrorResponse("处理请求失败: " + e.getMessage());
        }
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
