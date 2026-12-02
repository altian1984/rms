package com.dao.sfe4j.util;

import ch.qos.logback.classic.AsyncAppender;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.sift.MDCBasedDiscriminator;

import ch.qos.logback.classic.sift.SiftingAppender;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.ConsoleAppender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import ch.qos.logback.core.util.FileSize;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;
import com.dao.util.NullSafeConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class OldDynamicLogger{

    private static String filePath = null;

    private static final LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();

    // 缓存动态创建的 Logger，避免重复创建
    private static final NullSafeConcurrentMap<String, Logger> loggerMap = new NullSafeConcurrentMap<>();

    public static Logger getLogger(String fileName,Level level) {
        // 如果已有缓存的 Logger，直接返回
        String key = level.toString()+"-"+fileName;
        Logger logger = loggerMap.get(key);
        if(null == logger){
            return loggerMap.computeIfAbsent(key, OldDynamicLogger::createLogger);
        }else{
            return logger;
        }
    }

    public static void setFilePath(String path){
        if(filePath == null){
            filePath = path;
        }
    }

    private static Logger createLogger(String fileName) {
        String[] files = fileName.split("-");
        Level level = Level.valueOf(files[0]);
        fileName = fileName.substring(level.toString().length()+1);
        // 创建 Logger
        Logger logger = loggerContext.getLogger(level+"-"+fileName);

        if (logger instanceof ch.qos.logback.classic.Logger) {
            ch.qos.logback.classic.Logger classicLogger = (ch.qos.logback.classic.Logger) logger;
            classicLogger.setAdditive(false); // 不将日志传播到根 Logger

            // 创建 RollingFileAppender
            RollingFileAppender<ILoggingEvent> rollingFileAppender = new RollingFileAppender<>();
            rollingFileAppender.setContext(loggerContext);
            rollingFileAppender.setName("ROLLING_FILE-" + level+"-"+fileName);
            //rollingFileAppender.setFile("/Users/wangrifeng/logs/" + flag + ".log");

            // 配置时间滚动策略
            SizeAndTimeBasedRollingPolicy<ILoggingEvent> rollingPolicy = new SizeAndTimeBasedRollingPolicy<>();
            rollingPolicy.setContext(loggerContext);
            rollingPolicy.setParent(rollingFileAppender);
            String file = File.separator+fileName + "-%d{yyyy-MM-dd_HH}.%i.log.gz";
            if(filePath != null){
                file = filePath+ File.separator+file;
            }
            rollingPolicy.setFileNamePattern(file);
            rollingPolicy.setMaxHistory(30); // 保留30天的日志
            rollingPolicy.setCleanHistoryOnStart(true);
            rollingPolicy.setTotalSizeCap(FileSize.valueOf("300gb"));
            rollingPolicy.setMaxFileSize(FileSize.valueOf("200mb"));
            rollingPolicy.start();

            rollingFileAppender.setRollingPolicy(rollingPolicy);

            // 设置日志格式
            PatternLayoutEncoder encoder = new PatternLayoutEncoder();
            encoder.setContext(loggerContext);
            encoder.setPattern("[%-5level] [%date{yyyy-MM-dd HH:mm:ss.SSS}] %msg%n");
            encoder.setCharset(StandardCharsets.UTF_8);
            encoder.start();

            rollingFileAppender.setEncoder(encoder);
            rollingFileAppender.start();

            // 创建 AsyncAppender 包装 RollingFileAppender
            AsyncAppender asyncAppender = new AsyncAppender();
            asyncAppender.setContext(loggerContext);
            asyncAppender.addAppender(rollingFileAppender);
            asyncAppender.setQueueSize(8192);
            asyncAppender.setDiscardingThreshold(0);
            asyncAppender.setNeverBlock(true);
            asyncAppender.setIncludeCallerData(false);
            asyncAppender.start();

            // 将 AsyncAppender 添加到 Logger
            classicLogger.addAppender(asyncAppender);
            if(!Level.TRACE.equals(level)){
                ConsoleAppender<ILoggingEvent> consoleAppender = new ConsoleAppender<>();
                consoleAppender.setEncoder(encoder);
                consoleAppender.setContext(loggerContext);
                consoleAppender.setName("STDOUT");
                consoleAppender.start();
                classicLogger.addAppender(consoleAppender);
            }

            classicLogger.setLevel(level);


        }
        return logger;
    }

    public static void debug(String fileName, String message){
        Logger logger = getLogger(fileName,Level.DEBUG);
        logger.debug(message);
    }

    public static void trace(String fileName, String message) {
        Logger logger = getLogger(fileName,Level.TRACE);
        logger.trace(message);
    }

    public static void error(String fileName, String message) {
        Logger logger = getLogger(fileName,Level.ERROR);
        logger.error(message);
    }

    public static void info(String fileName, String message) {
        Logger logger = getLogger(fileName,Level.INFO);
        logger.info(message);
    }

    public static void warn(String fileName, String message) {
        Logger logger = getLogger(fileName,Level.WARN);
        logger.warn(message);
    }

    public static void main(String[] args) {
//        log("dynamicFlag1", "This is a message for dynamicFlag1.");
//        log("dynamicFlag1", "test.");
//        log("dynamicFlag2", "This is a message for dynamicFlag2.");
//        log("dynamicFlag2", "test.");
//        log("anotherFlag", "This is a message for anotherFlag.");
//            try {
//                Thread.sleep(10000);
//            } catch (InterruptedException e) {
//                e.printStackTrace();
//            }
        List<String> m = new CopyOnWriteArrayList<>();
        Thread t = new Thread(){
            @Override
            public void run() {
                int i = 0;
                while (i <  1000){
                    m.add(String.valueOf(i));
                    i++;
                }
            }
        };

        Thread t1 = new Thread(){
            @Override
            public void run() {
                while (m.size() > 0){
                    String l = m.remove(0);
                    System.out.println(l);
                }
            }
        };
        t.start();
        t1.start();

    }
}


