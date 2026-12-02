package com.dao.util;

/**
 * @author Jie.Tan
 * @date 2022/9/22 5:57 PM
 */
import com.dao.common.log.RMSLogService;
import lombok.extern.slf4j.Slf4j;

import java.io.PrintWriter;
import java.io.StringWriter;

@Slf4j
public class LogUtil {

    private static final RMSLogService logService = new RMSLogService();

    private static boolean isInit = false;

    public static void init(){
        if (isInit) return;

        logService.setLog(log);
        isInit = true;
    }

    public static void debug(Integer sectionId, String format, Object... arguments) {
        try {
            init();
            logService.debug(sectionId, format, arguments);
        }catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void trace(Integer sectionId, String format, Object... arguments) {
        try {
            init();
            logService.trace(sectionId, format, arguments);
        }catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void error(Integer sectionId, String format, Object... arguments) {
        try {
            init();
            logService.error(sectionId, format, arguments);
        }catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void error(Integer sectionId, Throwable e, String format, Object... arguments) {
        try {
            init();
            logService.error(sectionId, e, format, arguments);
        }catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public static void logError(Exception e) {
        LogUtil.error(null, "发生异常[{}], 详情[{}]", e.getMessage(), getExceptionStackTrace(e));
    }

    public static String getExceptionStackTrace(Exception e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        e.printStackTrace(pw);
        return sw.toString();
    }

}
