package com.dao.util;


import com.dao.common.log.RMSLogService;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @author wangrifeng
 * @description: 可重入锁工具类
 * @date 2020/11/26
 */
@Slf4j
public class ReentrantLockUtil {

    private static Map<String, ReentrantLock> REENTRANT_LOCK_MAP = new NullSafeConcurrentMap<>();

    private static Map<String,Long> REENTRANT_LOCK_THREAD_MAP = new NullSafeConcurrentMap<>();

    private static RMSLogService rmsLogService = null;

    public static void setLog(){
        if(rmsLogService == null){
            rmsLogService = new RMSLogService();
            rmsLogService.setLog(log);
        }
    }
    /**
     * 尝试根据key加锁
     * @param key
     * @return
     */
    public static boolean tryLock(String key){
        ReentrantLock reentrantLock = REENTRANT_LOCK_MAP.get(key);
        if (reentrantLock == null) {
            Thread thread = Thread.currentThread();
            long threadId = thread.getId();
            Long id = REENTRANT_LOCK_THREAD_MAP.putIfAbsent(key,threadId);
            if(id != null){
                return false;
            }
            reentrantLock = new ReentrantLock(true);
            REENTRANT_LOCK_MAP.putIfAbsent(key,reentrantLock);
            return reentrantLock.tryLock();
        }else{
            return false;
        }
    }

    /**
     * 解锁
     * @param key
     */
    public static void unLock(String key){
        ReentrantLock reentrantLock = REENTRANT_LOCK_MAP.get(key);
        if (reentrantLock == null) {
            setLog();
            rmsLogService.error(null,"key:{},解锁时锁不存在", key);
        }else{
            reentrantLock.unlock();
        }
        REENTRANT_LOCK_MAP.remove(key);
        REENTRANT_LOCK_THREAD_MAP.remove(key);
    }

    /**
     * 创建锁
     * @param key
     */
    private static  ReentrantLock createLock(String key){
        ReentrantLock reentrantLock;
        synchronized(key){
            reentrantLock = REENTRANT_LOCK_MAP.get(key);
            if (reentrantLock == null) {
                reentrantLock = new ReentrantLock(true);
                REENTRANT_LOCK_MAP.put(key, reentrantLock);
            }
        }
        return reentrantLock;
    }


    public static Map<String, ReentrantLock> getReentrantLockMap(){
        return REENTRANT_LOCK_MAP;
    }

    public static Map<String,Long> getReentrantLockThreadMap(){
        return REENTRANT_LOCK_THREAD_MAP;
    }
}

