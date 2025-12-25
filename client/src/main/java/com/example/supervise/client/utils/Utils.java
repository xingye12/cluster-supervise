
package com.example.supervise.client.utils;

import oshi.SystemInfo;
import oshi.hardware.*;
import oshi.software.os.OSFileStore;

import java.io.*;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;


public class Utils {
    private static final SystemInfo SI = new SystemInfo();
    private static final DecimalFormat DF = new DecimalFormat("#.##");

    // 客户端IP计数器，用于生成唯一的192.168.3.xxx地址
    private static final AtomicInteger clientIpCounter = new AtomicInteger(0);
    private static final int MAX_CLIENTS = 10; // 最多10个客户端
    private static final String IP_PREFIX = "192.168.3.";

    // IP分配状态文件路径（用于多JVM进程间协调）
    private static final String IP_STATE_FILE = ".client_ip_state";

    /**
     * 生成唯一的客户端IP地址（192.168.3.1 - 192.168.3.10）
     * 使用文件锁机制确保多个JVM进程之间的IP唯一性
     * @return 唯一的IP地址字符串
     */
    public static String generateUniqueClientIp() {
        File lockFile = new File(IP_STATE_FILE + ".lock");
        File stateFile = new File(IP_STATE_FILE);
        RandomAccessFile raf = null;
        java.nio.channels.FileLock lock = null;

        try {
            // 1. 获取文件锁（确保多进程安全）
            lockFile.createNewFile();
            raf = new RandomAccessFile(lockFile, "rw");
            lock = raf.getChannel().tryLock();

            if (lock == null) {
                // 无法获取锁，等待并重试
                Thread.sleep(50);
                return generateUniqueClientIp();  // 递归重试
            }

            // 2. 读取当前计数器值
            int currentCounter = 0;
            if (stateFile.exists()) {
                try {
                    String content = new String(Files.readAllBytes(Paths.get(IP_STATE_FILE)), StandardCharsets.UTF_8);
                    currentCounter = Integer.parseInt(content.trim());
                } catch (Exception e) {
                    currentCounter = 0;
                }
            }

            // 3. 分配新的IP序号
            if (currentCounter >= MAX_CLIENTS) {
                currentCounter = 0;  // 循环使用
            }

            int assignedCounter = currentCounter;
            currentCounter++;  // 为下一个客户端递增

            // 4. 更新状态文件
            Files.write(Paths.get(IP_STATE_FILE),
                       String.valueOf(currentCounter).getBytes(StandardCharsets.UTF_8),
                       StandardOpenOption.CREATE,
                       StandardOpenOption.TRUNCATE_EXISTING);

            // 5. 生成IP
            int ipSuffix = assignedCounter + 1;
            String ip = IP_PREFIX + ipSuffix;

            System.out.println("=== IP分配 === 客户端序号: " + (assignedCounter + 1) + ", 分配IP: " + ip + " ===");

            return ip;

        } catch (Exception e) {
            // 如果文件操作失败，回退到内存计数器
            int counter = clientIpCounter.getAndIncrement();
            if (counter >= MAX_CLIENTS) {
                counter = counter % MAX_CLIENTS;
            }
            int ipSuffix = counter + 1;
            return IP_PREFIX + ipSuffix;
        } finally {
            // 6. 释放锁
            try {
                if (lock != null) {
                    lock.release();
                }
                if (raf != null) {
                    raf.close();
                }
            } catch (Exception e) {
                // 忽略关闭异常
            }
        }
    }

    /**
     * 重置IP计数器和状态文件（用于测试或重新开始）
     */
    public static synchronized void resetIpCounter() {
        clientIpCounter.set(0);
        try {
            Files.deleteIfExists(Paths.get(IP_STATE_FILE));
        } catch (IOException e) {
            // 忽略删除失败
        }
    }

    /**
     * 获取当前已分配的IP数量
     */
    public static int getAssignedIpCount() {
        try {
            File stateFile = new File(IP_STATE_FILE);
            if (stateFile.exists()) {
                String content = new String(Files.readAllBytes(Paths.get(IP_STATE_FILE)), StandardCharsets.UTF_8);
                int counter = Integer.parseInt(content.trim());
                return Math.min(counter, MAX_CLIENTS);
            }
        } catch (Exception e) {
            // 忽略错误
        }
        return Math.min(clientIpCounter.get(), MAX_CLIENTS);
    }

    public static String genRandomName() {
        int maxNum = 255;
        int i;
        int count = 0;
        char[] str = {'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K',
                'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W',
                'X', 'Y', 'Z', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9'};
        StringBuilder pwd = new StringBuilder("");
        Random r = new Random();
        while (count < 8) {
            i = Math.abs(r.nextInt(maxNum));
            if (i >= 0 && i < str.length) {
                pwd.append(str[i]);
                count++;
            }
        }
        return pwd.toString();
    }

    public static int getCpuNum() {
        OperatingSystemMXBean osmxb = (OperatingSystemMXBean) ManagementFactory
                .getOperatingSystemMXBean();
        return osmxb.getAvailableProcessors();
    }


    public static String getOs() {
        OperatingSystemMXBean osmxb = (OperatingSystemMXBean) ManagementFactory
                .getOperatingSystemMXBean();
        return osmxb.getArch() + osmxb.getName() + osmxb.getVersion();
    }
    public static String getCpuUsage() {
        // 必须先“tick”一次，让 OSHI 计算时间差
        CentralProcessor proc = SI.getHardware().getProcessor();
        long[] prevTicks = proc.getSystemCpuLoadTicks();
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        double usage = proc.getSystemCpuLoadBetweenTicks(prevTicks) * 100;
        return DF.format(usage) + "%";
    }

    /* -------------------- 3. 内存信息 -------------------- */
    public static String getMemory() {
        GlobalMemory mem = SI.getHardware().getMemory();
        long total = mem.getTotal() / 1024 / 1024;   // MB
        long avail = mem.getAvailable() / 1024 / 1024;
        long used = total - avail;
        return "总物理内存: " + total + " MB, 已用: " + used + " MB, 可用: " + avail + " MB";
    }

    public static String getMemoryUsage() {
        GlobalMemory mem = SI.getHardware().getMemory();
        double usage = (double) (mem.getTotal() - mem.getAvailable()) / mem.getTotal();
        return DF.format(usage * 100) + "%";
    }

    /* -------------------- 4. 磁盘信息 -------------------- */
    public static String getDiskStores() {
        StringBuilder sb = new StringBuilder();
        for (HWDiskStore disk : SI.getHardware().getDiskStores()) {
            sb.append(disk.getName())
                    .append(" 型号: ").append(disk.getModel())
                    .append(" 大小: ").append(disk.getSize() / 1024 / 1024 / 1024).append(" GB\n");
        }
        // 各分区空间
        for (OSFileStore fs : SI.getOperatingSystem().getFileSystem().getFileStores()) {
            sb.append(fs.getMount())
                    .append(" 总: ").append(fs.getTotalSpace() / 1024 / 1024 / 1024).append(" GB, ")
                    .append("剩余: ").append(fs.getUsableSpace() / 1024 / 1024 / 1024).append(" GB\n");
        }
        return sb.toString();
    }



    public static double getAvgLoad() {
        OperatingSystemMXBean osmxb = ManagementFactory.getOperatingSystemMXBean();
        double load = osmxb.getSystemLoadAverage();

        if (load < 0) {
            return getWindowsLoadAlternative();
        }

        return load;
    }
    private static double getWindowsLoadAlternative() {
        try {
            // 方法1：使用WMI查询（仅Windows）
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                Process process = Runtime.getRuntime().exec(
                        "wmic cpu get loadpercentage");
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()));

                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.matches("\\d+")) {
                        return Double.parseDouble(line) / 100.0;
                    }
                }
            }
        } catch (Exception e) {
            // 失败返回0或特殊值
        }
        return 0.0;  // 或返回-1保持原逻辑
    }
}
