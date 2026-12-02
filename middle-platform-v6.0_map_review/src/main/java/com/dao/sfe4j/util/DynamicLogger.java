package com.dao.sfe4j.util;

import ch.qos.logback.classic.*;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.filter.ThresholdFilter;
import ch.qos.logback.classic.sift.MDCBasedDiscriminator;
import ch.qos.logback.classic.sift.SiftingAppender;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.ConsoleAppender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy;
import ch.qos.logback.core.util.FileSize;
import com.dao.config.LogAppenderWithHeader;
import com.dao.config.LogThresholdFilter;
import com.dao.memory.GlobalMemory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.StringJoiner;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.regex.Pattern;

public class DynamicLogger{

    private static final LoggerContext loggerContext = (LoggerContext) LoggerFactory.getILoggerFactory();

    private static final    AsyncAppender asyncAppender = new AsyncAppender();

    private static final    AsyncAppender rmpConsoleAsyncAppender = new AsyncAppender();

    private static final    AsyncAppender rmpFileAsyncAppender = new AsyncAppender();

    private static final  ScheduledExecutorService sharedFlusher = Executors.newSingleThreadScheduledExecutor();

    // 配置时间滚动策略
    private static final    SizeAndTimeBasedRollingPolicy<ILoggingEvent> rollingPolicy2 = new SizeAndTimeBasedRollingPolicy<>();

    private static final  Logger logger = loggerContext.getLogger("com.dao.dynamic");

    private static String filePath = null;

    private static final Pattern LEVEL_PATTERN = Pattern.compile(".*\\b(debug|trace|info)\\b.*", Pattern.CASE_INSENSITIVE);

    public static boolean containsLogLevel(String input) {
        return LEVEL_PATTERN.matcher(input).matches();
    }

    static {

        // 创建SiftingAppender
        MultiSiftingAppender siftingAppender = new MultiSiftingAppender();
        siftingAppender.setContext(loggerContext);
        siftingAppender.setName("SIFTING");

//        // 配置Discriminator
//        MDCBasedDiscriminator discriminator = new MDCBasedDiscriminator();
//        discriminator.setKey("loggerName");
//        discriminator.setDefaultValue("default");
//        discriminator.start();
//        siftingAppender.setDiscriminator(discriminator);

        // 配置SiftingAppender模板
        siftingAppender.setAppenderFactory((context, discriminatingValue) -> {
            String fileNameTmp = discriminatingValue;
            // 创建 RollingFileAppender
            LogAppenderWithHeader rollingFileAppender = new LogAppenderWithHeader();
            rollingFileAppender.setContext(loggerContext);
            rollingFileAppender.setName("ROLLING_FILE-" + discriminatingValue);
            if(containsLogLevel(fileNameTmp)){ //INFO以上级别文件，采取5秒~10秒缓冲存盘
                rollingFileAppender.setImmediateFlush(false);//不立即存磁盘，这样可以减少IO负载
                rollingFileAppender.setBufferSize(FileSize.valueOf("256KB"));// 可调大，如 256KB
                rollingFileAppender.setFlusher(sharedFlusher);
            }
            //rollingFileAppender.setFile("/Users/wangrifeng/logs/" + flag + ".log");

            // 配置时间滚动策略
            SizeAndTimeBasedRollingPolicy<ILoggingEvent> rollingPolicy = new SizeAndTimeBasedRollingPolicy<>();
            rollingPolicy.setContext(loggerContext);
            rollingPolicy.setParent(rollingFileAppender);
            String file = File.separator + fileNameTmp + "-%d{yyyy-MM-dd_HH}.%i.log.zip";
            if (filePath != null) {
                file = filePath + File.separator + file;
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
            encoder.setPattern("[%date{HH:mm:ss.SSS}] %level %msg%n");
            encoder.setCharset(StandardCharsets.UTF_8);
            encoder.start();

            rollingFileAppender.setEncoder(encoder);
            rollingFileAppender.start();
            return rollingFileAppender;
        });

        // 创建 AsyncAppender 包装 RollingFileAppender
        siftingAppender.start();

        asyncAppender.setContext(loggerContext);
        //asyncAppender.addAppender(rollingFileAppender);
        asyncAppender.setQueueSize(65536);
        asyncAppender.setDiscardingThreshold(0);
        asyncAppender.setNeverBlock(false);
        asyncAppender.setIncludeCallerData(false);
        asyncAppender.addAppender(siftingAppender);
        asyncAppender.start();

        ch.qos.logback.classic.Logger classicLogger = (ch.qos.logback.classic.Logger) logger;
        classicLogger.setAdditive(true); // 所有内内容传递向后，让控制台有机会判断是否打印
        classicLogger.addAppender(asyncAppender);
        classicLogger.setLevel(Level.TRACE);//接受所有级别，最好还是按谁调用了Log，和文件名来区分了记录地方

//----------------对于整体层面 捕捉整体异常，和丢失的日志，统一处理在下面---------

        // 1. 配置控制台Appender (STDOUT)  只记录Debug级别以上的 错误
        ConsoleAppender consoleAppender = new ConsoleAppender();
        consoleAppender.setContext(loggerContext);
        consoleAppender.setName("STDOUT");

        PatternLayoutEncoder consoleEncoder = new PatternLayoutEncoder();
        consoleEncoder.setContext(loggerContext);
        consoleEncoder.setPattern("%d{HH:mm:ss.SSS} [%thread] %-5level %logger{50} - %msg%n");
        consoleEncoder.start();

        consoleAppender.setEncoder(consoleEncoder);

        //console 过滤，只打DEBUG
        LogThresholdFilter logThresholdFilter = new LogThresholdFilter();
        logThresholdFilter.setLevel(Level.DEBUG.toString());
        logThresholdFilter.start();
        consoleAppender.addFilter(logThresholdFilter);

        consoleAppender.start();

        rmpConsoleAsyncAppender.setContext(loggerContext);
        rmpConsoleAsyncAppender.setQueueSize(65536);
        rmpConsoleAsyncAppender.setDiscardingThreshold(0);
        rmpConsoleAsyncAppender.setNeverBlock(false);
        rmpConsoleAsyncAppender.setIncludeCallerData(false);
        rmpConsoleAsyncAppender.addAppender(consoleAppender);
        rmpConsoleAsyncAppender.start();

        // 2. 配置RMP_ROOT_ERROR Appender
        RollingFileAppender<ILoggingEvent> rollingFileAppender2 = new LogAppenderWithHeader();
        rollingFileAppender2.setContext(loggerContext);
        rollingFileAppender2.setName("RMP_ROOT_ERROR");
//        rollingFileAppender2.setBufferSize(FileSize.valueOf("256KB"));// 可调大，如 256KB
//        rollingFileAppender2.setImmediateFlush(false);//不立即存磁盘，这样可以减少IO负载
        // 添加ThresholdFilter过滤WARN以下级别
        ThresholdFilter thresholdFilter = new ThresholdFilter();
        thresholdFilter.setLevel("WARN");
        thresholdFilter.start();
        rollingFileAppender2.addFilter(thresholdFilter);



        rollingPolicy2.setContext(loggerContext);
        rollingPolicy2.setParent(rollingFileAppender2);

        rollingPolicy2.setFileNamePattern(getRMPRootLogPath());
        rollingPolicy2.setMaxHistory(336); // 336小时，看 aux时间设置哪个，来决定单位
        rollingPolicy2.setCleanHistoryOnStart(true);
        rollingPolicy2.setTotalSizeCap(FileSize.valueOf("300gb"));
        rollingPolicy2.setMaxFileSize(FileSize.valueOf("200mb"));
        rollingPolicy2.start();

        rollingFileAppender2.setRollingPolicy(rollingPolicy2);

        // 设置日志格式
        PatternLayoutEncoder encoder2 = new PatternLayoutEncoder();
        encoder2.setContext(loggerContext);
        encoder2.setPattern("[%-5level] [%date{yyyy-MM-dd HH:mm:ss.SSS}] %logger{35} - %msg%n");
        encoder2.setCharset(StandardCharsets.UTF_8);
        encoder2.start();

        rollingFileAppender2.setEncoder(encoder2);
        rollingFileAppender2.start();

        rmpFileAsyncAppender.setContext(loggerContext);
        rmpFileAsyncAppender.setDiscardingThreshold(0);
        rmpFileAsyncAppender.setNeverBlock(false);
        rmpFileAsyncAppender.setIncludeCallerData(false);
        rmpFileAsyncAppender.addAppender(rollingFileAppender2);
        rmpFileAsyncAppender.start();

        // com.dao  把所有DEBUG以上的日志打到console
        ch.qos.logback.classic.Logger comDaoLogger = ( ch.qos.logback.classic.Logger)loggerContext.getLogger("com.dao");
        comDaoLogger.setLevel(Level.DEBUG);
        comDaoLogger.setAdditive(true); // additivity=true
        comDaoLogger.addAppender(rmpConsoleAsyncAppender);

        // io.vertx.core.impl.BlockedThreadChecker logger - DEBUG级别，additivity=false
        ch.qos.logback.classic.Logger vertxLogger = (ch.qos.logback.classic.Logger)loggerContext.getLogger("io.vertx.core.impl.BlockedThreadChecker");
        vertxLogger.setLevel(Level.DEBUG);
        vertxLogger.setAdditive(false); // additivity=false
        vertxLogger.addAppender(rmpConsoleAsyncAppender);
        vertxLogger.addAppender(rmpFileAsyncAppender);

        // Root logger - WARN级别
        ch.qos.logback.classic.Logger rootLogger = ( ch.qos.logback.classic.Logger)loggerContext.getLogger(Logger.ROOT_LOGGER_NAME);
        rootLogger.setLevel(Level.WARN);
        rootLogger.addAppender(rmpFileAsyncAppender);
    }

    private static String getRMPRootLogPath() {
        String timeZoneId = "GMT+8";
        if(GlobalMemory.zoneId != null){
            if(GlobalMemory.zoneId > 0){
                timeZoneId = "GMT+"+GlobalMemory.zoneId;
            }else{
                timeZoneId = "GMT"+GlobalMemory.zoneId;
            }
        }
        return  System.getProperty("user.home")+ File.separator+"logs" + File.separator + "global"
                + File.separator+"rmp-root-errors"+ File.separator+"%d{yyyy-MM-dd, aux}"+
                File.separator+"%d{HH, aux}"+ File.separator+"rmp_error-"+timeZoneId+"__%d{yyyy-MM-dd_HH}.%i.log.zip";
    }
//TODO @WRF 在timezone确实判断发生了变化的时候 调用一下这个
    public static void notifyTimezoneChanged(){
        rollingPolicy2.stop();
        rollingPolicy2.setFileNamePattern( getRMPRootLogPath());
        rollingPolicy2.start();
    }

    public static void setFilePath(String path){
        if(filePath == null){
            filePath = path;
        }
    }




    public static void debug(String fileName, String message){
        MDC.put("loggerName", fileName);
        logger.debug(message);
    }

    public static void trace(String fileName, String message) {
        MDC.put("loggerName", fileName);
        logger.trace(message);
    }

    public static void error(String fileName, String message) {
        //同时记录一份到debug文件
        MDC.put("loggerName",  new StringJoiner(",,").add(fileName)
                .add( convertErrorPathToLevelPath(fileName,Level.DEBUG.toString().toLowerCase())).toString());
        logger.error(message);
    }

    public static void info(String fileName, String message) {
        MDC.put("loggerName", fileName);
        logger.info(message);
    }

    public static void warn(String fileName, String message) {
        //同时记录一份到debug文件
        MDC.put("loggerName",  new StringJoiner(",,").add(fileName)
                .add( convertErrorPathToLevelPath(fileName,Level.DEBUG.toString().toLowerCase())).toString());
        logger.warn(message);
    }

    /**
     * 将 error 路径转换为指定级别（如 debug/info/warn/trace）的路径模板
     * @param errorPath 原始 error 路径
     * @param targetLevel 目标级别（如 "debug"）
     * @return 转换后的路径模板
     */
    public static String convertErrorPathToLevelPath(String errorPath, String targetLevel) {
        // 1. 替换 "/error/" 为 "/{level}/%d{yyyy-MM-dd, aux}/%d{HH, aux}/"
        String prefix = File.separator + "error" + File.separator;
        String replacement = File.separator +
                "%d{yyyy-MM-dd, aux}" + File.separator + "%d{HH, aux}" + File.separator;
        String levelPath = errorPath.replace(prefix, replacement);

        // 2. 替换文件名中的 "-error-" 为 "-" + targetLevel + "-"
        int lastSep = levelPath.lastIndexOf(File.separator);
        String fileName = levelPath.substring(lastSep + 1);
        String newFileName = fileName.replace("-error-", "-" + targetLevel + "-");

        // 3. 拼接新路径
        levelPath = levelPath.substring(0, lastSep + 1) + newFileName;
        return levelPath;
    }

    public static void main(String[] args) {
        filePath = System.getProperty("user.home")+File.separator+"logs";
        String fileName = "site12\\middle-platform\\%d{yyyy-MM-dd, aux}\\%d{HH, aux}\\trace-middle-platform-GMT+8";
        String message = "com.dao.init.SiteLockService - Site[12]: 恢复车辆信息[{\"id\":\"S_12_hmMS7I1x_1\",\"areaCode\":\"DEFAULT\",\"currentMapId\":\"6807066633fb651c3a9b2a4d\",\"isEmpty\":true,\"currentLocationId\":\"421\",\"currentNaviId\":\"421\",\"x\":8395,\"y\":-7251,\"nx\":8395,\"ny\":-7251,\"battery\":99.97,\"batteryVoltage\":53.98,\"direction\":90,\"naviDirection\":90,\"containers\":[{\"loadUniqueId\":\"S_12_LATENT_LOAD_L1_5694\",\"loadCode\":\"L1_5694\",\"loadAngle\":0,\"loadType\":\"LATENT_LOAD\",\"loadModel\":\"ls_12_F13Tqp1v\",\"index\":0}],\"speed\":0,\"isShowPod\":true,\"timeStamp\":0,\"arriveTime\":1747639036417,\"taskRemainTime\":7000,\"heatLevel\":0,\"fullLoadRate\":0,\"loginNeedLock\":true,\"vehicleCode\":\"1\",\"vehicleType\":\"simulated_latent\",\"vehicleModel\":\"hmMS7I1x\",\"adapterTaskStatus\":\"HasNormalTask\",\"isEmergencyStop\":false,\"siteId\":12}]";
        debug(fileName,message);
        try{
            Thread.sleep(5000);
        }catch (Exception e){

        }

    }
}


