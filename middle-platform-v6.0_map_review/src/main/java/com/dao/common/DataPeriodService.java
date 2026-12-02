package com.dao.common;

import com.dao.metrics.MetricsTime;
import com.dao.orderpool.TaskOrderHistory;
import com.dao.station.StationTaskHistory;
import com.dao.traffic.PathActionTask;
import com.mongodb.client.result.DeleteResult;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertCenterHistory;
import com.dao.alert.repository.AlertCenterHistoryRepository;
import com.dao.common.log.RMSLogService;
import com.dao.entity.path.TaskStatus;
import com.dao.load.LoadCirculationRecord;
import com.dao.load.LoadCirculationRecordHistory;
import com.dao.load.LoadCirculationRecordHistoryRepository;
import com.dao.matrixMap.entity.MapHistory;
import com.dao.orderpool.TaskOrder;
import com.dao.sso.entity.Log;
import com.dao.sso.repository.LogRepository;
import com.dao.station.StationTask;
import com.dao.statistic.entity.VehicleStatusRecord;
import com.dao.task.entity.VehicleTaskDataHistory;
import com.dao.tasklog.TaskLog;
import com.dao.tasklog.TaskLogHistoryRepository;
import com.dao.tasklog.TaskLogRepository;
import com.dao.template.entity.TemplateConstant;
import com.dao.template.service.FormTemplateService;
import com.dao.util.Util;
import com.dao.vehicle.entity.VehicleErrorRecord;
import com.dao.vehicle.entity.VehicleErrorRecordHistory;
import com.dao.vehicle.repository.VehicleErrorRecordHistoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.*;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/10/20
 */

@Service
@Slf4j
public class DataPeriodService {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private TaskLogRepository taskLogRepository;

    @Autowired
    private TaskLogHistoryRepository taskLogHistoryRepository;

    @Autowired
    private AlertCenterHistoryRepository alertCenterHistoryRepository;

    @Autowired
    private LoadCirculationRecordHistoryRepository loadCirculationRecordHistoryRepository;

    @Autowired
    private VehicleErrorRecordHistoryRepository vehicleErrorRecordHistoryRepository;

    @Autowired
    private LogRepository logRepository;

    private final static Integer LIMIT_COUNT = 10000;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog( RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     * 定期清理备份数据
     */
    public void clearBackUpData(Integer siteId) {
        rmsLogService.info(siteId, "开始定期清理备份数据");
        Integer number;
        LocalDateTime date = this.getLocalDateMonthAgo(siteId);

        number = taskLogHistoryRepository.deleteAllBySiteIdAndCreateTimeBefore(siteId, date);
        rmsLogService.info(siteId,"本次清理备份数据条数,taskLogHistory:{}",number);

        number = alertCenterHistoryRepository.deleteAllBySiteIdAndCreateTimeBefore(siteId, date);
        rmsLogService.info(siteId,"本次清理备份数据条数,alertCenterHistory:{}",number);

        number = loadCirculationRecordHistoryRepository.deleteAllBySiteIdAndCreateTimeBefore(siteId, date);
        rmsLogService.info(siteId,"本次清理备份数据条数,loadCirculationRecordHistory:{}",number);

        number = vehicleErrorRecordHistoryRepository.deleteAllBySiteIdAndCreateTimeBefore(siteId, date);
        rmsLogService.info(siteId,"本次清理备份数据条数,vehicleErrorRecordHistory:{}",number);


    }

    private void controllerLogBackUp(Integer siteId,Date date){
        try {
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("updatetime").lte(date);
            Query query = new Query(criteria);
            DeleteResult writeResult = mongoTemplate.remove(query, Log.class);
            rmsLogService.info(siteId,"本次删除接口记录数据条数:{}",writeResult.getDeletedCount());
        }catch (Exception e){
            rmsLogService.error(siteId,"备份接口日志失败;{}", Util.getExceptionInfo(e));
        }
    }

    private void deleteTaskHistory(Integer siteId,LocalDateTime dateTime){
        try {
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("updateTime").lte(dateTime);
            Query query = new Query(criteria);
            DeleteResult writeResult = mongoTemplate.remove(query, PathActionTask.class);
            rmsLogService.info(siteId,"本次删除历史任务数据条数:{}",writeResult.getDeletedCount());
            DeleteResult deleteResult = mongoTemplate.remove(query, VehicleTaskDataHistory.class);
            rmsLogService.info(siteId,"本次删除历史任务data数据条数:{}",deleteResult.getDeletedCount());
        }catch (Exception e){
            rmsLogService.error(siteId,"删除任务数据失败;{}", Util.getExceptionInfo(e));
        }
    }

    private void deleteOrderHistory(Integer siteId,LocalDateTime dateTime){
        try {
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("updateTime").lte(dateTime.toInstant(ZoneOffset.of("+8")).toEpochMilli());
            Query query = new Query(criteria);
            DeleteResult writeResult = mongoTemplate.remove(query, TaskOrderHistory.class);
            rmsLogService.info(siteId,"本次删除历史订单数据条数:{}",writeResult.getDeletedCount());
            DeleteResult deleteResult = mongoTemplate.remove(query, StationTaskHistory.class);
            rmsLogService.info(siteId,"本次删除历史站点任务数据条数:{}",deleteResult.getDeletedCount());
        }catch (Exception e){
            rmsLogService.error(siteId,"删除任务数据失败;{}", Util.getExceptionInfo(e));
        }
    }

    private void deleteVehicleStatusRecord(Integer siteId,LocalDateTime dateTime){
        try {
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("timeStamp").lte(dateTime.toInstant(ZoneOffset.of("+8")).toEpochMilli());
            Query query = new Query(criteria);
            mongoTemplate.remove(query, VehicleStatusRecord.class);
        }catch (Exception e){
            rmsLogService.error(siteId,"删除小车状态报表失败;{}", Util.getExceptionInfo(e));
        }
    }

    private void deleteMetricsRecord(Integer siteId){
        try {
            Integer value = formTemplateService.getParamValue(siteId, "All", "metricsRecordBackUpHour", 24);
            long time = value*60*60*1000;
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("time").lte(System.currentTimeMillis()-time);
            Query query = new Query(criteria);
            mongoTemplate.remove(query, MetricsTime.class);
        }catch (Exception e){
            rmsLogService.error(siteId,"删除性能监控记录失败;{}", Util.getExceptionInfo(e));
        }
    }

    private void deleteMapHistory(Integer siteId,LocalDateTime dateTime){
        try {
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("editedDate").lte(dateTime);
            Query query = new Query(criteria);
            DeleteResult writeResult = mongoTemplate.remove(query, MapHistory.class);
            rmsLogService.info(siteId,"本次删除地图历史数据条数:{}",writeResult.getDeletedCount());
        }catch (Exception e){
            rmsLogService.error(siteId,"删除删除地图历史失败;{}", Util.getExceptionInfo(e));
        }
    }

    /**
     * 定期备份数据
     */
    public void dataPeriodBackUp(Integer siteId) {
        Date date;
        rmsLogService.info(siteId, "开始定期备份数据");
        date = this.getDayAgo(siteId);
        rmsLogService.info(siteId,"备份开始时间为{}", date.toString());
//        Criteria criteria = this.getCriteria(siteId, date);
        Instant instant = date.toInstant();
        ZoneId zoneId = ZoneId.systemDefault();
        LocalDateTime localDateTime = instant.atZone(zoneId).toLocalDateTime();
        this.taskLogBackUp(siteId, date);
        this.alertCenterBackUp(siteId,date);
        this.loadCirculationRecordBackUp(siteId, localDateTime);
        this.vehicleErrorRecordBackUp(siteId,date);
        this.controllerLogBackUp(siteId,date);

        this.deleteTaskHistory(siteId,localDateTime);
        this.deleteOrderHistory(siteId,localDateTime);
        this.deleteMapHistory(siteId,localDateTime);
        this.deleteVehicleStatusRecord(siteId,localDateTime);
        this.deleteMetricsRecord(siteId);
    }


    /**
     * 告警中心备份
     * @param siteId
     * @param date
     */
    public void alertCenterBackUp(Integer siteId, Date date){
        try {
            date = getTaskDayAgo(siteId);
            Class<AlertCenter> clazz = AlertCenter.class;
            List<AlertCenter> alertCenterList;
            List<AlertCenterHistory> alertCenterHistoryList;
            AlertCenterHistory alertCenterHistory = null;
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("createTime").lte(date);
            Query query = new Query(criteria);
            Integer count = this.getCount(query, clazz);
            List<Integer> startIntList = this.getStartIntList(count);
            query.limit(LIMIT_COUNT);
            for (Integer integer : startIntList) {
                query.skip(0);
                alertCenterList = mongoTemplate.find(query, clazz);
                alertCenterHistoryList = new ArrayList<>();
                for (AlertCenter alertCenter : alertCenterList) {
                    alertCenterHistory = new AlertCenterHistory();
                    BeanUtils.copyProperties(alertCenter, alertCenterHistory);
                    alertCenterHistoryList.add(alertCenterHistory);
                }
                alertCenterHistoryRepository.saveAll(alertCenterHistoryList);
                DeleteResult writeResult = mongoTemplate.remove(query, clazz);
                rmsLogService.info(siteId,"AlertCenter中本次删除的数据条数为:[{}]", writeResult.getDeletedCount());
            }
        } catch (Exception e){
            rmsLogService.error(siteId, e, "AlertCenter,进行备份时发生异常");
        }
    }

    /**
     * 载具流转备份
     * @param siteId
     * @param date
     */
    public void loadCirculationRecordBackUp(Integer siteId, LocalDateTime date){
        try {
            Class<LoadCirculationRecord> clazz = LoadCirculationRecord.class;
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("createTime").lte(date);
            Query query = new Query(criteria);
            DeleteResult writeResult = mongoTemplate.remove(query, clazz);
            rmsLogService.info(siteId,"LoadCirculationRecord中本次删除的数据条数为:[{}]", writeResult.getDeletedCount());
        } catch (Exception e){
            rmsLogService.error(siteId, e, "LoadCirculationRecord,进行备份时发生异常");
        }
    }

    /**
     * 车辆故障查询备份
     * @param siteId
     * @param date
     */
    public void vehicleErrorRecordBackUp(Integer siteId, Date date){
        try {
            Class<VehicleErrorRecord> clazz = VehicleErrorRecord.class;
            List<VehicleErrorRecord> vehicleErrorRecordList;
            List<VehicleErrorRecordHistory> vehicleErrorRecordHistoryList;
            VehicleErrorRecordHistory vehicleErrorRecordHistory = null;
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("createTime").lte(date);
            Query query = new Query(criteria);
            Integer count = this.getCount(query, clazz);
            List<Integer> startIntList = this.getStartIntList(count);
            query.limit(LIMIT_COUNT);
            for (Integer integer : startIntList) {
                query.skip(0);
                vehicleErrorRecordList = mongoTemplate.find(query, clazz);
                vehicleErrorRecordHistoryList = new ArrayList<>();
                for (VehicleErrorRecord vehicleErrorRecord : vehicleErrorRecordList) {
                    vehicleErrorRecordHistory = new VehicleErrorRecordHistory();
                    BeanUtils.copyProperties(vehicleErrorRecord, vehicleErrorRecordHistory);
                    vehicleErrorRecordHistoryList.add(vehicleErrorRecordHistory);
                }
                vehicleErrorRecordHistoryRepository.saveAll(vehicleErrorRecordHistoryList);
                DeleteResult writeResult = mongoTemplate.remove(query, clazz);
                rmsLogService.info(siteId,"VehicleErrorRecord中本次删除的数据条数为:[{}]", writeResult.getDeletedCount());
            }
        } catch (Exception e){
            rmsLogService.error(siteId, e, "VehicleErrorRecord,进行备份时发生异常");
        }
    }

    /**
     * 任务日志备份
     * @param siteId
     * @param date
     */
    public void taskLogBackUp(Integer siteId, Date date){
        try {
            date = getTaskDayAgo(siteId);
            Class<TaskLog> clazz = TaskLog.class;
            Criteria criteria = Criteria.where("siteId").is(siteId);
            criteria.and("createTime").lte(date);
            Query query = new Query(criteria);
            DeleteResult writeResult = mongoTemplate.remove(query, clazz);
            rmsLogService.info(siteId,"TaskLog中本次删除的数据条数为:[{}]", writeResult.getDeletedCount());
//            Integer count = this.getCount(query, clazz);
//            List<Integer> startIntList = this.getStartIntList(count);
//            query.limit(LIMIT_COUNT);
//            for (Integer integer : startIntList) {
//                query.skip(0);
//                taskLogList = mongoTemplate.find(query, clazz);
//                taskLogHistoryList = new ArrayList<>();
//                for (TaskLog taskLog : taskLogList) {
//                    taskLogHistory = new TaskLogHistory();
//                    BeanUtils.copyProperties(taskLog, taskLogHistory);
//                    taskLogHistoryList.add(taskLogHistory);
//                }
//                taskLogHistoryRepository.saveAll(taskLogHistoryList);
//
//            }
        } catch (Exception e){
            rmsLogService.error(siteId, e, "TaskLog,进行备份时发生异常");
        }
    }




    /**
     * 获取之前的日期,单位:天
     *
     * @return
     */
    private Date getDayAgo(Integer siteId) {
        Integer amount = -7;
        Integer value = formTemplateService.getParamValue(siteId, null, TemplateConstant.DATA_BACKUP_PERIOD, 7);
        if (value != null) {
            amount = -value;
        }
        Calendar start = Calendar.getInstance();
        start.add(Calendar.DAY_OF_MONTH, amount);
        return start.getTime();
    }

    /**
     * 获取之前的日期,单位:天
     *
     * @return
     */
    private Date getTaskDayAgo(Integer siteId) {
        Integer amount = -7;
        Integer value = formTemplateService.getParamValue(siteId, null, TemplateConstant.taskLogAndAlertPeriodDay, 7);
        if (value != null) {
            amount = -value;
        }
        Calendar start = Calendar.getInstance();
        start.add(Calendar.DAY_OF_MONTH, amount);
        return start.getTime();
    }

    /**
     * 获取之前的日期,单位:天
     *
     * @return
     */
    private LocalDateTime getLocalDateDayAgo(Integer siteId) {
        Integer amount = 7;
        Integer value = formTemplateService.getParamValue(siteId,null, TemplateConstant.DATA_BACKUP_PERIOD, 7);
        if (value != null) {
            amount = value;
        }
        return LocalDateTime.now().minusDays(amount);
    }

    /**
     * 获取之前的日期,单位:月
     *
     * @return
     */
    private Date getMonthAgo(Integer siteId) {
        int amount = -3;
        Integer value = formTemplateService.getParamValue(siteId, null, TemplateConstant.DATA_BACKUP_PERIOD, 3);
        if (value != null) {
            amount = -value;
        }
        Calendar start = Calendar.getInstance();
        start.add(Calendar.MONTH, amount);
        return start.getTime();
    }

    /**
     * 获取之前的日期,单位:月
     *
     * @return
     */
    private LocalDateTime getLocalDateMonthAgo(Integer siteId) {
        Integer amount = 3;
        Integer value = formTemplateService.getParamValue(siteId, null, TemplateConstant.DATA_BACKUP_PERIOD, 3);
        if (value != null) {
            amount = value;
        }
        return LocalDateTime.now().minusMonths(amount);
    }


    /**
     * 获取数据的总条数
     *
     * @param query
     * @param clazz
     * @return
     */
    private Integer getCount(Query query, Class<?> clazz) {
        Long count = mongoTemplate.count(query, clazz);
        return count.intValue();
    }

    /**
     * 获取分页后的所有的起始条数
     *
     * @param count
     * @return
     */
    private List<Integer> getStartIntList(Integer count) {
        List<Integer> integerList = new ArrayList<>();
        Integer temp = 0;
        temp = count % LIMIT_COUNT;
        Integer pageSize = count / LIMIT_COUNT;
        if (temp == 0 && count >= LIMIT_COUNT) {
            pageSize = pageSize - 1;
        }
        Integer startNum;
        for (Integer integer = 0; integer <= pageSize; integer++) {
            startNum = integer * LIMIT_COUNT;
            integerList.add(startNum);
        }
        return integerList;
    }

    /**
     * 获取一个通用的查询的mustCriteria
     *
     * @param siteId
     * @param date
     * @return
     */
    private Criteria getCriteria(Integer siteId, Date date) {
        Criteria mustCriteria = new Criteria();
        mustCriteria.and("siteId").is(siteId);
        mustCriteria.and("updateTime").lte(date);
        return mustCriteria;
    }
}
