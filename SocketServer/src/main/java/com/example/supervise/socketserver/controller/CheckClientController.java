

package com.example.supervise.socketserver.controller;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Client;
import com.example.supervise.socketserver.data.Common;
import com.example.supervise.socketserver.service.ClientService;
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
 * 客户端查询控制器
 * 负责处理HTTP请求，调用Service层查询客户端信息
 */
@Controller
@EnableAutoConfiguration
public class CheckClientController {

    private static final Logger logger = LoggerFactory.getLogger(CheckClientController.class);

    @Autowired
    private ClientService clientService;

    /**
     * 获取所有客户端列表
     */
    @RequestMapping(value = "/clients", method = RequestMethod.GET)
    @ResponseBody
    public String getClientList() {
        List<Client> clients = clientService.getAllClients();
        logger.info("获取客户端列表: 共 {} 个客户端", clients.size());
        for (Client client : clients) {
            logger.info("  - Name: {}, IP: {}", client.getName(), client.getIp());
        }
        return JSON.toJSONString(clients);
    }

    /**
     * 根据ID获取客户端状态
     */
    @RequestMapping(value = "/client", method = RequestMethod.GET)
    @ResponseBody
    public String getClientStatus(@RequestParam String id) {
        Client client = clientService.getClientById(id);
        if (client == null) {
            logger.warn("未找到客户端: ID={}", id);
            return "{}";
        } else {
            logger.info("查询客户端: ID={}, Name={}, IP={}", id, client.getName(), client.getIp());
            return client.toString();
        }
    }

    /**
     * 获取系统状态（调试用）
     * 显示所有注册的服务器和客户端
     */
    @RequestMapping(value = "/status", method = RequestMethod.GET)
    @ResponseBody
    public String getSystemStatus() {
        Map<String, Object> status = new HashMap<>();

        // 服务器列表
        status.put("servers", Common.SERVERS.getServers());
        logger.info("当前注册的服务器数量: {}", Common.SERVERS.getServers().size());

        // 客户端列表
        List<Client> clients = clientService.getAllClients();
        status.put("clients", clients);
        logger.info("当前注册的客户端数量: {}", clients.size());
        for (Client client : clients) {
            logger.info("  - Name: {}, IP: {}, Online: {}", client.getName(), client.getIp(), client.isOnline());
        }

        return JSON.toJSONString(status);
    }
}

