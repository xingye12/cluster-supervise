package com.example.supervise.socketserver.service;

import com.example.supervise.common.data.Client;
import com.example.supervise.socketserver.data.Common;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 客户端管理服务层（SocketServer模块）
 * 负责客户端相关的业务逻辑处理
 */
@Service
public class ClientService {

    /**
     * 获取所有客户端列表
     */
    public List<Client> getAllClients() {
        return new ArrayList<>(Common.CLIENTS.getClients().values());
    }

    /**
     * 根据ID获取客户端信息
     */
    public Client getClientById(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        return Common.CLIENTS.getClients().get(id);
    }
}
