package com.dao.thread;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

public interface CommonThreadPool {

    /**
     * 创建线程池
     * @param poolCode
     * @param corePoolSize
     * @param maxPoolSize
     * @param keepAliveTime
     * @param timeUnit
     * @param workQueueSize
     * @return
     */
    ExecutorService createThreadPool(String poolCode, Integer corePoolSize, Integer maxPoolSize, Long keepAliveTime, TimeUnit timeUnit, Integer workQueueSize);

    /**
     * 执行方法
     * @param task
     * @param poolCode
     */
    void submitThreadPool(Runnable task,String poolCode);

    /**
     * 尝试开启线程并执行方法
     * @param task
     * @param poolCode
     * @param corePoolSize
     * @param maxPoolSize
     * @param keepAliveTime
     * @param timeUnit
     * @param workQueueSize
     */
    void submitThreadPool(Runnable task, String poolCode, Integer corePoolSize, Integer maxPoolSize, Long keepAliveTime, TimeUnit timeUnit, Integer workQueueSize);

    /**
     * 开启单例线程
     * @param task
     * @param threadKey
     * @param threadName
     * @return
     */
    Thread createThread(Runnable task,String threadKey,String threadName);

    /**
     * 开启并执行线程
     * @param task
     * @param threadKey
     * @param threadName
     */
    void createAndStartThread(Runnable task,String threadKey,String threadName);
}
