package com.dao.common.log;


import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertErrorCode;
import com.dao.alert.entity.AlertItemType;
import com.dao.alert.entity.AlertType;
import com.dao.entity.error.ErrorLevel;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sfe4j.configuration.Sfe4jConfiguration;
import com.dao.sfe4j.util.DynamicLogger;
import com.dao.template.entity.CachedFormTemplate;
import com.dao.template.entity.FormTemplate;
import com.dao.traffic.PathActionTask;
import com.dao.util.Util;
import com.dao.vehicle.entity.VehicleErrorType;
import com.dao.vehicle.entity.VehicleErrorRecord;
import com.dao.vehicle.service.VehicleErrorRecordService;
import com.dao.common.PropertyKey;
import com.dao.common.TrackIdManager;
import com.dao.translate.I18nService;
import com.dao.util.DateUtil;
import com.dao.util.JsonUtils;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.event.Level;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Scope;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.Map;

/**
 * 日志记录
 *
 * 日志区分debug,info,trace,error
 * 正常info日志打印到debug日志文件内
 * 记录classPath的日志打印到info日志内
 * 其余各自打印到各自文件
 *
 * 控制台只打印debug和error日志
 * 具体配置查看logback-spring.xml文件
 */
@Order(1)
@Service
@Scope("prototype")
public class RMSLogService {

    //TODO 在配置里设置 如果没有设置ELK，就不需要打印JSON结构
    private final static boolean IS_ELK_ENABLED_FOR_LOG = false;


    private Logger log = null;

    public void setLog(@NotNull Logger log) {
        if(sfe4jConfiguration != null){
            DynamicLogger.setFilePath(sfe4jConfiguration.getBaseDirPath());
        }
        this.log = log;
    }

    public Logger getLog() {
        return log;
    }

    @LazyInjectOnce
    private I18nService i18nService;

    @LazyInjectOnce
    private VehicleErrorRecordService vehicleErrorRecordService;

    @LazyInjectOnce
    private AlertCenterService alertCenterService;

    @LazyInjectOnce
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Value("${sfe4j.quick-links.middle-platform}")
    private String platform;

    @Value("${sfe4j.quick-links.adapter}")
    private String adapter;

    @Value("${sfe4j.quick-links.hardware}")
    private String hardware;

    @Autowired
    private Sfe4jConfiguration sfe4jConfiguration;
    /**
     * 记录频率高的信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void trace(Integer siteId, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
//        sb.append("Site[").append(siteId).append("]: ");  trace 不用记录 site，已经分过目录了
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
        //MDC.put("siteId", Util.getSitePath(siteId,log.getName(), Level.TRACE,platform,adapter,hardware));
        //log.trace(resultMessage);
        //MDC.clear();
        DynamicLogger.trace(Util.getAsyncSitePath(siteId,log.getName(),Level.TRACE,platform,adapter,hardware),resultMessage);
    }

    /**
     * 记录小车频率高的信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void vehicleTrace(Integer siteId,String vehicleCode,String adapterType, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
     //   sb.append("Site[").append(siteId).append("]: ");   trace 不用记录 site，已经分过目录了
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getVehicleSitePath(siteId,vehicleCode,adapterType,log.getName(), Level.TRACE,platform,adapter,hardware));
//        log.trace(resultMessage);
//        MDC.clear();
        DynamicLogger.trace(Util.getAsyncVehicleSitePath(siteId,vehicleCode,adapterType,log.getName(), Level.TRACE,platform,adapter,hardware),resultMessage);
    }

    /**
     * 记录小车频率高的信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void vehicleDebug(Integer siteId,String vehicleCode,String adapterType, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
      //  sb.append("Site[").append(siteId).append("]: "); debug 不需要记录siteid，已经按目录分过了。
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getVehicleSitePath(siteId,vehicleCode,adapterType,log.getName(), Level.DEBUG,platform,adapter,hardware));
//        log.debug(resultMessage);
//        MDC.clear();
        DynamicLogger.debug(Util.getAsyncVehicleSitePath(siteId,vehicleCode,adapterType,log.getName(), Level.DEBUG,platform,adapter,hardware),resultMessage);
    }

    /**
     * 记录频率适中的过程信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void debug(Integer siteId, String format, Object... arguments) {
        debug(siteId, false, format,  arguments);
    }

    /**
     * 记录频率适中的过程信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void debug(Integer siteId,boolean flag, String format,   Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
//        sb.append("Site[").append(siteId).append("]: ");  文件中有，不需要重复打
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null, flag);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware));
//        log.debug(resultMessage);
//        MDC.clear();
        DynamicLogger.debug(Util.getAsyncSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware),resultMessage);
    }

    /**
     * 打印基本信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void info(Integer siteId, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
//        sb.append("Site[").append(siteId).append("]: "); 文件中有，不需要重复
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware));
//        log.info(resultMessage);
//        MDC.clear();
        DynamicLogger.debug(Util.getAsyncSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware),resultMessage);
    }

    /**
     * 打印警告信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void warn(Integer siteId, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("]: ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware));
//        log.warn(resultMessage);
//        MDC.clear();
        // WARN 不单独记录，而是记录一份到error，和一份到debug
        DynamicLogger.warn(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
    }


    /**
     * 记录WCS抛出错误异常
     *
     * @param siteId
     * @param e
     * @param format
     * @param arguments
     */
    public void errorOnly(Integer siteId, @NotNull Throwable e, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        String resultMessage = getWCSLogDTO(siteId, ft.getMessage(), e);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage, e);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
    }

    /**
     * 记录错误信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void error(Integer siteId, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("]: ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
    }

    /**
     * 记录错误信息,并打印堆栈
     * @param siteId
     * @param e
     * @param format
     * @param arguments
     */
    public void error(Integer siteId, Throwable e, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("]程序发生错误:");
        if (!IS_ELK_ENABLED_FOR_LOG) {
            sb.append("trackId:[").append(TrackIdManager.getTrackId()).append("]. ");
        }
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, e);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage, e);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
    }


    /**
     * 接口专用记录错误，不发送通报信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void apiError(Integer siteId, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("]接口调用错误:");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
    }

    /**
     * 接口专用记录错误，不发送通报信息
     *
     * @param siteId
     * @param e
     * @param format
     * @param arguments
     */
    public void apiError(Integer siteId, Throwable e, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("]接口调用错误:");
        if (!IS_ELK_ENABLED_FOR_LOG) {
            sb.append("trackId:[").append(TrackIdManager.getTrackId()).append("]. ");
        }
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, e);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage, e);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
    }

    /**
     * 接口专用过程记录，不发送通报信息
     *
     * @param siteId
     * @param format
     * @param arguments
     */
    public void apiDebug(Integer siteId, String format, Object... arguments) {
        FormattingTuple ft = MessageFormatter.arrayFormat(format, arguments);
        StringBuilder sb = new StringBuilder();
//        sb.append("Site[").append(siteId).append("]接口调用:");  文件名中有
        if (!IS_ELK_ENABLED_FOR_LOG) {
            sb.append("trackId:[").append(TrackIdManager.getTrackId()).append("]. ");
        }
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware));
//        log.debug(resultMessage);
//        MDC.clear();
        DynamicLogger.debug(Util.getAsyncSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware),resultMessage);
    }

    /**
     * classPath记录到info日志文件
     * @param siteId
     * @param format
     */
    public void classPathInfo(Integer siteId, String format){
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.INFO,platform,adapter,hardware));
//        log.info(format);
//        MDC.clear();
        //info统一到debug
        DynamicLogger.info(Util.getAsyncSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware),format);
    }

    private String getWCSLogDTO(Integer siteId, String desc, Throwable e) {
        return getWCSLogDTO(siteId, desc, e, false);
    }
    /**
     * 将完整类路径转换为包名缩写（每个包名部分保留首字母）、类名完整的格式
     *
     * @param fullClassName 完整类路径（如"com.example.MyClass"）
     * @return 转换后的字符串（如"c.e.MyClass"）
     */
    private static String abbreviatePackageName(String fullClassName) {
        if (fullClassName == null || fullClassName.isEmpty()) {
            return fullClassName;
        }

        // 查找最后一个点号的位置
        int lastDotIndex = fullClassName.lastIndexOf('.');

        // 如果没有点号，直接返回原字符串（只有类名）
        if (lastDotIndex == -1) {
            return fullClassName;
        }

        // 分割包名和类名
        String packagePath = fullClassName.substring(0, lastDotIndex);
        String className = fullClassName.substring(lastDotIndex + 1);

        // 处理包名部分：每个包名部分只保留首字母
        String[] packageParts = packagePath.split("\\.");
        StringBuilder abbreviatedPackage = new StringBuilder();

        for (int i = 0; i < packageParts.length; i++) {
            if (!packageParts[i].isEmpty()) {
                abbreviatedPackage.append(packageParts[i].charAt(0));
                if (i < packageParts.length - 1) {
                    abbreviatedPackage.append('.');
                }
            }
        }

        // 组合缩写后的包名和完整类名
        return abbreviatedPackage.toString() + "." + className;
    }

    private String getWCSLogDTO(Integer siteId, String desc, Throwable e, boolean flag) {
        if(!flag && commonSiteMemoryManager != null && siteId != null){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            CachedFormTemplate cachedFormTemplate = commonSiteMemory.getCachedFormTemplate("All");
            if(cachedFormTemplate != null && cachedFormTemplate.getFormTemplate() != null){
                flag = getSavePathLog(cachedFormTemplate.getFormTemplate());
            }
        }

        if(flag){
            StackTraceElement[] s = new Exception().getStackTrace();
            if(s != null){
                StringBuilder stringBuffer = new StringBuilder();
                for(int i = s.length-1;i > 1;i--){
                    StackTraceElement stackTraceElement = s[i];
                    String className = stackTraceElement.getClassName();
                    if(className.contains("com.dao")){
                        if(StringUtils.isEmpty(stringBuffer.toString())){
                            //第一个调用的mushiny的类
                            //记录类名
                            int index = className.lastIndexOf(".");
                            stringBuffer.append("CLASS[").append(className.substring(index+1));
                        }
                        stringBuffer.append(".").append(stackTraceElement.getMethodName())
                                .append(":").append(stackTraceElement.getLineNumber());
                    }
                }
                stringBuffer.append("],");
                String classCode = ObjectId.get().toString();
                desc = "CLASS["+classCode+"],"+desc;
                stringBuffer.append("code:[").append(classCode).append("]");
                classPathInfo(siteId,stringBuffer.toString());
                //desc = stringBuffer.toString()+desc;
            }
        }
        //desc = abbreviatePackageName(log.getName())+" - "+desc; TODO 缩短classname长度，是否又影响cpu
        desc = log.getName()+" - "+desc;
        if (IS_ELK_ENABLED_FOR_LOG) {
            String trackId = TrackIdManager.getTrackId();
            LogBaseDTO wcsLogDTO = new LogBaseDTO();
            wcsLogDTO.setAppName(PropertyKey.WCS_MODULE_NAME_KEY);
            wcsLogDTO.setSiteId(siteId);
            wcsLogDTO.setTrackingId(trackId);
            wcsLogDTO.setCallTime(DateUtil.formatDate(new Date()));
            wcsLogDTO.setDesc(desc);
            if (e != null) {
                wcsLogDTO.setExceptionStackTrace(Util.getExceptionInfo(e));
            }
            return JsonUtils.toJson(wcsLogDTO);
        } else {
            if (e != null) {
                StringBuffer sb = new StringBuffer();
                sb.append(log.getName()).append(" - ");
                sb.append("Site: [");
                sb.append(siteId);
                sb.append("] ");
                sb.append(desc);
                sb.append(" ");
                sb.append(e.getMessage());
                sb.append("\n");
                sb.append(Util.getExceptionInfo(e));
                return sb.toString();
            } else {
                return desc;
            }
        }

    }

    /**
     * 打印警告信息，记录vehicle错误日志
     *
     * @param siteId
     * @param vehicleCode
     * @param taskId
     * @param titleKey
     * @param detailKey
     * @param arguments
     */
    public void vehicleWarn(Integer siteId, String vehicleCode, String vehicleType, String vehicleModel, String locationId, String taskId, String titleKey, String detailKey, Object... arguments) {
        String detailValue = i18nService.getValueFromI18n(detailKey);
        String titleValue = i18nService.getValueFromI18n(titleKey);
        FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("] Vehicle[").append(vehicleCode).append("] taskId[")
                .append(taskId).append("]. ").append(titleValue).append(": ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware));
//        log.warn(resultMessage);
//        MDC.clear();
        DynamicLogger.warn(Util.getAsyncVehicleSitePath(siteId,vehicleCode,vehicleModel,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
        vehicleErrorRecordService.recordError(siteId, vehicleCode, vehicleType, vehicleModel, locationId, taskId, null, null, null, null, VehicleErrorType.SOFTWARE_ERR0R, titleKey, detailValue, arguments);
    }

    /**
     * 打印警告信息，记录vehicle错误日志，发送通报信息
     *
     * @param siteId
     * @param vehicleCode
     * @param taskId
     * @param titleKey
     * @param detailKey
     * @param arguments
     */
    public void vehicleWarnNotification(Integer siteId, String vehicleCode, String vehicleType, String vehicleModel, String locationId, String taskId, String titleKey, String detailKey, Object... arguments) {
        String detailValue = i18nService.getValueFromI18n(detailKey);
        String titleValue = i18nService.getValueFromI18n(titleKey);
        FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("] Vehicle[").append(vehicleCode).append("] taskId[")
                .append(taskId).append("]. ").append(titleValue).append(": ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.DEBUG,platform,adapter,hardware));
//        log.warn(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
        vehicleErrorRecordService.recordError(siteId, vehicleCode, vehicleType, vehicleModel, locationId, taskId, null, null, null, null, VehicleErrorType.SOFTWARE_ERR0R, titleKey, detailKey, arguments);
        String key = "S" + siteId + "_M" + DigestUtils.md5DigestAsHex(tmpDetail.getBytes());
        // 300秒配置
//        if (null == messageQueue.putIfAbsent(key, "", 300, TimeUnit.SECONDS)) {
//            problemHandlingService.saveProblemHandling(siteId, vehicleType, vehicleCode, taskId, titleKey, detailKey, arguments);
//        }
    }

    /**
     * vehicle错误信息收集专用，只收集vehicle错误日志
     *
     * @param siteId
     * @param vehicleCode
     * @param taskId
     * @param titleKey
     * @param detailKey
     * @param arguments
     */
    public void vehicleErrorOnly(Integer siteId, String vehicleCode, String vehicleType, String vehicleModel, String locationId, String taskId, String titleKey, String detailKey, Object... arguments) {
        String detailValue = i18nService.getValueFromI18n(detailKey);
        String titleValue = i18nService.getValueFromI18n(titleKey);
        FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("] Vehicle[").append(vehicleCode).append("] taskId[")
                .append(taskId).append("]. ").append(titleValue).append(": ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
        vehicleErrorRecordService.recordError(siteId, vehicleCode, vehicleType, vehicleModel, locationId, taskId, null, null,  null, null, VehicleErrorType.SOFTWARE_ERR0R, titleKey, detailKey, arguments);
    }

    /**
     * vehicle软件错误信息收集专用，同时发送通报信息
     *
     * @param siteId
     * @param titleKey
     * @param detailKey
     * @param arguments
     */
    public void vehicleErrorNotification(Integer siteId,String taskId,String vehicleCode,String vehicleType, String vehicleModel,String titleKey,String detailKey, Object... arguments) {
        String detailValue = i18nService.getValueFromI18n(detailKey);
        String titleValue = i18nService.getValueFromI18n(titleKey);
        FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("]: ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
        String key = "S" + siteId + "_M" + DigestUtils.md5DigestAsHex(tmpDetail.getBytes());
        //记录到系统告警日志
        String code = AlertErrorCode.getCode(titleKey);
        //todo
        AlertType alertType = alertCenterService.switchAlertType(titleKey);
        alertCenterService.recordAlertCenter(alertType, ErrorLevel.ERROR,null,taskId,vehicleCode,vehicleType,vehicleModel,siteId,code,titleKey,detailKey, AlertItemType.SYSTEM,arguments);
    }

    public void taskErrorNotification(PathActionTask pathActionTask, String errorCode,
                                      String errorName, String format, Object... arguments) {
        Integer         siteId        = pathActionTask.getSiteId();
        FormattingTuple ft            = MessageFormatter.arrayFormat(format, arguments);
        String          tmpDetail     = "Site[" + siteId + "]: " + ft.getMessage();
        String          resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId, log.getName(), Level.ERROR, platform, adapter, hardware));
//        log.error(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
        alertCenterService.recordAlertCenter(AlertType.TASK_ALERT, ErrorLevel.ERROR, null,
                pathActionTask.getTaskId(), pathActionTask.getVehicleCode(), pathActionTask.getVehicleType(),
                pathActionTask.getVehicleModel(), siteId, errorCode, errorName, format, AlertItemType.SYSTEM, arguments);
    }

    /**
     * vehicle软件错误信息收集专用，同时发送通报信息
     *
     * @param siteId
     * @param titleKey
     * @param detailKey
     * @param arguments
     */
    public void vehicleWarningNotification(Integer siteId,String taskId,String vehicleCode,String vehicleType, String vehicleModel,String titleKey,String detailKey, Object... arguments) {
        String detailValue = i18nService.getValueFromI18n(detailKey);
        String titleValue = i18nService.getValueFromI18n(titleKey);
        FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("]: ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.WARN,platform,adapter,hardware));
//        log.error(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
        String key = "S" + siteId + "_M" + DigestUtils.md5DigestAsHex(tmpDetail.getBytes());
        //记录到系统告警日志
        String code = AlertErrorCode.getCode(titleKey);
        //todo
        AlertType alertType = alertCenterService.switchAlertType(titleKey);
        alertCenterService.recordAlertCenter(alertType, ErrorLevel.WARN,null,taskId,vehicleCode,vehicleType,vehicleModel,siteId,code,titleKey,detailKey, AlertItemType.SYSTEM,arguments);
    }

    /**
     * 硬件vehicle错误信息收集专用，会记录到vehicle错误日志
     *
     * @param siteId
     * @param vehicleCode
     * @param taskId
     * @param titleKey
     * @param detailKey
     * @param arguments
     */
    public VehicleErrorRecord vehicleHardWareError(Integer siteId, String vehicleCode, String vehicleType, String vehicleModel, String locationId, String taskId, String errorCode, Integer errorStatus, Map<String,String> errData, Integer step, String titleKey, String detailKey, Object... arguments) {
        String detailValue = i18nService.getValueFromI18n(detailKey);
        String titleValue = i18nService.getValueFromI18n(titleKey);
        FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, arguments);
        StringBuilder sb = new StringBuilder();
        sb.append("Site[").append(siteId).append("] Vehicle[").append(vehicleCode).append("] taskId[")
                .append(taskId).append("]. ").append(titleValue).append(": ");
        String tmpDetail = sb.append(ft.getMessage()).toString();
        String resultMessage = getWCSLogDTO(siteId, tmpDetail, null);
//        MDC.put("siteId", Util.getSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware));
//        log.error(resultMessage);
//        MDC.clear();
        DynamicLogger.error(Util.getAsyncSitePath(siteId,log.getName(),Level.ERROR,platform,adapter,hardware),resultMessage);
        VehicleErrorRecord vehicleErrorRecord = vehicleErrorRecordService.recordError(siteId, vehicleCode, vehicleType, vehicleModel, locationId, taskId, errorCode, errorStatus, errData, step, VehicleErrorType.HARDWARE_ERROR, titleKey, detailKey, arguments);
        return vehicleErrorRecord;
    }


    /**
     * 根据key获取参数对应的值,无则返回默认值
     *
     * @param
     * @return
     */
    private boolean getSavePathLog(FormTemplate formTemplate) {
        if(formTemplate == null){
            return false;
        }
        Object originalValue = formTemplate.getKeyValue().get("savePathLog");
        if (originalValue == null) {
            return false;
        }
        if (originalValue instanceof Boolean) {
            return (Boolean)originalValue;
        }
        return false;
    }

}
