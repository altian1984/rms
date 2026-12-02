package com.dao.thread;

import com.dao.memory.GlobalMemory;
import com.dao.util.ReentrantLockUtil;
import org.springframework.util.StringUtils;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class DaoThreadPool implements CommonThreadPool{

    /**
     * 创建线程
     * @param poolCode
     * @param corePoolSize
     * @param maxPoolSize
     * @param keepAliveTime
     * @param timeUnit
     * @param workQueueSize
     * @return
     */
    @Override
    public ExecutorService createThreadPool(String poolCode, Integer corePoolSize, Integer maxPoolSize, Long keepAliveTime, TimeUnit timeUnit, Integer workQueueSize) {
        if(StringUtils.isEmpty(poolCode)){
            StackTraceElement[] s = new Exception().getStackTrace();
            if(s != null){
                StringBuilder stringBuffer = new StringBuilder();
                for(int i = s.length-1;i > 1;i--){
                    StackTraceElement stackTraceElement = s[i];
                    String className = stackTraceElement.getClassName();
                    if(className.contains("com.mushiny")){
                        if(StringUtils.isEmpty(stringBuffer.toString())){
                            //第一个调用的mushiny的类
                            //记录类名
                            int index = className.lastIndexOf(".");
                            stringBuffer.append(className.substring(index+1));
                        }
                        stringBuffer.append(".").append(stackTraceElement.getMethodName())
                                .append(":").append(stackTraceElement.getLineNumber());
                    }
                }
                poolCode = stringBuffer.toString();
            }
        }
        if(corePoolSize == null){
            corePoolSize = 10;
        }
        if(maxPoolSize == null){
            maxPoolSize = 300;
        }
        if(keepAliveTime == null){
            keepAliveTime = 200L;
        }
        if(timeUnit == null){
            timeUnit = TimeUnit.SECONDS;
        }
        if(workQueueSize == null){
            workQueueSize = 300;
        }
        //先从内存找找有没有当前code的线程池
        ExecutorService threadPoolExecutor = GlobalMemory.threadPoolExecutorMap.get(poolCode);
        if(threadPoolExecutor == null){
            threadPoolExecutor = new ThreadPoolExecutor(corePoolSize, maxPoolSize, keepAliveTime, timeUnit, new ArrayBlockingQueue<>(workQueueSize));
            GlobalMemory.threadPoolExecutorMap.put(poolCode,threadPoolExecutor);
        }
        return threadPoolExecutor;
    }

    /**
     * 执行方法
     * @param task
     * @param poolCode
     */
    @Override
    public void submitThreadPool(Runnable task, String poolCode) {
        submitThreadPool(task,poolCode,null,null,null,null,null);
    }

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
    @Override
    public void submitThreadPool(Runnable task, String poolCode, Integer corePoolSize, Integer maxPoolSize, Long keepAliveTime, TimeUnit timeUnit, Integer workQueueSize) {

        ExecutorService threadPoolExecutor = GlobalMemory.threadPoolExecutorMap.get(poolCode);
        if(threadPoolExecutor == null){
            threadPoolExecutor = createThreadPool(poolCode,corePoolSize,maxPoolSize,keepAliveTime,timeUnit,workQueueSize);
        }
        threadPoolExecutor.submit(task);

    }

    /**
     * 开启单例线程
     * @param task
     * @param threadKey
     * @param threadName
     * @return
     */
    @Override
    public Thread createThread(Runnable task,String threadKey, String threadName) {
        if(StringUtils.isEmpty(threadKey)){
            StackTraceElement[] s = new Exception().getStackTrace();
            if(s != null){
                StringBuilder stringBuffer = new StringBuilder();
                for(int i = s.length-1;i > 1;i--){
                    StackTraceElement stackTraceElement = s[i];
                    String className = stackTraceElement.getClassName();
                    if(className.contains("com.mushiny")){
                        if(StringUtils.isEmpty(stringBuffer.toString())){
                            //第一个调用的mushiny的类
                            //记录类名
                            int index = className.lastIndexOf(".");
                            stringBuffer.append(className.substring(index+1));
                        }
                        stringBuffer.append(".").append(stackTraceElement.getMethodName())
                                .append(":").append(stackTraceElement.getLineNumber());
                    }
                }
                threadKey = stringBuffer.toString();
            }
        }
        Thread thread = GlobalMemory.threadMap.get(threadKey);
        if(thread == null || !thread.isAlive()){
            thread = new Thread(task);
            if(threadName == null){
                threadName = threadKey;
            }
            thread.setName(threadName);
            GlobalMemory.threadMap.put(threadKey,thread);
        }
        return thread;
    }

    /**
     * 开启并执行线程
     * @param task
     * @param threadKey
     * @param threadName
     */
    @Override
    public void createAndStartThread(Runnable task,String threadKey, String threadName) {
        createThread(task,threadKey,threadName).start();
    }
}
