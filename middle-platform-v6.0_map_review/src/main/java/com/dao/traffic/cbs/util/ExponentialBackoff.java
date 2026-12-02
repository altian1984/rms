package com.dao.traffic.cbs.util;

import java.util.concurrent.TimeUnit;

/**
 * @author Jie.Tan
 * @date 2025/7/10 15:37
 */
public class ExponentialBackoff {

    private final long initialMillis;
    private final long maxSafeMillis;
    private long currentMillis;
    private final double multiplier;
    private final TimeUnit timeUnit;

    // 构造函数，支持自定义初始值、乘数和时间单位
    public ExponentialBackoff(long initialValue, double multiplier, TimeUnit timeUnit) {
        this.initialMillis = timeUnit.toMillis(initialValue);
        this.currentMillis = this.initialMillis;
        this.multiplier = multiplier;
        this.timeUnit = timeUnit;

        // 根据不同的时间单位计算最大安全值
        switch (timeUnit) {
            case NANOSECONDS:
                this.maxSafeMillis = Long.MAX_VALUE / 1_000_000; // 纳秒转毫秒的最大安全值
                break;
            case MICROSECONDS:
                this.maxSafeMillis = Long.MAX_VALUE / 1000; // 微秒转毫秒的最大安全值
                break;
            case MILLISECONDS:
                this.maxSafeMillis = Long.MAX_VALUE; // 毫秒直接使用Long.MAX_VALUE
                break;
            case SECONDS:
                this.maxSafeMillis = Long.MAX_VALUE / 1000; // 秒转毫秒的最大安全值
                break;
            case MINUTES:
                this.maxSafeMillis = Long.MAX_VALUE / (60 * 1000); // 分钟转毫秒的最大安全值
                break;
            case HOURS:
                this.maxSafeMillis = Long.MAX_VALUE / (60 * 60 * 1000); // 小时转毫秒的最大安全值
                break;
            case DAYS:
                this.maxSafeMillis = Long.MAX_VALUE / (24 * 60 * 60 * 1000); // 天转毫秒的最大安全值
                break;
            default:
                this.maxSafeMillis = Long.MAX_VALUE;
        }
    }

    // 获取当前停留时间（按指定时间单位）并计算下一次值
    public long getNextValue() {
        long result = currentMillis;

        // 检查是否可以安全地应用指数增长
        if (canMultiplyWithoutOverflow(currentMillis, multiplier)) {
            long nextMillis = safeMultiply(currentMillis, multiplier);

            // 检查下一次值是否超过最大安全值
            if (nextMillis > maxSafeMillis) {
                currentMillis = maxSafeMillis; // 设为最大安全值
            } else {
                currentMillis = nextMillis;    // 正常增长
            }
        } else {
            currentMillis = maxSafeMillis;     // 无法安全增长时设为最大安全值
        }

        // 转换回指定的时间单位
        return timeUnit.convert(result, TimeUnit.MILLISECONDS);
    }

    // 重置回初始值
    public void reset() {
        this.currentMillis = initialMillis;
    }

    // 判断相乘是否会导致溢出
    private boolean canMultiplyWithoutOverflow(long value, double multiplier) {
        if (multiplier == 1.0) return true;
        if (value == 0) return true;

        // 计算相乘后的理论值
        double product = value * multiplier;

        // 检查是否超出long范围
        return product <= Long.MAX_VALUE;
    }

    // 安全地执行乘法操作
    private long safeMultiply(long value, double multiplier) {
        double product = value * multiplier;

        // 确保不超过long的最大值
        if (product >= Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }

        // 四舍五入到最接近的毫秒值
        return Math.round(product);
    }

    // 获取当前值（按指定时间单位，不推进）
    public long getCurrentValue() {
        return timeUnit.convert(currentMillis, TimeUnit.MILLISECONDS);
    }

    // 获取最大安全值（按指定时间单位）
    public long getMaxSafeValue() {
        return timeUnit.convert(maxSafeMillis, TimeUnit.MILLISECONDS);
    }

    // 静态工厂方法：创建毫秒级指数退避实例
    public static ExponentialBackoff inMillis(long initialMillis, double multiplier) {
        return new ExponentialBackoff(initialMillis, multiplier, TimeUnit.MILLISECONDS);
    }

    // 静态工厂方法：创建秒级指数退避实例
    public static ExponentialBackoff inSeconds(long initialSeconds, double multiplier) {
        return new ExponentialBackoff(initialSeconds, multiplier, TimeUnit.SECONDS);
    }

    // 静态工厂方法：根据秒来获取成本值
    public static int secondsToCost(long initialSeconds) {
        int cost = 0;

       // 根据初始秒数和乘数计算成本。 时间越大，成本增长越明显
        if (initialSeconds > 0) {
            double logResult = Math.exp(initialSeconds / 6000.0);
            cost = (int) Math.ceil(logResult);
        }

        // 上限
        int max = Integer.MAX_VALUE / 10;
        if (cost > max){
            cost = max;
        }
        return cost;
    }

    public static void main(String[] args) throws InterruptedException {

        for (long second = 0; second < 100000L; second++) {
            int cost = secondsToCost(second);
            System.out.println("Seconds: " + second + ", Cost: " + cost);
            //Thread.sleep(1);
        }


    }


}
