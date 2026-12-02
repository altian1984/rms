package com.dao;

import java.lang.management.*;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Java系统性能监控工具（兼容Java 8）
 * 支持CPU、内存、线程、GC等关键指标的实时监控
 */
public class SystemMonitor {
    private static final Runtime runtime = Runtime.getRuntime();
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private static final DecimalFormat df = new DecimalFormat("#.##");

    // CPU相关
    private static final OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
    private static final ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();

    // 内存相关
    private static final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
    private static final List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();

    // 线程相关
    private static final ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();

    // CPU使用率计算相关
    private static long lastCpuTime = 0;
    private static long lastUpTime = 0;
    private static final int CPU_SAMPLE_INTERVAL = 500; // 采样间隔(毫秒)

    /**
     * 启动定期监控
     * @param interval 监控间隔(秒)
     */
    public static void startMonitoring(long interval) {
        scheduler.scheduleAtFixedRate(() -> {
            printCpuUsage();
            printMemoryUsage();
            printGcInfo();
            printThreadInfo();
            System.out.println("-----------------------------------");
        }, 0, interval, TimeUnit.SECONDS);
    }

    /**
     * 停止监控
     */
    public static void stopMonitoring() {
        scheduler.shutdown();
    }

    /**
     * 打印CPU使用率（Java 8兼容实现）
     */
    private static void printCpuUsage() {
        try {
            double systemCpuLoad = calculateSystemCpuLoad();
            System.out.printf("CPU使用率: 系统=%.2f%%%n", systemCpuLoad * 100);
        } catch (Exception e) {
            System.err.println("获取CPU使用率失败: " + e.getMessage());
        }
    }

    /**
     * 计算系统CPU使用率（Java 8兼容实现）
     */
    private static double calculateSystemCpuLoad() throws InterruptedException {
        long startTime = System.currentTimeMillis();
        long startCpuTime = getProcessCpuTime();

        Thread.sleep(CPU_SAMPLE_INTERVAL);

        long endTime = System.currentTimeMillis();
        long endCpuTime = getProcessCpuTime();

        // 计算CPU使用率
        long elapsedTime = (endTime - startTime) * 1000000; // 纳秒
        long elapsedCpu = endCpuTime - startCpuTime;

        // 避免除以零
        if (elapsedTime <= 0 || elapsedCpu <= 0) {
            return 0.0;
        }

        // 获取可用处理器数量
        int availableProcessors = osBean.getAvailableProcessors();

        // 计算CPU使用率: (进程CPU时间/总时间) * 处理器数量
        return (double) elapsedCpu / (double) elapsedTime / availableProcessors;
    }

    /**
     * 获取进程CPU时间（纳秒）
     */
    private static long getProcessCpuTime() {
        if (osBean instanceof com.sun.management.OperatingSystemMXBean) {
            com.sun.management.OperatingSystemMXBean sunOsBean =
                    (com.sun.management.OperatingSystemMXBean) osBean;
            return sunOsBean.getProcessCpuTime();
        }
        return 0;
    }

    /**
     * 打印内存使用情况
     */
    private static void printMemoryUsage() {
        MemoryUsage heapMemory = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeapMemory = memoryBean.getNonHeapMemoryUsage();

        System.out.printf("堆内存: 已用=%sMB, 最大=%sMB, 使用率=%.2f%%%n",
                formatSize(heapMemory.getUsed()),
                formatSize(heapMemory.getMax()),
                heapMemory.getUsed() * 100.0 / heapMemory.getMax());

        System.out.printf("非堆内存: 已用=%sMB, 最大=%sMB%n",
                formatSize(nonHeapMemory.getUsed()),
                formatSize(nonHeapMemory.getMax()));

        System.out.printf("JVM内存: 总=%sMB, 空闲=%sMB, 最大=%sMB%n",
                formatSize(runtime.totalMemory()),
                formatSize(runtime.freeMemory()),
                formatSize(runtime.maxMemory()));
    }

    /**
     * 格式化内存大小
     */
    private static String formatSize(long size) {
        return df.format(size / 1024.0 / 1024.0);
    }

    /**
     * 打印GC信息
     */
    private static void printGcInfo() {
        for (GarbageCollectorMXBean gc : gcBeans) {
            System.out.printf("GC名称: %s, 次数: %d, 总耗时: %dms%n",
                    gc.getName(), gc.getCollectionCount(), gc.getCollectionTime());
        }
    }

    /**
     * 打印线程信息
     */
    private static void printThreadInfo() {
        int threadCount = threadMXBean.getThreadCount();
        int peakThreadCount = threadMXBean.getPeakThreadCount();
        long daemonThreadCount = threadMXBean.getDaemonThreadCount();

        System.out.printf("线程总数: %d, 峰值: %d, 守护线程: %d%n",
                threadCount, peakThreadCount, daemonThreadCount);

        // 打印活跃线程
        long[] threadIds = threadMXBean.getAllThreadIds();
        List<ThreadInfo> threadInfos = Arrays.asList(threadMXBean.getThreadInfo(threadIds, 0));

        System.out.println("活跃线程(top5):");
        threadInfos.stream()
                .filter(info -> info != null && info.getThreadState() == Thread.State.RUNNABLE)
                .limit(5)
                .forEach(info -> System.out.printf("  - %s (状态: %s)%n",
                        info.getThreadName(), info.getThreadState()));
    }

    /**
     * 获取系统负载信息
     */
    public static String getSystemLoadInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("系统负载: ").append(osBean.getSystemLoadAverage()).append("\n");
        sb.append("可用处理器: ").append(runtime.availableProcessors()).append("\n");
        return sb.toString();
    }

    /**
     * 示例：监控系统性能
     */
    public static void main(String[] args) {
        System.out.println("系统性能监控启动...");
        startMonitoring(5); // 每5秒监控一次

        try {
            // 运行300秒后停止
            Thread.sleep(300000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        stopMonitoring();
        System.out.println("系统性能监控已停止");
    }
}
