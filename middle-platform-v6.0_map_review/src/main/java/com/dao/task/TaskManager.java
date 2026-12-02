package com.dao.task;



import com.dao.common.lock.LockStationValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.station.StationStopDTO;
import com.dao.statistic.entity.StationHistoryReport;
import com.dao.statistic.repository.StationHistoryReportRepository;
import com.dao.task.entity.*;
import com.dao.traffic.PathActionTask;
import com.dao.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * @author wangrifeng
 * @description: 任务生命周期执行管理
 * @date 2020/10/20
 */

@Component
@Slf4j
public class TaskManager {


    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private AbstractTaskPoolHandler abstractTaskPoolHandler;

    @Autowired
    private TaskStrategyService taskStrategyService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private StationHistoryReportRepository stationHistoryReportRepository;

    public TaskPoolHandler taskPoolHandler(CommonSiteMemory commonSiteMemory){
        String item = null;
        if(commonSiteMemory != null){
            TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
            if(taskHoursStrategy != null && taskHoursStrategy.getTaskBaseStrategyValue() != null){
                item = taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType();
            }
        }
        TaskPoolHandler taskPoolHandler = SpringUtil.getBeanByName(Constant.VEHICLE_TASK_POOL+item, TaskPoolHandler.class);
        if(taskPoolHandler == null){
            taskPoolHandler = abstractTaskPoolHandler;
        }
        return taskPoolHandler;
    }

    public void doPrepareLoop(Integer siteId) {
        // 此处进行判断是否可锁,并进行生命周期的流程
        if (commonSiteMemoryManager.isSystemLock()){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            taskPoolHandler(commonSiteMemory).doPrepare(commonSiteMemory);
        }
    }

    public void doExecuteLoop(Integer siteId) {

        if (commonSiteMemoryManager.isSystemLock()) {
            try {
                //TODO 将site所以任务集合或者每个site起一个线程
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                List<VehicleTask> vehicleTaskList = commonSiteMemory.getAllExecuteTaskList();
                Layout layout = mapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
                Map<String,Station> stationMap = MatrixMapUtil.getAllStations(layout);
                Map<String,Long> stationTask = new HashMap<>();
                for (VehicleTask vehicleTask : vehicleTaskList) {
                    //统计下站点任务的在途数量
                    Station station = getTaskStation(vehicleTask,commonSiteMemory,stationMap);
                    if(station != null){
                        Long count = stationTask.get(station.getCode());
                        if(count == null){
                            count = 0L;
                        }
                        stationTask.put(station.getCode(),count+1);
                    }
                    commonSiteMemory.getTaskFailedReasons().remove(vehicleTask.getTaskId());
                    taskPoolHandler(commonSiteMemory).doExecute(vehicleTask.getSiteId(), vehicleTask.getTaskId(), commonSiteMemory);
                }
                if(!CollectionUtils.isEmpty(stationMap)){
                    for(Station station : stationMap.values()){
                        StationStopDTO stationStopDTO = getStationStopDTO(commonSiteMemory,station.getCode());
                        Long count = stationTask.get(station.getCode());
                        if(count == null){
                            count = 0L;
                        }
                        if(count > stationStopDTO.getMaxInTransit()){
                            stationStopDTO.setMaxInTransit(count.intValue());
                        }
                    }
                }
            } catch (Throwable e) {
                rmsLogService.errorOnly(siteId, e, "Task Execute 阶段轮询线程出错[{}]", e.getMessage());
            }
        }
    }

    public StationStopDTO getStationStopDTO(CommonSiteMemory commonSiteMemory, String stationCode){
        StationStopDTO stationStopDTO = commonSiteMemory.getStationStopDTOMap().get(stationCode);
        if(stationStopDTO == null){
            stationStopDTO = new StationStopDTO();
            stationStopDTO.setStationCode(stationCode);
        }
        LocalDateTime nowTime = LocalDateTime.now();
        LocalDateTime lastTime = nowTime.plusHours(-1);
        String period = DateUtil.format(nowTime,"yyyy-MM-dd HH");
        String lastPeriod = DateUtil.format(lastTime,"yyyy-MM-dd HH");
        StationHistoryReport stationHistoryReport = null;
        if(!period.equals(stationStopDTO.getPeriod())){
            if(lastPeriod.equals(stationStopDTO.getPeriod())){
                stationStopDTO.setLastHourCount(stationStopDTO.getNowHourCount());
                stationStopDTO.setLastArriveTime(stationStopDTO.getNowArriveTime());
                stationStopDTO.setLastStayTime(stationStopDTO.getNowStayTime());
                stationStopDTO.setLastStopTime(stationStopDTO.getNowStopTime());
                //统计数据 当前时间一小时到现在
                DateTimeFormatter d = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                String format = d.format(lastTime);
                LocalDateTime startTime = LocalDateTime.parse(format,d);
                LocalDateTime endTime = startTime.plusHours(1);
                stationHistoryReport = new StationHistoryReport(commonSiteMemory.getSiteId(),stationStopDTO);
                stationHistoryReport.setStartTime(startTime);
                stationHistoryReport.setEndTime(endTime);
            }else{
                stationStopDTO.setLastHourCount(0);
                stationStopDTO.setLastArriveTime(0);
                stationStopDTO.setLastStayTime(0);
                stationStopDTO.setLastStopTime(0);
            }
            stationStopDTO.setPeriod(period);
            stationStopDTO.setNowHourCount(0);
            stationStopDTO.setNowArriveTime(0);
            stationStopDTO.setNowStayTime(0);
            stationStopDTO.setNowStopTime(0);
            stationStopDTO.setMaxStopTime(0);
            stationStopDTO.setMinStopTime(0);
            stationStopDTO.setMaxVehicleCount(0);
            stationStopDTO.setStationNoVehicleTime(0);
            stationStopDTO.setLeaveStationTimeStamp(0);
            stationStopDTO.setArriveStationTimeStamp(0);
            stationStopDTO.setMaxInTransit(0);
            stationStopDTO.setNoInTransitTime(0);
        }
        if(stationHistoryReport != null){
            stationHistoryReportRepository.save(stationHistoryReport);
        }
        commonSiteMemory.getStationStopDTOMap().put(stationCode,stationStopDTO);
        return commonSiteMemory.getStationStopDTOMap().get(stationCode);
    }

    public Station getTaskStation(VehicleTask vehicleTask,CommonSiteMemory commonSiteMemory,Map<String,Station> stationMap){
        PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
        if(pathActionTask != null){
            String paramKey = pathActionTask.getParamKey();
            String stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
            Map<String,Object> params = vehicleTask.getActualTarget();
            if(params.get(stepResourceType) != null){
                String type = String.valueOf(params.get(stepResourceType));
                if (ParamType.STATION.toString().equals(type)) {
                    String stepResource = Constant.stepTargetResource+"-"+paramKey;
                    String resource = String.valueOf(params.get(stepResource));
                    Station station = stationMap.get(resource);
                    if(station != null){
                        LockStationValue lockStationValue = commonSiteMemory.getStationLockMap().get(station.getCode());
                        if(lockStationValue == null || lockStationValue.getArriveStationVehicles() == null || !lockStationValue.getArriveStationVehicles().contains(Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()))){
                            return station;
                        }
                    }
                }
            }
        }
        return null;
    }
}
