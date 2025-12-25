

package com.example.supervise.client;

import com.alibaba.fastjson.JSON;
import com.example.supervise.client.utils.Utils;
import com.example.supervise.common.data.*;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.InetAddress;
import java.net.Socket;
import java.util.HashMap;
import java.util.Timer;
import java.util.TimerTask;


@SpringBootApplication
@Component
//@EnableAutoConfiguration
public class MainClient implements CommandLineRunner {
    @Value("${overwatch.register.port:9090}")
    int    port;
    @Value("${overwatch.register.ip:127.0.0.1}")
    String ip;
    @Value("${overwatch.server.port:10666}")
    int    serverPort;

    private Client client = new Client();
    private volatile boolean running = false;  // 控制客户端运行状态，初始为 false
    private final Object lock = new Object();  // 用于同步的锁

    // 连接对象（需要提升为成员变量以便在 handleControlCommand 中访问）
    private Socket socketServerSocket;  // 与SocketServer的连接
    private BufferedReader socketServerReader;
    private BufferedWriter socketServerWriter;
    private Socket webServerSocket;  // 与WebServer的连接
    private BufferedWriter webServerWriter;
    private Timer reportTimer;  // 数据上报定时器
    private Thread controlListenerThread;  // 控制监听线程

    @Override
    public void run(String... args) throws Exception {
        Logger logger = LoggerFactory.getLogger(MainClient.class.getName());

        // 使用新生成的唯一IP地址（192.168.3.1 - 192.168.3.10）
        String clientIp = Utils.generateUniqueClientIp();

        client.setName(Utils.genRandomName());
        client.setIp(clientIp);
        client.setOnline(true);

        // 生成随机的模拟硬件数据（让不同客户端看起来不一样）
        generateSimulatedHardwareData(logger);

        logger.info("客户端启动 - 名称: {}, IP: {}", client.getName(), clientIp);
        logger.info("Register to :" + ip + ":" + port);

        // 首次初始化连接
        bringOnline();

        logger.info("客户端 HTTP 服务已启动，等待上线请求...");
        logger.info("应用主线程保持运行中...");

        // 保持主线程运行，确保 Spring Boot 应用不退出
        // 即使 Client offline，HTTP 服务也应该继续运行以接收上线请求
        while (true) {
            try {
                Thread.sleep(60000);  // 每分钟检查一次
                logger.debug("客户端运行状态 - running: {}, name: {}", running, client.getName());
            } catch (InterruptedException e) {
                logger.info("客户端主线程被中断");
                break;
            }
        }

        logger.info("客户端应用主线程退出");
    }

    /**
     * 生成随机的模拟硬件数据
     * 让在同一台机器上运行的多个客户端显示不同的硬件配置
     */
    private void generateSimulatedHardwareData(Logger logger) {
        java.util.Random random = new java.util.Random();

        // 随机 CPU 核心数：2, 4, 6, 8, 12, 16, 24, 32
        int[] cpuOptions = {2, 4, 6, 8, 12, 16, 24, 32};
        int simulatedCpus = cpuOptions[random.nextInt(cpuOptions.length)];
        client.setSimulatedCpus(simulatedCpus);

        // 随机总内存：4GB, 8GB, 16GB, 32GB, 64GB（转换为MB）
        long[] memoryOptions = {4096L, 8192L, 16384L, 32768L, 65536L};
        long simulatedTotalMemory = memoryOptions[random.nextInt(memoryOptions.length)];
        client.setSimulatedTotalMemory(simulatedTotalMemory);

        // 随机磁盘型号
        String[] diskModels = {
            "Samsung SSD 970 EVO Plus 1TB",
            "WD Black SN850 1TB NVMe",
            "Seagate Barracuda 2TB HDD",
            "Crucial MX500 500GB SSD",
            "Kingston KC2500 1TB NVMe",
            "Toshiba X300 4TB HDD",
            "Intel 660p 1TB NVMe",
            "ADATA XPG SX8200 1TB"
        };
        String simulatedDiskModel = diskModels[random.nextInt(diskModels.length)];
        client.setSimulatedDiskModel(simulatedDiskModel);

        // 随机磁盘大小：500GB, 1TB, 2TB
        long[] diskSizeOptions = {500L, 1000L, 2000L};
        long simulatedDiskSize = diskSizeOptions[random.nextInt(diskSizeOptions.length)];
        client.setSimulatedDiskSize(simulatedDiskSize);

        logger.info("生成模拟硬件数据 - CPU: {} 核, 内存: {} MB, 磁盘: {} ({} GB)",
                   simulatedCpus, simulatedTotalMemory, simulatedDiskModel, simulatedDiskSize);
    }

    /**
     * 处理来自SocketServer的控制命令
     */
    private void handleControlCommand(String commandJson, Logger logger) {
        try {
            Command command = JSON.parseObject(commandJson, Command.class);

            if (command.getType() == CommandType.CLIENT_CONTROL) {
                String action = command.getContents().get("action");
                logger.info("收到控制命令 - Action: {}", action);

                if ("off".equals(action)) {
                    if (running) {
                        logger.info("客户端正在下线...");
                        shutdownClient(logger);
                    } else {
                        logger.info("客户端已经下线");
                    }
                } else if ("on".equals(action)) {
                    if (!running) {
                        logger.info("客户端正在上线...");
                        bringOnline();
                    } else {
                        logger.info("客户端已经在线");
                    }
                }
            }
        } catch (Exception e) {
            logger.error("处理控制命令失败: {}", commandJson, e);
        }
    }

    /**
     * 让客户端上线（重新连接）
     * 注意：SocketServer 连接保持不断开，只重新连接 WebServer
     */
    public boolean bringOnline() {
        synchronized (lock) {
            if (running) {
                return false;  // 已经在运行中
            }

            Logger logger = LoggerFactory.getLogger(MainClient.class.getName());
            logger.info("正在让客户端 [{}] 上线...", client.getName());

            try {
                // 0. 检查是否已连接到 SocketServer，如果没有则先连接
                if (socketServerSocket == null || socketServerSocket.isClosed()) {
                    logger.info("SocketServer 连接不存在，正在建立连接...");
                    initializeSocketServerConnection(logger);
                    startControlListener(logger);
                }

                // 1. 连接到 WebServer（发送 CLIENT_ONLINE）
                initializeWebServerConnection(logger);

                // 2. 启动数据上报定时器
                startReportTimer(logger);

                running = true;
                logger.info("客户端 [{}] 上线成功", client.getName());
                return true;

            } catch (Exception e) {
                logger.error("客户端上线失败", e);
                return false;
            }
        }
    }

    /**
     * 初始化与 SocketServer 的连接
     */
    private void initializeSocketServerConnection(Logger logger) throws Exception {
        logger.info("连接到SocketServer: {}:{}", ip, port);
        socketServerSocket = new Socket(ip, port);
        socketServerReader = new BufferedReader(new InputStreamReader(socketServerSocket.getInputStream()));
        socketServerWriter = new BufferedWriter(new OutputStreamWriter(socketServerSocket.getOutputStream()));

        // 发送注册命令
        Command registCmd = new Command();
        registCmd.setType(CommandType.CLIENT_REGIST);
        HashMap<String, String> registCmdContents = new HashMap<>();
        registCmdContents.put("client", client.toString());
        registCmd.setContents(registCmdContents);

        socketServerWriter.write(registCmd.toString());
        socketServerWriter.flush();

        // 接收服务器信息
        String response = socketServerReader.readLine();
        Server server = JSON.parseObject(response, Server.class);
        logger.info("分配到服务器 - ID: {}, IP: {}", server.getId(), server.getIp());
    }

    /**
     * 初始化与 WebServer 的连接
     */
    private void initializeWebServerConnection(Logger logger) throws Exception {
        logger.info("连接到WebServer: {}:{}", "127.0.0.1", serverPort);
        webServerSocket = new Socket("127.0.0.1", serverPort);
        webServerWriter = new BufferedWriter(new OutputStreamWriter(webServerSocket.getOutputStream()));

        // 发送上线命令
        Command onlineCmd = new Command();
        onlineCmd.setType(CommandType.CLIENT_ONLINE);
        HashMap<String, String> onlineCmdContents = new HashMap<>();
        onlineCmdContents.put("client", client.toString());
        onlineCmd.setContents(onlineCmdContents);

        webServerWriter.write(onlineCmd.toString());
        webServerWriter.flush();
        logger.info("客户端 [{}] 已发送上线命令到WebServer", client.getName());
    }

    /**
     * 启动数据上报定时器
     */
    private void startReportTimer(Logger logger) {
        TimerTask timerTask = new TimerTask() {
            @Override
            public void run() {
                if (!running) {
                    return;  // 如果客户端已停止，不上报数据
                }

                Report report = new Report();
                report.setName(client.getName());

                // 使用模拟的硬件数据而不是真实数据
                report.setCpus(client.getSimulatedCpus());  // 使用模拟的 CPU 核心数
                report.setLoad(generateSimulatedLoad());    // 生成模拟的负载
                report.setOS(Utils.getOs());                // OS 可以用真实的
                report.setDiskStorage(generateSimulatedDiskStorage());  // 生成模拟的磁盘信息
                report.setMemory(generateSimulatedMemory());            // 生成模拟的内存信息
                report.setMemoryUsage(generateSimulatedMemoryUsage());  // 生成模拟的内存使用率
                report.setCpuUsage(generateSimulatedCpuUsage());        // 生成模拟的 CPU 使用率

                Command reportCmd = new Command();
                reportCmd.setType(CommandType.CLIENT_REPORT);
                HashMap<String, String> reportCmdContents = new HashMap<>();
                reportCmdContents.put("report", report.toString());
                reportCmd.setContents(reportCmdContents);

                try {
                    webServerWriter.write(reportCmd.toString());
                    webServerWriter.flush();
                } catch (IOException e) {
                    logger.error("客户端 [{}] 上报数据失败", client.getName(), e);
                }
            }
        };
        reportTimer = new Timer();
        reportTimer.schedule(timerTask, 0, 1000);
        logger.info("数据上报定时器已启动");
    }

    /**
     * 生成模拟的系统负载（0.0 - 5.0）
     */
    private double generateSimulatedLoad() {
        java.util.Random random = new java.util.Random();
        // 生成 0.0 到 CPU核心数之间的随机负载
        double maxLoad = client.getSimulatedCpus() * 0.8;  // 最大不超过80%的理论最大值
        return Math.round(random.nextDouble() * maxLoad * 10) / 10.0;  // 保留1位小数
    }

    /**
     * 生成模拟的磁盘信息字符串
     */
    private String generateSimulatedDiskStorage() {
        java.util.Random random = new java.util.Random();

        long diskSize = client.getSimulatedDiskSize();
        String diskModel = client.getSimulatedDiskModel();

        // 随机生成已使用空间（30%-80%）
        int usedPercent = 30 + random.nextInt(51);
        long usedGB = (diskSize * usedPercent) / 100;
        long freeGB = diskSize - usedGB;

        return String.format("\\\\.\\PHYSICALDRIVE0 型号: %s 大小: %d GB\\nC:\\ 总: %d GB, 剩余: %d GB",
                           diskModel, diskSize, diskSize, freeGB);
    }

    /**
     * 生成模拟的内存信息字符串
     */
    private String generateSimulatedMemory() {
        long totalMemoryMB = client.getSimulatedTotalMemory();
        return String.format("总物理内存: %d MB", totalMemoryMB);
    }

    /**
     * 生成模拟的内存使用率
     */
    private String generateSimulatedMemoryUsage() {
        java.util.Random random = new java.util.Random();
        long totalMemoryMB = client.getSimulatedTotalMemory();

        // 随机生成已使用内存（40%-90%）
        int usedPercent = 40 + random.nextInt(51);
        long usedMB = (totalMemoryMB * usedPercent) / 100;
        long freeMB = totalMemoryMB - usedMB;

        return String.format("%d/%dMB (%.1f%%)", usedMB, totalMemoryMB, (usedPercent * 1.0));
    }

    /**
     * 生成模拟的CPU使用率
     */
    private String generateSimulatedCpuUsage() {
        java.util.Random random = new java.util.Random();
        // 生成 5% - 80% 的随机CPU使用率
        int usage = 5 + random.nextInt(76);
        return String.format("%.1f%%", usage * 1.0);
    }

    /**
     * 启动控制命令监听线程
     */
    private void startControlListener(Logger logger) {
        controlListenerThread = new Thread(() -> {
            try {
                String line;
                while ((line = socketServerReader.readLine()) != null) {
                    logger.info("收到来自SocketServer的消息: {}", line);
                    handleControlCommand(line, logger);
                }
            } catch (IOException e) {
                if (running) {
                    logger.error("监听SocketServer控制命令失败", e);
                }
            }
        });
        controlListenerThread.setDaemon(true);
        controlListenerThread.start();
        logger.info("控制命令监听线程已启动");
    }

    /**
     * 关闭客户端，清理所有资源
     * 注意：不断开与 SocketServer 的连接，保持控制通道可用
     */
    private void shutdownClient(Logger logger) {
        running = false;

        try {
            // 1. 停止数据上报定时器
            if (reportTimer != null) {
                reportTimer.cancel();
                reportTimer = null;
                logger.info("定时器已停止");
            }

            // 2. 发送下线命令到WebServer
            if (webServerWriter != null) {
                Command offlineCmd = new Command();
                offlineCmd.setType(CommandType.CLIENT_OFFLINE);
                HashMap<String, String> offlineCmdContents = new HashMap<>();
                offlineCmdContents.put("client", client.toString());
                offlineCmd.setContents(offlineCmdContents);

                try {
                    webServerWriter.write(offlineCmd.toString());
                    webServerWriter.flush();
                    logger.info("已发送下线命令到WebServer");
                } catch (IOException e) {
                    logger.error("发送下线命令到WebServer失败", e);
                }

                // 3. 关闭与WebServer的连接
                try {
                    webServerWriter.close();
                    webServerWriter = null;
                } catch (IOException e) {
                    logger.error("关闭WebServer写入流失败", e);
                }
            }

            if (webServerSocket != null) {
                try {
                    webServerSocket.close();
                    webServerSocket = null;
                    logger.info("与WebServer的连接已关闭");
                } catch (IOException e) {
                    logger.error("关闭WebServer连接失败", e);
                }
            }

            // 注意：不断开与 SocketServer 的连接，保持控制通道可用
            logger.info("客户端 [{}] 已下线，但保持与 SocketServer 的连接以接收上线命令", client.getName());

        } catch (Exception e) {
            logger.error("下线过程中发生错误", e);
        }
    }

    public static void main(String[] args) {
        SpringApplication.run(MainClient.class);
    }
}
