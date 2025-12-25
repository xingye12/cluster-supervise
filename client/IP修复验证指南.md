# 客户端 IP 修复验证指南

## 问题原因

**根本原因**：WebServer 的 `ReportHandler` 从网络连接中获取真实 IP（127.0.0.1），并覆盖了客户端自己设置的模拟 IP（192.168.3.xxx）。

**修复方案**：修改 `ClientService.handleClientOnline()` 方法，优先保留客户端自己设置的 IP，只有当客户端没有设置 IP 时才使用网络获取的真实 IP。

---

## 已修改的文件

1. **`WebServer/.../service/ClientService.java`** (第 71-87 行)
   ```java
   // 保留客户端自己设置的IP（192.168.3.xxx）
   if (client.getIp() == null || client.getIp().isEmpty()) {
       client.setIp(clientIp);
   }
   ```

2. **`WebServer/.../net/ReportHandler.java`** (第 51-70 行)
   ```java
   // 从通道中获取客户端的网络连接IP（仅作备用）
   String networkIp = getClientIp(ctx);
   // Service层会优先使用客户端自己设置的IP
   clientService.handleClientOnline(client, networkIp);
   ```

---

## 验证步骤

### 第1步：停止所有正在运行的服务器

关闭所有正在运行的：
- SocketServer 终端
- WebServer 终端
- Client 终端

### 第2步：重新启动服务器

**终端1：启动 SocketServer**
```bash
cd SocketServer
mvn spring-boot:run
```

等待看到：
```
Started SocketServerApplication in X.XXX seconds
```

**终端2：启动 WebServer**
```bash
cd WebServer
mvn spring-boot:run
```

等待看到：
```
Started MainServer in X.XXX seconds
```

### 第3步：启动客户端（单个或多个）

**方法A：启动单个客户端（快速测试）**

```bash
# 终端3
cd client
mvn spring-boot:run
```

观察日志输出：
```
客户端启动 - 名称: ABC12345, IP: 192.168.3.1
客户端 [ABC12345] 上线成功，开始上报监控数据...
```

**方法B：启动多个客户端（完整测试）**

```bash
cd client\scripts
start-clients.bat
```

输入要启动的客户端数量，如：`3`

### 第4步：验证 IP 地址

#### 方法1：通过浏览器查看

访问（注意您的 WebServer 端口可能是 10641）：
```
http://localhost:10641/clients
```

**预期结果：**
```json
[
  {
    "name": "ABC12345",
    "ip": "192.168.3.1",
    "online": true
  },
  {
    "name": "XYZ67890",
    "ip": "192.168.3.2",
    "online": true
  },
  {
    "name": "DEF13579",
    "ip": "192.168.3.3",
    "online": true
  }
]
```

#### 方法2：使用 curl 命令

```bash
curl http://localhost:10641/clients
```

#### 方法3：查看 WebServer 日志

WebServer 终端应该显示：
```
客户端 [ABC12345] 上线! IP: 192.168.3.1
已向前端推送客户端上线消息
客户端 [XYZ67890] 上线! IP: 192.168.3.2
已向前端推送客户端上线消息
```

---

## 成功标志

✅ **看到以下任何一个都表示修复成功：**

1. **浏览器访问** `/clients` 返回的 IP 是 `192.168.3.1`、`192.168.3.2` 等
2. **WebServer 日志** 显示 `客户端 [XXX] 上线! IP: 192.168.3.x`
3. **客户端日志** 显示 `客户端启动 - 名称: XXX, IP: 192.168.3.x`

❌ **如果仍然看到 127.0.0.1：**

1. **确认服务器已重启**（使用新编译的代码）
2. **确认客户端已重启**（使用新编译的代码）
3. **检查日志输出**，查看 IP 设置信息

---

## 完整测试流程示例

```bash
# 1. 启动 SocketServer
cd SocketServer
mvn spring-boot:run
# 等待启动完成...

# 2. 启动 WebServer（新终端）
cd WebServer
mvn spring-boot:run
# 等待启动完成，查看端口（可能是 10641）

# 3. 启动客户端1（新终端）
cd client
mvn spring-boot:run
# 观察日志：客户端启动 - 名称: ABC12345, IP: 192.168.3.1

# 4. 立即验证
curl http://localhost:10641/clients
# 应该看到 "ip": "192.168.3.1"
```

---

## 常见问题排查

### Q1: 编译成功但 IP 还是 127.0.0.1？

**A:** 需要重启服务器！
1. 停止所有运行中的进程
2. 重新启动 SocketServer
3. 重新启动 WebServer
4. 重新启动 Client

### Q2: 端口不是 10641？

**A:** 查看 WebServer 启动日志，找到实际端口号：
```
Tomcat initialized with port(s): 8080 (http)
```
或
```
Tomcat initialized with port(s): 10641 (http)
```

### Q3: 客户端日志显示 IP 是 192.168.3.1，但 API 返回还是 127.0.0.1？

**A:** 这说明 WebServer 没有重启，还在使用旧代码。必须重启 WebServer！

---

## 技术细节

### IP 设置流程

**修复前：**
```
客户端设置 IP = 192.168.3.1
  ↓
发送到 WebServer
  ↓
ReportHandler 获取网络 IP = 127.0.0.1
  ↓
ClientService 覆盖 IP = 127.0.0.1  ❌ 错误
  ↓
保存到数据库 = 127.0.0.1
```

**修复后：**
```
客户端设置 IP = 192.168.3.1
  ↓
发送到 WebServer
  ↓
ReportHandler 获取网络 IP = 127.0.0.1（备用）
  ↓
ClientService 检查客户端已有 IP
  ↓
保留客户端 IP = 192.168.3.1  ✅ 正确
  ↓
保存到数据库 = 192.168.3.1
```

### 代码对比

**修复前：**
```java
public void handleClientOnline(Client client, String clientIp) {
    client.setIp(clientIp);  // 直接覆盖
    // ...
}
```

**修复后：**
```java
public void handleClientOnline(Client client, String clientIp) {
    // 保留客户端自己设置的IP
    if (client.getIp() == null || client.getIp().isEmpty()) {
        client.setIp(clientIp);  // 只在没有IP时才设置
    }
    // ...
}
```

---

## 总结

✅ **问题已修复！**
- WebServer 现在会保留客户端自己设置的 IP（192.168.3.xxx）
- 不再被网络获取的真实 IP（127.0.0.1）覆盖
- 多个客户端可以获得不同的 IP 地址

✅ **下一步：**
- 重启所有服务器和客户端
- 访问 `/clients` 接口验证 IP 地址
- 确认每个客户端显示不同的 192.168.3.x IP

如果还有问题，请查看服务器日志中的 IP 信息进行排查！
