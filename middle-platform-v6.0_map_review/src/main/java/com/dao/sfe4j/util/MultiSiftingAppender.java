package com.dao.sfe4j.util;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.UnsynchronizedAppenderBase;
import ch.qos.logback.core.Context;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class MultiSiftingAppender extends UnsynchronizedAppenderBase<ILoggingEvent> {
    
    private final Map<String, AppenderInfo> appenders = new ConcurrentHashMap<>();
    private AppenderFactory appenderFactory;
    private long timeout = 61 * 60 * 1000; // 默认61分钟超时
    private final ScheduledExecutorService cleanupExecutor = Executors.newSingleThreadScheduledExecutor();
    
    private static class AppenderInfo {
        final Appender<ILoggingEvent> appender;
        volatile long lastUsed;

        AppenderInfo(Appender<ILoggingEvent> appender) {
            this.appender = appender;
            this.lastUsed = System.currentTimeMillis();
        }
    }

    @Override
    public void start() {
        super.start();
        // 启动定期清理任务
        cleanupExecutor.scheduleAtFixedRate(this::cleanupStaleAppenders, 
            timeout, timeout, TimeUnit.MILLISECONDS);
    }

    @Override
    protected void append(ILoggingEvent event) {
        String[] targets = getTargets(event);
        if (targets == null || targets.length == 0) {
            return;
        }

        for (String target : targets) {
            AppenderInfo appenderInfo = getOrCreateAppender(target);
            if (appenderInfo != null) {
                appenderInfo.lastUsed = System.currentTimeMillis();
                appenderInfo.appender.doAppend(event);
            }
        }
    }

    private String[] getTargets(ILoggingEvent event) {
        Map<String, String> mdcPropertyMap = event.getMDCPropertyMap();
        String loggerName = mdcPropertyMap.get("loggerName");
        if (loggerName == null) {
            return new String[]{"default"};
        }
        return loggerName.split(",,");
    }

    private synchronized AppenderInfo getOrCreateAppender(String target) {
        AppenderInfo info = appenders.get(target);
        if (info == null && appenderFactory != null) {
            try {
                Appender<ILoggingEvent> appender = appenderFactory.createAppender(getContext(), target);
                if (appender != null) {
                    appender.setContext(getContext());
                    appender.start();
                    info = new AppenderInfo(appender);
                    appenders.put(target, info);
                }
            } catch (Exception e) {
                addError("Failed to create appender for " + target, e);
            }
        }
        return info;
    }

    private synchronized void cleanupStaleAppenders() {
        long now = System.currentTimeMillis();
        appenders.entrySet().removeIf(entry -> {
            AppenderInfo info = entry.getValue();
            if (now - info.lastUsed > timeout) {
                info.appender.stop();
                return true;
            }
            return false;
        });
    }

    public interface AppenderFactory {
        Appender<ILoggingEvent> createAppender(Context context, String discriminatingValue);
    }

    public void setAppenderFactory(AppenderFactory factory) {
        this.appenderFactory = factory;
    }

    public void setTimeout(long timeout) {
        this.timeout = timeout;
    }

    @Override
    public void stop() {
        cleanupExecutor.shutdown();
        try {
            if (!cleanupExecutor.awaitTermination(1000, TimeUnit.MILLISECONDS)) {
                cleanupExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            cleanupExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        for (AppenderInfo info : appenders.values()) {
            if (info != null && info.appender != null) {
                info.appender.stop();
            }
        }
        appenders.clear();
        super.stop();
    }
}
