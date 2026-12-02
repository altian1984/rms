package com.dao.common;

import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.common.log.RMSLogService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.entity.TemplateConstant;
import com.dao.template.service.FormTemplateService;
import com.dao.util.DateUtil;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/06/22
 */
@Slf4j
@Component
@EnableAsync
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT30S")
public class ScheduleTaskService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog( RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private DataPeriodService dataPeriodService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private IdleHoursStrategyService idleHoursStrategyService;
    /**
     * 20分钟
     */
    private static final String TWENTY_MIN = "PT20M";

    private static final String THIRTY_MIN = "PT30M";


    /**
     * 55秒
     */
    private static final String FIFTEEN_SECOND = "PT55S";

    private static final String SIXTY_SECOND = "PT60S";


    /**
     * 间隔30分钟发送问题提醒邮件
     */
    @Async
    @Scheduled(cron = "0 0/30 * * * ?")
    public void sendProblemRemindEmail(){
        Set<Integer> siteIds = mapService.getActiveMapSiteId();
        if (CollectionUtils.isEmpty(siteIds)) {
            return;
        }
        String timeZoneId;
        String sendHealthReportTime ;
        //先算好时间 去除单个项目时间处理过长导致其他任务时间不匹配问题
        Map<Integer,String> clientTimeMap = new HashMap<>();
        for (Integer siteId : siteIds) {
            timeZoneId = formTemplateService.getParamValue(siteId, "All", TemplateConstant.CLIENT_TIMEZONE_ID, "");
            String nowClientTime = DateUtil.getZoneTime(new Date(), "HH:mm", timeZoneId);
            clientTimeMap.put(siteId,nowClientTime);
        }
        for (Integer siteId : siteIds) {
            String dataPeriodBackUpTime = formTemplateService.getParamValue(siteId, "All", "data_period_back_up_time","02:00");
            String clearBackUpDataTime = formTemplateService.getParamValue(siteId, "All", "clear_back_up_data_time","02:30");

            timeZoneId = formTemplateService.getParamValue(siteId, "All", TemplateConstant.CLIENT_TIMEZONE_ID, "");
//            nowClientTime = DateUtil.getZoneTime(new Date(), "HH:mm", timeZoneId);
//            rmsLogService.info(siteId,"开始检测设定时区时间:[{}]",nowClientTime);
//            sendHealthReportTime=formTemplateService.getParamValue(siteId,"All", TemplateConstant.SEND_HEALTH_EMAIL_TIME, "07:00");

//            //发动问题提醒邮件
//            problemRemindEmailService.sendProblemRemindEmail(siteId);

            //发送健康报告
//            if (nowClientTime.equals(sendHealthReportTime)){
//                vehicleHealthEmailService.sendHealthEmail(siteId);
//            }
            String clientTime = clientTimeMap.get(siteId);
            //进行数据的归档
            if (clientTime.equals(dataPeriodBackUpTime)){
                dataPeriodService.dataPeriodBackUp(siteId);
            }

            //进行归档数据的删除
            if (clientTime.equals(clearBackUpDataTime)){
                dataPeriodService.clearBackUpData(siteId);
            }
        }
    }


    /**
     * 统计vehicle空闲比的数量(默认1分钟执行1次)
     */
    @Async
    @Scheduled(cron = "0 */1 * * * ?")
    public void statisticsVehicleStandbyPercent() {
        if (!commonSiteMemoryManager.isSystemLock()){
            return;
        }
        Set<Integer> siteIdList = mapService.getActiveMapSiteId();
        if (!CollectionUtils.isEmpty(siteIdList)) {
            for (Integer siteId : siteIdList) {
                idleHoursStrategyService.statisticsVehicleStandbyPercent(siteId);
            }
        }
    }
}
