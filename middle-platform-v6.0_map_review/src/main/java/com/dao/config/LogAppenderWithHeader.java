package com.dao.config;



import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.rolling.RollingFileAppender;
import com.dao.util.Util;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import com.dao.util.NullSafeConcurrentMap;

public class LogAppenderWithHeader extends RollingFileAppender<ILoggingEvent> {
    public static Map<String,String> header = new NullSafeConcurrentMap<>();

    private final Map<String,String> needWriter = new NullSafeConcurrentMap<>();

    private ScheduledExecutorService flusher;
    private ScheduledFuture<?> scheduledFuture;
    private volatile long lastAppendTimestamp = System.currentTimeMillis();
    private static final long FLUSH_INTERVAL_MS = 5000;

    public void setFlusher(ScheduledExecutorService flusher) {
        this.flusher = flusher;
    }
    @Override
    public void start() {
        super.start();
        if (flusher != null) {
            scheduledFuture = flusher.scheduleAtFixedRate(() -> {
                try {
                    if (System.currentTimeMillis() - lastAppendTimestamp >= FLUSH_INTERVAL_MS) {
                        OutputStream os = getOutputStream();
                        if (os != null) {
                            synchronized (this) {
                                os.flush();
                            }
                        }
                    }
                } catch (Exception e) {
                    addError("Periodic flush failed", e);
                }
            }, FLUSH_INTERVAL_MS, FLUSH_INTERVAL_MS, TimeUnit.MILLISECONDS);
        }
    }

    @Override
    public void stop() {
        if (scheduledFuture != null && !scheduledFuture.isCancelled()) {
            scheduledFuture.cancel(true); // true 表示允许中断正在运行的任务
        }
        super.stop();
    }

    @Override
    protected void subAppend(ILoggingEvent event) {
        String file = getFile();
        try {
            lastAppendTimestamp = System.currentTimeMillis();
            if(file != null && needWriter.containsKey(file)){
                String message = null;
                if(header.containsKey(Util.Dao)){
                    message = "PLAT-FORM当前版本["+header.get(Util.Dao)+"],时区["+ TimeZone.getDefault().toString()+"]";
                }
                if(!StringUtils.isEmpty(message)){
                    try {
                        write((message + "\n").getBytes());
                        needWriter.remove(file);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }catch (Exception e){

        }finally {
            super.subAppend(event);
        }
    }

    @Override
    public void openFile(String fileName) throws IOException {
        super.openFile(fileName);
        File activeFile = new File(getFile());
        if (activeFile.exists() && activeFile.isFile() && activeFile.length() == 0) {
            String message = "";
            if(fileName != null){
                if(header.containsKey(Util.Dao)){
                    message = "PLAT-FORM当前版本["+header.get(Util.Dao)+"],时区["+ TimeZone.getDefault().toString()+"]";
                }
                if(StringUtils.isEmpty(message)){
                    //防止重启时header还未读取到当前版本
                    needWriter.put(fileName,"");
                }else{
                    try {
                        write((message + "\n").getBytes());
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void write(byte[] byteArray) throws IOException {
        if (byteArray == null || byteArray.length == 0)
            return;

        lock.lock();
        try {
            super.getOutputStream().write(byteArray);
            if (super.isImmediateFlush()) {
                super.getOutputStream().flush();
            }
        } finally {
            lock.unlock();
        }
    }
}
