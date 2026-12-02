package com.dao.statistic.service;

import com.dao.common.log.RMSLogService;
import com.dao.entity.load.LoadType;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.load.LoadService;
import com.dao.load.MonitorLoadDTO;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.statistic.dto.DashboardDataDTO;
import com.dao.statistic.dto.DashboardVehiclePowerDTO;
import com.dao.statistic.dto.ReportFormParamDTO;
import com.dao.statistic.dto.TaskDetailDTO;
import com.dao.task.dto.PathTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskDataHistory;
import com.dao.translate.I18nService;
import com.dao.util.DatePatternEnum;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;

@Slf4j
@Service
public class DashboardService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private ReportFormService reportFormService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    private Map<String, Long> blockTimeMap = new NullSafeConcurrentMap<>();

    /**
     * 获取首页仪表盘需要的数据
     *
     * @param siteId
     */
    public DashboardDataDTO getInstrumentData(Integer siteId,String startTime,String endTime) {

        Map<String, Map<TaskStatus, Integer>> vehicleTypeMap = new HashMap<>();
        Map<VehicleStatus, Integer> vehicleStatusMap = new HashMap<>();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        //统计任务类型及任务状态
        List<VehicleTask> taskList;
        taskList = commonSiteMemory.getAllPipelineTaskList();
        this.processInstrumentTaskList(taskList, vehicleTypeMap);
        taskList = commonSiteMemory.getAllExecuteTaskList();
        this.processInstrumentTaskList(taskList, vehicleTypeMap);


        Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        DashboardVehiclePowerDTO vehiclePowerDTO = new DashboardVehiclePowerDTO();
        VehicleStatus vehicleStatus;
        Integer vehicleStatusNumber = null;
        List<VehicleStatus> vehicleStatuses = Arrays.asList(VehicleStatus.values());
        for (VehicleStatus status : vehicleStatuses){
            vehicleStatusMap.put(status, null);
        }
        if (null != vehicleInfoMap && !CollectionUtils.isEmpty(vehicleInfoMap)) {
            Iterator<Map.Entry<String, VehicleInfo>> iterator= vehicleInfoMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, VehicleInfo> entry = iterator.next();
                VehicleInfo vehicleInfo = entry.getValue();
                if (!siteId.equals(vehicleInfo.getSiteId())) {
                    continue;
                }
                //统计agv电量
                if (vehicleInfo != null) {
                    countAgvPower(vehiclePowerDTO, vehicleInfo);
                }
                //统计agv的状态
                VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                if (vehicleWorkStatusDTO != null) {
                    vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
                    vehicleStatusNumber = vehicleStatusMap.get(vehicleStatus);
                    if (vehicleStatusNumber == null) {
                        vehicleStatusMap.put(vehicleStatus, 1);
                    } else {
                        vehicleStatusNumber = vehicleStatusNumber + 1;
                        vehicleStatusMap.put(vehicleStatus, vehicleStatusNumber);
                    }
                }
            }
        }

        //统计任务数量
        //如果系统传递了 起止时间则用前端参数
        LocalDateTime endDateTime = LocalDateTime.now();
        LocalDateTime startDateTime = endDateTime.minusHours(8L).minusMinutes(endDateTime.getMinute()).minusSeconds(endDateTime.getSecond()).minusNanos(endDateTime.getNano());
        if(!StringUtils.isEmpty(startTime) && !StringUtils.isEmpty(endTime)){
            DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            startDateTime = LocalDateTime.parse(startTime,df);
            endDateTime = LocalDateTime.parse(endTime,df);
        }

        Map<String, Map<String, Integer>> taskNumberMap = countTaskByTime(siteId, startDateTime, endDateTime);

        if(!CollectionUtils.isEmpty(taskNumberMap)){
            //key 值转时区
            Map<String, Map<String, Integer>> map = new HashMap<>();
            Iterator<String> iterator = taskNumberMap.keySet().iterator();
            while (iterator.hasNext()){
                String s = iterator.next();
                DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH");
                LocalDateTime keyTime = LocalDateTime.parse(s,df);
                ZoneId systemZone = ZoneId.systemDefault();
                ZonedDateTime zonedDateTime = ZonedDateTime.of(keyTime, ZoneId.of("UTC")).withZoneSameInstant(systemZone);

                String formatKey = zonedDateTime.format(df);
                map.put(formatKey,taskNumberMap.get(s));
            }
            taskNumberMap = map;
        }

        //统计货架数量
        List<MonitorLoadDTO> allLoads = loadService.getAllLoadForMap(siteId);
        Integer podNumber = null != allLoads ? allLoads.size() :0;

        //统计任务详情
        List<VehicleTask> tasks = new ArrayList<>();
        //List<VehicleTask> tasks = taskRepository.getTasks(siteId, Arrays.asList(TaskStatus.Executing,TaskStatus.Wait,TaskStatus.New));
        List<VehicleTask> allExecuteTaskList = commonSiteMemory.getAllExecuteTaskList();
        List<VehicleTask> allPipelineTaskList = commonSiteMemory.getAllPipelineTaskList();
        tasks.addAll(allExecuteTaskList);
        tasks.addAll(allPipelineTaskList);
        List<TaskDetailDTO> taskDetailDTOList = processTaskDetail(tasks, commonSiteMemory);
        Map<String, VehicleInfo> allVehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        Map<String, String> vehicleTypeName = new HashMap<>();
        for (VehicleInfo vehicleInfo : allVehicleInfoMap.values()){
            String vehicleType = vehicleInfo.getVehicleType();
            String vehicleTypeTranslate = vehicleService.getVehicleTypeTranslate(siteId, vehicleType);
            if (vehicleTypeName.get(vehicleType) == null){
                vehicleTypeName.put(vehicleType, vehicleTypeTranslate);
            }
        }
        DashboardDataDTO instrumentDataDTO = new DashboardDataDTO(vehicleTypeMap, vehicleStatusMap, vehiclePowerDTO, taskNumberMap, podNumber, taskDetailDTOList, vehicleTypeName);
        return instrumentDataDTO;
    }

    /**
     * 处理仪表盘需要的任务数据
     *
     * @param vehicleTaskList
     * @param vehicleTypeMap
     */
    private void processInstrumentTaskList(List<VehicleTask> vehicleTaskList, Map<String, Map<TaskStatus, Integer>> vehicleTypeMap) {
        if (CollectionUtils.isEmpty(vehicleTaskList)) {
            return;
        }
        TaskStatus taskStatus;
        Integer statusNum;
        String customName;
        Map<TaskStatus, Integer> taskStatusMap;
        for (VehicleTask vehicleTask : vehicleTaskList) {
            taskStatus = vehicleTask.getTaskStatus();
            customName = vehicleTask.getCustomName();
            taskStatusMap = vehicleTypeMap.get(customName);
            if (taskStatusMap == null) {
                taskStatusMap = new HashMap<>();
                vehicleTypeMap.put(customName, taskStatusMap);
            }

            statusNum = taskStatusMap.get(taskStatus);
            if (statusNum == null) {
                taskStatusMap.put(taskStatus, 1);
            } else {
                statusNum = statusNum + 1;
                taskStatusMap.put(taskStatus, statusNum);
            }

        }
    }

    /**
     * 按小时统计任务数量
     *
     * @param siteId
     * @param startTime
     * @param endTime
     * @return
     */
    private Map<String, Map<String, Integer>> countTaskByTime(Integer siteId, LocalDateTime startTime, LocalDateTime endTime) {
        String dateName = "updateTime";
        String countName = "count";
        ReportFormParamDTO reportFormParamDTO = new ReportFormParamDTO();
        reportFormParamDTO.setSiteId(siteId);
        reportFormParamDTO.setDatePattern(DatePatternEnum.HOUR.getCode());
//        reportFormParamDTO.setDimensionality(new ArrayList<>(Arrays.asList(dateName, "vehicleTaskType")));
        reportFormParamDTO.setDimensionality(new ArrayList<>(Arrays.asList(dateName, "vehicleType")));
        Map<String, List<String>> filterMap = new HashMap<>();
        filterMap.put("taskStatus", new ArrayList<>(Collections.singletonList(TaskStatus.Finished.getCode())));
        reportFormParamDTO.setFilters(new ArrayList<>(Collections.singletonList(filterMap)));
        reportFormParamDTO.setStartDate(startTime);
        reportFormParamDTO.setEndDate(endTime);

        List<Map> list = reportFormService.getTaskFormData(reportFormParamDTO, VehicleTaskDataHistory.class, dateName, null);
        Map<String, Map<String, Integer>> taskDataMap = new HashMap<>();
        Map<String, Integer> taskTypeMap = null;
        String date = null;
        String taskType = null;
        Integer countNumber = null;
        Set<Map.Entry<String, Object>> entrySet;
        if (!CollectionUtils.isEmpty(list)) {
            for (Map map : list) {
                entrySet = map.entrySet();
                for (Map.Entry<String, Object> objectEntry : entrySet) {
                    if (dateName.equals(objectEntry.getKey())) {
                        date = (String) objectEntry.getValue();
                    } else if (countName.equals(objectEntry.getKey())) {
                        countNumber = (Integer) objectEntry.getValue();
                    } else {
                        taskType = (String) objectEntry.getValue();
                    }
                }

                if (date == null) {
                    continue;

                }
                taskTypeMap = taskDataMap.get(date);
                if (taskTypeMap == null) {
                    taskTypeMap = new HashMap<>(8);
                    taskDataMap.put(date, taskTypeMap);
                }

                if (taskType != null && countNumber != null) {
                    taskTypeMap.put(taskType, countNumber);
                }
            }

        }
        return taskDataMap;
    }

    /**
     * 统计agv的电量
     * @param dto
     * @param vehicleInfo
     * @return
     */
    public DashboardVehiclePowerDTO countAgvPower(DashboardVehiclePowerDTO dto, VehicleInfo vehicleInfo) {
        if (dto == null || vehicleInfo == null) {
            return dto;
        }
        if (vehicleInfo.getBattery() == null) {
            //电量为null的数据直接删除
            rmsLogService.warn(vehicleInfo.getSiteId(), "AGVHardware:{} battery数据异常,为null", vehicleInfo.getVehicleCode());
            return dto;
        }
        Float battery = vehicleInfo.getBattery();
        dto.setTotal(dto.getTotal() + 1);
        if (80 <= battery && battery <= 100) {
            dto.setFull(dto.getFull() + 1);
        } else if (60 <= battery && battery < 80) {
            dto.setGood(dto.getGood() + 1);
        } else if (30 <= battery && battery < 60) {
            dto.setNormal(dto.getNormal() + 1);
        } else if (20 <= battery && battery < 30) {
            dto.setLow(dto.getLow() + 1);
        } else if (0 <= battery && battery < 20) {
            dto.setDanger(dto.getDanger() + 1);
        } else {
            rmsLogService.warn(vehicleInfo.getSiteId(), "vehicleInfo:{} battery数据异常", vehicleInfo.getVehicleCode());
        }
        return dto;
    }

    private List<TaskDetailDTO> processTaskDetail(List<VehicleTask> vehicleTaskList, CommonSiteMemory commonSiteMemory){
        Collection<LoadType> allLoadType = loadService.getAllLoadType(commonSiteMemory.getSiteId());
        List<TaskDetailDTO> taskDetailDTOList = new ArrayList<>();
        TaskDetailDTO taskDetailDTO;
        for (VehicleTask vehicleTask : vehicleTaskList){
            taskDetailDTO = new TaskDetailDTO();
            taskDetailDTO.setTaskId(vehicleTask.getTaskId());
            taskDetailDTO.setCustomTaskCode(vehicleTask.getCustomOrderCode());
            taskDetailDTO.setCreatedByUser(vehicleTask.getCreatedByUser());
            taskDetailDTO.setCreateTime(vehicleTask.getCreateTime());
            taskDetailDTO.setCustomName(vehicleTask.getCustomName());
            taskDetailDTO.setTaskStatus(vehicleTask.getTaskStatus());
            //计算已经执行时间
            Duration duration = Duration.between(vehicleTask.getCreateTime(), LocalDateTime.now());
            long seconds = duration.getSeconds();
            taskDetailDTO.setExecutionTime((int) seconds);
            String currentVehicleCode = vehicleTask.getCurrentVehicleCode();
            if (!StringUtils.isEmpty(currentVehicleCode) && !StringUtils.isEmpty(vehicleTask.getVehicleModel())){
                taskDetailDTO.setCurrentVehicleCode(currentVehicleCode);
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(currentVehicleCode, vehicleTask.getVehicleModel());
                if (vehicleInfo != null){
                    taskDetailDTO.setTaskTime(vehicleInfo.getTaskRemainTime());
                }
            }
            taskDetailDTO.setLoads(vehicleTask.getLoads());
            String loadType = vehicleTask.getLoadType();
            taskDetailDTO.setLoadType(loadType);
            if (!StringUtils.isEmpty(loadType)){
                if (!CollectionUtils.isEmpty(allLoadType)){
                    LoadType usedLoadType = allLoadType.stream().filter(load -> loadType.equals(load.getCode())).findFirst().orElse(null);
                    if(usedLoadType != null){
                        taskDetailDTO.setLoadTypeName(i18nService.getValueFromI18n(usedLoadType.getName()));
                    }
                }
            }
            taskDetailDTO.setVehicleType(vehicleTask.getVehicleType());
            taskDetailDTO.setVehicleModel(vehicleTask.getVehicleModel());
            String vehicleTypeTranslate = vehicleService.getVehicleTypeTranslate(vehicleTask.getSiteId(), vehicleTask.getVehicleType());
            taskDetailDTO.setVehicleTypeName(vehicleTypeTranslate);
            List<Integer> targetCells = new ArrayList<>();
//            Map<String, List<Integer>> targetCellIds = vehicleTask.getTargetCellIds();
//            for (String key : targetCellIds.keySet()){
//                targetCells.addAll(targetCellIds.get(key));
//            }
            Map<String, Object> actualTarget = vehicleTask.getActualTarget();
            for (String key : actualTarget.keySet()){
                if(key.contains("location")){
                    Object value = actualTarget.get(key);
                    targetCells.add(Integer.valueOf(value.toString()));
                }
            }
            taskDetailDTO.setTargetCells(targetCells);

            Map<Integer, Map<String, PathTaskDTO>> vehicleStepTaskList = vehicleTask.getVehicleStepTasks();
            Integer surplusDistance = 0;
            if (!CollectionUtils.isEmpty(vehicleStepTaskList)){
//                for (Integer index : vehicleStepTaskList.keySet()){
//                    Map<String, PathActionTask> stringPathActionTaskMap = vehicleStepTaskList.get(index);
//                    if(!CollectionUtils.isEmpty(stringPathActionTaskMap)){
//                        for(String customCode : stringPathActionTaskMap.keySet()){
//                            PathActionTask pathActionTask = stringPathActionTaskMap.get(customCode);
//                            List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
//                            if (!CollectionUtils.isEmpty(orderEdges)){
//                                for (OrderEdge orderEdge : orderEdges){
//                                    if (!ActionState.FINISHED.equals(orderEdge.getActionState())){
//                                        surplusDistance += orderEdge.getDistance();
//                                    }
//                                }
//                            }
//                        }
//                    }
//                }
                taskDetailDTO.setSurplusDistance(surplusDistance);
                //目标最后一个点
                int stepIndexSize = vehicleStepTaskList.keySet().size();
                Map<String, PathTaskDTO> pathActionTaskMap = vehicleStepTaskList.get(stepIndexSize - 1);
                List<PathTaskDTO> pathActionTaskList = new ArrayList<>(pathActionTaskMap.values());
                PathTaskDTO lastPathActionTask = pathActionTaskList.get(pathActionTaskList.size() - 1);
                taskDetailDTO.setTargetLocationId(lastPathActionTask.getTargetLocationId());

                Boolean isBlocking = false;
                Integer currentStepId = vehicleTask.getCurrentStepId();
                String currentActionCode = vehicleTask.getCurrentActionCode();
//                Map<String, PathActionTask> stringPathActionTaskMap = vehicleStepTaskList.get(currentStepId);
//                if(!CollectionUtils.isEmpty(stringPathActionTaskMap)){
//                    PathActionTask pathActionTask = stringPathActionTaskMap.get(currentActionCode);
//                    List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
//
//                    if (!CollectionUtils.isEmpty(orderEdges)){
//                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel());
//                        String currentLocationId = vehicleInfo.getCurrentLocationId();
//                        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
//
//                        if (!CollectionUtils.isEmpty(orderNodes)){
//                            OrderNode nowOrderNode = null;
//                            Integer index = 0;
//                            for (int i = 0; i<orderNodes.size(); i++){
//                                OrderNode orderNode = orderNodes.get(i);
//                                if (currentLocationId.equals(orderNode.getNodePosition().getLocationId()) && orderNode.getActionState() != null && orderNode.isReleased()){
//                                    nowOrderNode = orderNode;
//                                    index = i;
//                                    break;
//                                }
//                            }
//                            if (index != orderNodes.size() -1 && !orderNodes.get(index+1).isReleased()){
//                                if (nowOrderNode != null){
//                                    boolean released = nowOrderNode.isReleased();
//                                    if(released && ActionState.FINISHED.equals(nowOrderNode.getActionState())){
//                                        Long fistArriveTime = blockTimeMap.get(vehicleInfo.getId());
//                                        if (fistArriveTime == null){
//                                            fistArriveTime = nowOrderNode.getFinishTime();
//                                            blockTimeMap.put(vehicleInfo.getId(), fistArriveTime);
//                                        }else {
//                                            if (System.currentTimeMillis() - fistArriveTime > 5000){
//                                                OrderEdge orderEdge = orderEdges.get(index);
//                                                if (orderEdge.getReleased() == null || orderEdge.getReleased() == false){
//                                                    isBlocking = true;
//                                                }
//                                            }
//                                        }
//                                    }
//                                }
//                            }
//                        }
//                    }
//                }
                taskDetailDTO.setIsBlocking(isBlocking);
            }else {
                taskDetailDTO.setIsBlocking(false);
                taskDetailDTO.setSurplusDistance(0);
            }
            taskDetailDTOList.add(taskDetailDTO);
        }
        return taskDetailDTOList;
    }
}
