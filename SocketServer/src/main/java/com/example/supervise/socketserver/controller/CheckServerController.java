

package com.example.supervise.socketserver.controller;

import com.alibaba.fastjson.JSON;
import com.example.supervise.common.data.Server;
import com.example.supervise.socketserver.service.ServerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 服务器查询控制器
 * 负责处理HTTP请求，调用Service层查询服务器信息
 */
@RestController
@EnableAutoConfiguration
public class CheckServerController {

    @Autowired
    private ServerService serverService;

    /**
     * 获取所有服务器列表
     */
    @RequestMapping(value = "/servers", method = RequestMethod.GET)
    @ResponseBody
    public String getServerList() {
        List<Server> servers = serverService.getAllServers();
        return JSON.toJSONString(servers);
    }

    /**
     * 根据ID获取服务器状态
     */
    @RequestMapping(value = "/server", method = RequestMethod.GET)
    @ResponseBody
    public String getServerStatus(@RequestParam String id) {
        Server server = serverService.getServerById(id);
        if (server == null) {
            return "{}";
        } else {
            return server.toString();
        }
    }
}

