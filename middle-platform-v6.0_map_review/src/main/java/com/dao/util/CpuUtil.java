package com.dao.util;

/**
 * @author Jie.Tan
 * @date 2025/5/16 10:40
 */
public class CpuUtil {

    public static int getVertxPoolSize() {
        return CpuUtil.getCpuCoreCount() * 2;
    }

    public static int getCpuCoreCount() {
        return Runtime.getRuntime().availableProcessors();
    }

    public static void main(String[] args) {
        int cpuCoreCount = getCpuCoreCount();
        System.out.println("CPU 核心数: " + cpuCoreCount);
        int vertxPoolSize = getVertxPoolSize();
        System.out.println("Vertx 线程池大小: " + vertxPoolSize);
    }
}
