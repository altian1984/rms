package com.dao.statistic.service;


import com.dao.entity.action.ParamType;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.resource.ResourceType;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.CustomWaitAction;
import com.dao.statistic.dto.StatisticsSearchParam;
import com.dao.statistic.entity.StationHistoryReport;
import com.dao.statistic.entity.TaskReport;
import com.dao.statistic.entity.VehicleLoadReport;
import com.dao.statistic.entity.VehicleStatusRecord;
import com.dao.statistic.repository.*;
import com.dao.task.TaskDataHistoryRepository;
import com.dao.task.TaskService;
import com.dao.task.entity.VehicleStepTaskReport;
import com.dao.task.entity.VehicleTaskDataHistory;
import com.dao.task.entity.VehicleTaskReport;
import com.dao.translate.I18nService;
import com.dao.util.Constant;
import com.dao.util.Util;
import com.dao.vehicle.service.VehicleService;
import com.google.common.collect.Lists;
import com.mongodb.client.MongoClients;
import io.micrometer.core.instrument.util.StringUtils;
import jdk.nashorn.internal.ir.debug.ObjectSizeCalculator;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.openjdk.jol.info.GraphLayout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 统计小车负载
 */
@Slf4j
@Service
@EnableAsync
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT3S")
public class LoadReportService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TaskDataHistoryRepository taskDataHistoryRepository;
    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VehicleStatusRecordService vehicleStatusRecordService;

    @Autowired
    private VehicleLoadReportRepository vehicleLoadReportRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private MatrixMapService mapService;

    @Autowired
    private VehicleService vehicleService;

    @LazyInjectOnce
    private TaskService taskService;

    @Autowired
    private TaskReportRepository taskReportRepository;

    @Autowired
    private OfflineReportRepository offlineReportRepository;

    @Autowired
    private ErrorReportRepository errorReportRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private MalfunctionReportRepository malfunctionReportRepository;

    @Autowired
    private QrCodeReportRepository qrCodeReportRepository;

    @Autowired
    private CustomTaskService customTaskService;


    public static void main(String[] args) {
//        MongoTemplate mongoTemplate = new MongoTemplate(MongoClients.create("mongodb://wcs:wcs@192.168.0.15:32771/wcs?minPoolSize=3&connectTimeoutMS=200000&socketTimeoutMS=200000"),"wcs");
//        Layout layout = mongoTemplate.findById("6735b0a5edbaa61947e2a61a", Layout.class);
//        List<Station> stations = new ArrayList<>();
//        Map<String,String> stationCodes = new HashMap<>();
//        int i = 2;
//        while (i <= 200){
//            Station station = new Station();
//            station.setAngle(90);
//            station.setCode(i+"_"+90);
//            station.setCustomType("WORK");
//            station.setFetchOffset(0);
//            station.setHasStatus(true);
//            station.setIcon("common");
//            station.setIconAngle(90);
//            station.setIconHeight(500);
//            station.setIconWidth(500);
//            station.setMaxVehicle(10);
//            station.setName(station.getCode());
//            station.setOffset(1000);
//            station.setStopLocationId(String.valueOf(i));
//            Map<String,Object> addtional = new HashMap<>();
//            addtional.put("outStationLocation",String.valueOf(i-1));
//            List<String> rotateLocations = new ArrayList<>();
//            rotateLocations.add(String.valueOf(i+2));
//            addtional.put("rotateLocations",rotateLocations);
//            station.setAdditionInfo(addtional);
//            stations.add(station);
//            stationCodes.put(station.getCode(),"START");
//            i = i + 4;
//        }
//        i = 9803;
//        while (i <= 10000){
//            Station station = new Station();
//            station.setAngle(270);
//            station.setCode(i+"_"+270);
//            station.setCustomType("WORK");
//            station.setFetchOffset(0);
//            station.setHasStatus(true);
//            station.setIcon("common");
//            station.setIconAngle(90);
//            station.setIconHeight(500);
//            station.setIconWidth(500);
//            station.setMaxVehicle(10);
//            station.setName(station.getCode());
//            station.setOffset(1000);
//            station.setStopLocationId(String.valueOf(i));
//            Map<String,Object> addtional = new HashMap<>();
//            addtional.put("outStationLocation",String.valueOf(i+1));
//            List<String> rotateLocations = new ArrayList<>();
//            rotateLocations.add(String.valueOf(i-2));
//            addtional.put("rotateLocations",rotateLocations);
//            station.setAdditionInfo(addtional);
//            stations.add(station);
//            stationCodes.put(station.getCode(),"START");
//            i = i + 4;
//        }
//
//
//
////        if(layout != null && layout.getAreaList() != null){
////            boolean flag =false;
////            for(LogicMap logicMap : layout.getAreaList().values()){
////                if(!CollectionUtils.isEmpty(logicMap.getStationList())){
////                    logicMap.setStationList(stations);
////                    flag = true;
////                }
////            }
////            if(flag){
////                mongoTemplate.save(layout);
////            }
////        }
//
//        List<Storage> storages = new ArrayList<>();
//
//        int a = 1402;
//        int b = 1403;
//
//        i = 1402;
//        int j = 1403;
//        int index= 0;
//        int m = 1;
//        while (m <= 36){
//            i = a + (m-1)*200;
//            j = b + (m-1)*200;
//            if(m == 12 || m == 25){
//                m+=1;
//                continue;
//            }
//            while (index < 66){
//                Storage storage =new Storage();
//                storage.setId(Util.createId(11,ParamType.GROUND.toString(),i));
//                storage.setCode(String.valueOf(i));
//                storage.setLocationId(String.valueOf(i));
//                storage.setFetchOffset(0);
//                storage.setGroundClearance(0);
//                storage.setInterActiveCode(String.valueOf(i));
//                storage.setOffsetX(0);
//                storage.setOffsetY(0);
//                storage.setScanCode(String.valueOf(i));
//                storage.setSiteId(11);
//                storage.setStorageType("GROUND");
//
//                Storage storage1 =new Storage();
//                storage1.setId(Util.createId(11,ParamType.GROUND.toString(),j));
//                storage1.setCode(String.valueOf(j));
//                storage1.setLocationId(String.valueOf(j));
//                storage1.setFetchOffset(0);
//                storage1.setGroundClearance(0);
//                storage1.setInterActiveCode(String.valueOf(j));
//                storage1.setOffsetX(0);
//                storage1.setOffsetY(0);
//                storage1.setScanCode(String.valueOf(j));
//                storage1.setSiteId(11);
//                storage1.setStorageType("GROUND");
//                storages.add(storage);
//                storages.add(storage1);
//                i = i + 3;
//                j = j + 3;
//                index+=1;
//            }
//            index = 0;
//            m+=1;
//        }
//        Query query = new Query();
//        Criteria c1 = Criteria.where("siteId").is(11);
//        query.addCriteria(c1);
//        List<Storage> result = mongoTemplate.find(query,Storage.class);
//        if(CollectionUtils.isEmpty(result)){
//            mongoTemplate.insertAll(storages);
//        }
//        System.out.println(storages);
//
//        AutoTaskConfig autoTaskConfig = mongoTemplate.findById("11-6735b0a5edbaa61947e2a61a-WORK",AutoTaskConfig.class);
//        Map<String, StationCallDTO> stationCallDTOMap = autoTaskConfig.getStationCallDTOMap();
//        Iterator<Map.Entry<String, StationCallDTO>> iterator = stationCallDTOMap.entrySet().iterator();
//        while (iterator.hasNext()) {
//            Map.Entry<String, StationCallDTO> entry = iterator.next();
//            if (null != entry) {
//                String stationCode = entry.getKey();
//                StationCallDTO stationCallDTO = entry.getValue();
//                stationCallDTO.setStationCodes(null);
//                stationCallDTO.setStationCode(stationCode);
//            }
//        }
//        System.out.println(autoTaskConfig);

        MongoTemplate mongoTemplate = new MongoTemplate(MongoClients.create("mongodb://wcs:wcs@192.168.0.15:37017/wcs?minPoolSize=3&connectTimeoutMS=200000&socketTimeoutMS=200000"),"wcs");
        Query query = new Query();
        Criteria criteria = new Criteria();
        DateTimeFormatter d = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        criteria.and("startTime").lte(LocalDateTime.parse("2024-12-01 00:59:59",d)).gte(LocalDateTime.parse("2024-12-01 00:00:00",d)).and("siteId").is(8);
        query.addCriteria(criteria);
        List<TaskReport> taskReports = mongoTemplate.find(query,TaskReport.class);
        System.out.println("Ssss");
    }

    @Async
    @Scheduled(cron = "0 0 0/1 * * ?")
    public void statisticTask() {
        try {
            LocalDateTime time = LocalDateTime.now();
            LocalDateTime lastTime = time.plusHours(-1);
            //统计数据 当前时间一小时到现在
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH");
            String period = dtf.format(lastTime);
            DateTimeFormatter d = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String format = d.format(lastTime);
            LocalDateTime startTime = LocalDateTime.parse(format,d);
            LocalDateTime endTime = startTime.plusHours(1);

            Set<Integer> siteIds = commonSiteMemoryManager.getSiteIds();
            if(siteIds != null && siteIds.size() > 0){
                for(Integer siteId : siteIds){
                    rmsLogService.debug(siteId,"定时统计报表[{}]!",format);
                    Map<String,TaskReport> reportMap = null;
                    try {
                        //统计任务报表
                        reportMap = taskStatistic(siteId,period,startTime,endTime);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"定时统计任务报表失败!异常[{}]!", Util.getExceptionInfo(e));
                    }
                    try {
                        //小车负载
                        vehicleStatistic(siteId,period,startTime,endTime,reportMap);
                    }catch (Exception e){
                        rmsLogService.error(siteId,"定时统计小车负载报表失败!异常[{}]!", Util.getExceptionInfo(e));
                    }
                }
            }
        }catch (Exception e){
            rmsLogService.error(null,"定时报表异常:{}",Util.getExceptionInfo(e));
        }
    }

    public Map<String,TaskReport> taskStatistic(Integer siteId,String period,LocalDateTime startTime,LocalDateTime endTime){
        Map<String,TaskReport> reportMap = new HashMap<>();
        if(startTime == null || endTime == null || startTime.isAfter(endTime)) return reportMap;
        List<TaskReport> taskReports = taskReportRepository.findBySiteIdAndPeriod(siteId,period);
        if(!CollectionUtils.isEmpty(taskReports)){
            return reportMap;
        }

        List<VehicleTaskDataHistory> vehicleTaskDataHistories = taskDataHistoryRepository.findAllBySiteIdAndUpdateTimeBetween(siteId,startTime,endTime);


        for(VehicleTaskDataHistory vehicleTaskDataHistory : vehicleTaskDataHistories){
            try {
                String vehicleUniqueId = null;
                if(vehicleTaskDataHistory.getCurrentVehicleCode() != null){
                    vehicleUniqueId = Util.createId(siteId,vehicleTaskDataHistory.getVehicleModel(),vehicleTaskDataHistory.getCurrentVehicleCode());
                }
                if(vehicleUniqueId == null){
                    continue;
                }


                String customCode = vehicleTaskDataHistory.getCustomCode();
                TaskReport customReport = reportMap.get(customCode);
                if(customReport == null){
                    String id = Util.createId(siteId,customCode,period);
                    customReport = new TaskReport();
                    customReport.setId(id);
                    customReport.setSiteId(siteId);
                    customReport.setPeriod(period);
                    customReport.setCustomTaskName(vehicleTaskDataHistory.getCustomName());
                    customReport.setCustomTaskCode(customCode);
                    customReport.setStartTime(startTime);
                    customReport.setEndTime(endTime);
                }
                customReport.setTaskCount(customReport.getTaskCount()+1);

                Map<String,VehicleTaskReport> vehicleTaskReportMap = customReport.getTaskVehicleReportMap();
                if(vehicleTaskReportMap == null){
                    vehicleTaskReportMap = new HashMap<>();
                }
                VehicleTaskReport taskReport = vehicleTaskReportMap.get(vehicleUniqueId);
                if(taskReport == null){
                    taskReport = new VehicleTaskReport();
                    taskReport.setCustomCode(customCode);
                    taskReport.setCustomName(i18nService.getValueFromI18n(vehicleTaskDataHistory.getCustomName()));
                }
                taskReport.setTaskCount(taskReport.getTaskCount()+1);
                VehicleTaskReport vehicleTaskReport = vehicleTaskDataHistory.getTaskReport();
                if(vehicleTaskReport != null){
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getTargetLocationIds())){
                        for(String targetLocation : vehicleTaskReport.getTargetLocationIds()){
                            customReport.addTargetLocations(targetLocation);
                            taskReport.addTargetLocations(targetLocation);
                        }
                    }
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getStations())){
                        for(String stationCode : vehicleTaskReport.getStations()){
                            taskReport.addStations(stationCode);
                        }
                    }
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getLoads())){
                        for(String load : vehicleTaskReport.getLoads()){
                            taskReport.addLoads(load);
                        }
                    }
                    customReport.addDistanceCount(vehicleTaskReport.getDistanceCount());
                    customReport.addTimeConsumer(vehicleTaskReport.getTimeConsumer());
                    customReport.addRunTime(vehicleTaskReport.getRunTime());

                    taskReport.addYardCount(vehicleTaskReport.getYardCount());
                    taskReport.addTimeConsumer(vehicleTaskReport.getTimeConsumer());
                    taskReport.addDistanceCount(vehicleTaskReport.getDistanceCount());
                    taskReport.addRunTime(vehicleTaskReport.getRunTime());
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getActionCount())){
                        customReport.addActionCount(vehicleTaskReport.getActionCount());
                        taskReport.addActionCount(vehicleTaskReport.getActionCount());
                    }
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getActionConsumer())){
                        customReport.addActionConsumer(vehicleTaskReport.getActionConsumer());
                        taskReport.addActionConsumer(vehicleTaskReport.getActionConsumer());
                    }
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getLocationStop())){
                        taskReport.addLocationStop(vehicleTaskReport.getLocationStop());
                    }
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getLocationHot())){
                        taskReport.addLocationHot(vehicleTaskReport.getLocationHot());
                    }
                    if(!CollectionUtils.isEmpty(vehicleTaskReport.getLocationWait())){
                        taskReport.addLocationWait(vehicleTaskReport.getLocationWait());
                    }

                    Map<Integer, Map<String, VehicleStepTaskReport>> stepVehicleTaskReport = taskReport.getStepTaskReport();
                    if(CollectionUtils.isEmpty(stepVehicleTaskReport)){
                        stepVehicleTaskReport = new HashMap<>();
                    }

                    Map<Integer, Map<String, VehicleStepTaskReport>> stepTaskReport = vehicleTaskReport.getStepTaskReport();
                    if(!CollectionUtils.isEmpty(stepTaskReport)){
                        for(Map.Entry<Integer, Map<String, VehicleStepTaskReport>> entry : stepTaskReport.entrySet()){
                            Integer step = entry.getKey();
                            Map<String, VehicleStepTaskReport> stepVehicleReport = stepVehicleTaskReport.get(step);
                            if(CollectionUtils.isEmpty(stepVehicleReport)){
                                stepVehicleReport = new HashMap<>();
                            }
                            Map<String, VehicleStepTaskReport> stepReport = entry.getValue();
                            for(Map.Entry<String, VehicleStepTaskReport> stepEntry : stepReport.entrySet()){
                                String code = stepEntry.getKey();
                                VehicleStepTaskReport vehicleStepTaskReport = stepVehicleReport.get(code);
                                if(vehicleStepTaskReport == null){
                                    vehicleStepTaskReport = stepEntry.getValue();
                                    if(vehicleStepTaskReport.getStationCode() != null){
                                        vehicleStepTaskReport.addStations(vehicleStepTaskReport.getStationCode());
                                    }
                                    if(vehicleStepTaskReport.getTargetLocationId() != null){
                                        vehicleStepTaskReport.addTargetLocations(vehicleStepTaskReport.getTargetLocationId());
                                    }
                                    vehicleStepTaskReport.setTaskCount(1);
                                }else{
                                    vehicleStepTaskReport.setTaskCount(vehicleStepTaskReport.getTaskCount()+1);
                                    VehicleStepTaskReport report = stepEntry.getValue();
                                    if(!CollectionUtils.isEmpty(report.getTargetLocationIds())){
                                        for(String targetLocationId : report.getTargetLocationIds()){
                                            vehicleStepTaskReport.addTargetLocations(targetLocationId);
                                        }
                                    }
                                    if(!CollectionUtils.isEmpty(report.getStations())){
                                        for(String stationCode : report.getStations()){
                                            vehicleStepTaskReport.addStations(stationCode);
                                        }
                                    }
                                    if(!CollectionUtils.isEmpty(report.getLoads())){
                                        for(String load : report.getLoads()){
                                            vehicleStepTaskReport.addLoads(load);
                                        }
                                    }
                                    vehicleStepTaskReport.addYardCount(report.getYardCount());
                                    vehicleStepTaskReport.addTimeConsumer(report.getTimeConsumer());
                                    vehicleStepTaskReport.addDistanceCount(report.getDistanceCount());
                                    vehicleStepTaskReport.addRunTime(report.getRunTime());
                                    if(!CollectionUtils.isEmpty(report.getActionCount())){
                                        vehicleStepTaskReport.addActionCount(report.getActionCount());
                                    }
                                    if(!CollectionUtils.isEmpty(report.getActionConsumer())){
                                        vehicleStepTaskReport.addActionConsumer(report.getActionConsumer());
                                    }
                                    if(!CollectionUtils.isEmpty(report.getLocationStop())){
                                        vehicleStepTaskReport.addLocationStop(report.getLocationStop());
                                    }
                                    if(!CollectionUtils.isEmpty(report.getLocationHot())){
                                        vehicleStepTaskReport.addLocationHot(report.getLocationHot());
                                    }
                                    if(!CollectionUtils.isEmpty(report.getLocationWait())){
                                        vehicleStepTaskReport.addLocationWait(report.getLocationWait());
                                    }
                                }
                                stepVehicleReport.put(code,vehicleStepTaskReport);
                                stepVehicleTaskReport.put(step,stepVehicleReport);
                            }
                        }
                    }
                    taskReport.setStepTaskReport(stepVehicleTaskReport);
                    vehicleTaskReportMap.put(vehicleUniqueId,taskReport);
                    customReport.setTaskVehicleReportMap(vehicleTaskReportMap);
                }

                reportMap.put(customCode,customReport);
            }catch (Exception e){
                rmsLogService.error(siteId,"统计任务[{}]报表异常:{}",vehicleTaskDataHistory.getTaskId(),Util.getExceptionInfo(e));
            }

        }
        if(!CollectionUtils.isEmpty(reportMap)){
            taskReportRepository.saveAll(reportMap.values());
            long size = GraphLayout.parseInstance(reportMap).totalSize() + GraphLayout.parseInstance(vehicleTaskDataHistories).totalSize();
            double count = size/1024;
            count = Math.round(count * 1000) / 1000.0;
            String c = null;
            if(count >= 1024){
                count = count/1024;
                count = Math.round(count * 1000) / 1000.0;
                c = count+"MB";
            }else{
                c = count+"KB";
            }
            rmsLogService.debug(null,"环境[{}]任务报表统计大小[{}]",siteId,c);
        }
        return reportMap;
    }

    public Map<String, Object> getTaskData(StatisticsSearchParam param, Integer siteId) {

        LocalDateTime startTime = param.getStartTime();
        LocalDateTime endTime = param.getEndTime();

        if(startTime == null || endTime == null || startTime.isAfter(endTime)) return null;
        param.setSiteId(siteId);
        Query query = param.buildQuery();


        Map<String,Map<String,TaskReport>> resultMap = new HashMap<>();

        List<TaskReport> taskReports = mongoTemplate.find(query,TaskReport.class);


        List<String> customTaskCode = new ArrayList<>();
        Map<String,String> loadActionTypeMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(taskReports)){
            for(TaskReport taskReport : taskReports){
                Map<String,TaskReport> taskReportMap = resultMap.get(taskReport.getPeriod());
                if(CollectionUtils.isEmpty(taskReportMap)){
                    taskReportMap = new HashMap<>();
                }
                if(taskReport.getCustomTaskName() != null && taskReport.getCustomTaskName().startsWith("@@")){
                    taskReport.setCustomTaskName(i18nService.getValueFromI18n(taskReport.getCustomTaskName()));
                }
                taskReportMap.put(taskReport.getCustomTaskCode(),taskReport);
                resultMap.put(taskReport.getPeriod(),taskReportMap);
                customTaskCode.add(taskReport.getCustomTaskCode());
                if(!CollectionUtils.isEmpty(taskReport.getActionCount())){
                    for(String actionCode : taskReport.getActionCount().keySet()){
                        String key = actionCode;
                        if(actionCode.contains(Constant.SYSTEM_ACTION_PREFIX)){
                            key = "adapter.action.desc."+actionCode;
                        }
                        loadActionTypeMap.put(actionCode,i18nService.getValueFromI18n(key));
                    }
                }
            }
        }


        Map<String,Object> result = new HashMap<>();
        result.put("taskData",resultMap);

        //获取所有动作翻译

        result.put("actionTranslate",loadActionTypeMap);
        List<VehicleStatus> statusTypeList = Arrays.asList(VehicleStatus.values());
        result.put("status",statusTypeList);
        List<CustomTask> customTasks = customTaskService.getAllCustomTaskBySiteId(siteId);

        Map<String, String> vehicleTaskTypeMap = new HashMap<>();

        Map<String, String> taskAction = new HashMap<>();

        for (CustomTask vehicleTaskType : customTasks){
            if(customTaskCode.contains(vehicleTaskType.getCode())){
                String value = i18nService.getValueFromI18n(vehicleTaskType.getName());
                vehicleTaskTypeMap.put(vehicleTaskType.getCode(), value);
                if(vehicleTaskType.getCustomActions() != null){
                    for(CustomAction customAction : vehicleTaskType.getCustomActions().values()){
                        taskAction.put(customAction.getCode(),i18nService.getValueFromI18n(customAction.getName()));
                    }
                }
                if(vehicleTaskType.getCustomPreActions() != null){
                    for(CustomAction customAction : vehicleTaskType.getCustomPreActions().values()){
                        taskAction.put(customAction.getCode(),i18nService.getValueFromI18n(customAction.getName()));
                    }
                }
                if(vehicleTaskType.getCustomWaits() != null){
                    for(CustomWaitAction customAction : vehicleTaskType.getCustomWaits().values()){
                        taskAction.put(customAction.getCode(),i18nService.getValueFromI18n(customAction.getName()));
                    }
                }
            }
        }
        for (CustomTask vehicleTaskType : GlobalMemory.customTaskMap.values()){
            if(!vehicleTaskTypeMap.containsKey(vehicleTaskType.getCode()) && customTaskCode.contains(vehicleTaskType.getCode())){
                String value = i18nService.getValueFromI18n(vehicleTaskType.getName());
                vehicleTaskTypeMap.put(vehicleTaskType.getCode(), value);
                if(vehicleTaskType.getCustomActions() != null){
                    for(CustomAction customAction : vehicleTaskType.getCustomActions().values()){
                        taskAction.put(customAction.getCode(),i18nService.getValueFromI18n(customAction.getName()));
                    }
                }
                if(vehicleTaskType.getCustomPreActions() != null){
                    for(CustomAction customAction : vehicleTaskType.getCustomPreActions().values()){
                        taskAction.put(customAction.getCode(),i18nService.getValueFromI18n(customAction.getName()));
                    }
                }
                if(vehicleTaskType.getCustomWaits() != null){
                    for(CustomWaitAction customAction : vehicleTaskType.getCustomWaits().values()){
                        taskAction.put(customAction.getCode(),i18nService.getValueFromI18n(customAction.getName()));
                    }
                }
            }
        }

        result.put("taskTypeTranslate", vehicleTaskTypeMap);
        result.put("taskActionTranslate",taskAction);
        return result;
    }

    public Map<String,VehicleLoadReport> vehicleStatistic(Integer siteId,String period,LocalDateTime startTime,LocalDateTime endTime,Map<String,TaskReport> reportMap){

        if(startTime == null || endTime == null || startTime.isAfter(endTime)) return null;
        List<VehicleLoadReport> taskReports = vehicleLoadReportRepository.findAllByPeriod(period);
        if(!CollectionUtils.isEmpty(taskReports)){
            return null;
        }
        List<VehicleStatusRecord> vehicleStatusRecords = vehicleStatusRecordService.findByTime(siteId,startTime,endTime);
        Map<String,VehicleLoadReport> vehicleLoadReportMap = getVehicleTaskReport(reportMap);
        Map<String,VehicleLoadReport> resultMap = new HashMap<>();
        Map<String,VehicleStatusRecord> statusRecordMap = new HashMap<>();
        for(VehicleStatusRecord vehicleStatusRecord : vehicleStatusRecords){
            String vehicleCode = vehicleStatusRecord.getVehicleCode();
            if(vehicleCode == null){
                continue;
            }
            String vehicleModel = vehicleStatusRecord.getVehicleModel();
            String vehicleId = Util.createId(siteId,vehicleModel,vehicleCode);
            VehicleLoadReport vehicleLoadReport = resultMap.get(vehicleId);
            if(vehicleLoadReport == null){
                VehicleLoadReport taskLoad = vehicleLoadReportMap.get(vehicleId);
                if(taskLoad != null){
                    vehicleLoadReport = taskLoad;
                }else{
                    vehicleLoadReport = new VehicleLoadReport();
                }
                vehicleLoadReport.setPeriod(period);
                vehicleLoadReport.setStartTime(startTime);
                vehicleLoadReport.setEndTime(endTime);
                vehicleLoadReport.setSiteId(siteId);
                vehicleLoadReport.setVehicleCode(vehicleCode);
                vehicleLoadReport.setVehicleModel(vehicleModel);
            }

            Map<VehicleStatus,Double> statusAllTime = vehicleLoadReport.getStatusAllTime();
            if(statusAllTime == null){
                statusAllTime = new HashMap<>();
            }
            VehicleStatusRecord lastRecord = statusRecordMap.get(vehicleId);
            Long time = 0L;
            if(lastRecord == null){
                time = endTime.toInstant(ZoneOffset.of("+8")).toEpochMilli() - vehicleStatusRecord.getTimeStamp();
            }else{
                time = lastRecord.getTimeStamp() - vehicleStatusRecord.getTimeStamp();
            }
            if(statusAllTime.get(vehicleStatusRecord.getVehicleStatus()) == null){
                statusAllTime.put(vehicleStatusRecord.getVehicleStatus(),(double)time);
            }else{
                statusAllTime.put(vehicleStatusRecord.getVehicleStatus(),statusAllTime.get(vehicleStatusRecord.getVehicleStatus())+time);
            }
            vehicleLoadReport.setStatusAllTime(statusAllTime);
            statusRecordMap.put(vehicleId,vehicleStatusRecord);
            resultMap.put(vehicleId,vehicleLoadReport);
        }
        if(!CollectionUtils.isEmpty(resultMap)){
            vehicleLoadReportRepository.saveAll(resultMap.values());
            long size = ObjectSizeCalculator.getObjectSize(resultMap) + ObjectSizeCalculator.getObjectSize(vehicleStatusRecords);
            double count = size/1024;
            count = Math.round(count * 1000) / 1000.0;
            String c = null;
            if(count >= 1024){
                count = count/1024;
                count = Math.round(count * 1000) / 1000.0;
                c = count+"MB";
            }else{
                c = count+"KB";
            }
            rmsLogService.debug(null,"环境[{}]小车报表统计大小[{}]",siteId,c);
        }
        return resultMap;
    }

    public Map<String,VehicleLoadReport> getVehicleTaskReport(Map<String,TaskReport> taskReportMap){
        Map<String,VehicleLoadReport> vehicleLoadReportMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(taskReportMap)){
            for(TaskReport taskReport : taskReportMap.values()){
                try {
                    Map<String,VehicleTaskReport> vehicleReports = taskReport.getTaskVehicleReportMap();
                    if(!CollectionUtils.isEmpty(vehicleReports)){
                        for(Map.Entry<String,VehicleTaskReport> entry : vehicleReports.entrySet()){
                            String vehicleId = entry.getKey();
                            VehicleTaskReport vehicleTaskReport = entry.getValue();
                            String customCode = vehicleTaskReport.getCustomCode();
                            VehicleLoadReport vehicleLoadReport = vehicleLoadReportMap.get(vehicleId);
                            if(vehicleLoadReport == null){
                                vehicleLoadReport = new VehicleLoadReport();
                                vehicleLoadReport.setAllTaskCounts(0L);
                            }
                            vehicleLoadReport.setAllTaskCounts(vehicleLoadReport.getAllTaskCounts()+vehicleTaskReport.getTaskCount());
                            Map<String,Integer> taskCounts = vehicleLoadReport.getTaskCounts();
                            if(CollectionUtils.isEmpty(taskCounts)){
                                taskCounts = new HashMap<>();
                            }
                            Integer taskCount = taskCounts.get(customCode);
                            if(taskCount == null){
                                taskCount = 0;
                            }
                            taskCounts.put(customCode,taskCount+vehicleTaskReport.getTaskCount());
                            vehicleLoadReport.setTaskCounts(taskCounts);
                            vehicleLoadReport.setTaskDistance(vehicleLoadReport.getTaskDistance()+vehicleTaskReport.getDistanceCount());
                            Map<String,Double> taskAllTime = vehicleLoadReport.getTaskAllTime();
                            if(CollectionUtils.isEmpty(taskAllTime)){
                                taskAllTime = new HashMap<>();
                            }
                            Double taskTime = taskAllTime.get(customCode);
                            if(taskTime == null){
                                taskTime = 0.0;
                            }
                            taskAllTime.put(customCode,taskTime+vehicleTaskReport.getTimeConsumer());
                            vehicleLoadReport.setTaskAllTime(taskAllTime);
                            Map<String,Double> actionLoad = vehicleLoadReport.getActionLoad();
                            if(CollectionUtils.isEmpty(actionLoad)){
                                actionLoad = new HashMap<>();
                            }
                            if(!CollectionUtils.isEmpty(vehicleTaskReport.getActionConsumer())){
                                for(Map.Entry<String,Double> consumerEntry : vehicleTaskReport.getActionConsumer().entrySet()){
                                    String actionCode = consumerEntry.getKey();
                                    Double time = consumerEntry.getValue();
                                    if(actionLoad.get(actionCode) == null){
                                        actionLoad.put(actionCode,time);
                                    }else{
                                        actionLoad.put(actionCode,actionLoad.get(actionCode)+time);
                                    }
                                }
                            }
                            vehicleLoadReport.setActionLoad(actionLoad);
                            vehicleLoadReportMap.put(vehicleId,vehicleLoadReport);
                        }
                    }
                }catch (Exception e){
                    rmsLogService.error(taskReport.getSiteId(),"统计小车任务报表异常:{}",Util.getExceptionInfo(e));
                }
            }
        }
        return vehicleLoadReportMap;
    }

    public Map<String, Object> getVehicleLoadData(StatisticsSearchParam param, Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LocalDateTime startTime = param.getStartTime();
        LocalDateTime endTime = param.getEndTime();
        List<String> vehicleCodes = param.getVehicleCodes();
        String vehicleModel = param.getVehicleModel();
        String codeType = param.getCodeType();
        Query query = param.buildQuery();

        if(startTime == null || endTime == null || startTime.isAfter(endTime)) return null;
        //LocalDateTime nowTime = LocalDateTime.now();

        List<VehicleLoadReport> vehicleLoadReportList = mongoTemplate.find(query,VehicleLoadReport.class);

        if (ResourceType.VEHICLE.toString().equals(codeType)){ //根据指定小车查
            vehicleLoadReportList = vehicleLoadReportList.stream().filter(vehicleLoadReport -> {
                if(StringUtils.isEmpty(vehicleModel) || vehicleLoadReport.getVehicleModel().equals(vehicleModel)){
                    if(CollectionUtils.isEmpty(vehicleCodes)){
                        return true;
                    }else{
                        return vehicleCodes.contains(vehicleLoadReport.getVehicleCode());
                    }
                }
                return false;
            }).collect(Collectors.toList());
        }else if (ResourceType.VEHICLE_GROUP.toString().equals(codeType)){ //按照车组查询
            List<String> vehicles = new ArrayList<>();
            if(!CollectionUtils.isEmpty(vehicleCodes)){
                vehicles = commonSiteMemory.getResourceGroupMembersByCodes(vehicleCodes);
            }else{
                List<ResourceGroup> resourceGroups = commonSiteMemory.getCustomGroupsByType(ParamType.VEHICLE.toString());
                for(ResourceGroup resourceGroup : resourceGroups){
                    if(resourceGroup.getMembers() != null){
                        vehicles.addAll(resourceGroup.getMembers());
                    }
                }
            }
            if(CollectionUtils.isEmpty(vehicles)){
                vehicleLoadReportList = new ArrayList<>();
            }else{
                List<String> finalVehicleIds = vehicles;
                vehicleLoadReportList = vehicleLoadReportList.stream().filter(vehicleLoadReport -> {
                    String vehicleId = Util.createId(siteId,vehicleLoadReport.getVehicleModel(),vehicleLoadReport.getVehicleCode());
                    return finalVehicleIds.contains(vehicleId);
                }).collect(Collectors.toList());
            }
        }

        Map<String,List<VehicleLoadReport>> resultMap = new HashMap<>();
        if(!CollectionUtils.isEmpty(vehicleLoadReportList)){
            resultMap = vehicleLoadReportList.stream()
                    .collect(Collectors.toMap(VehicleLoadReport::getPeriod, Lists::newArrayList, (List<VehicleLoadReport> newValueList, List<VehicleLoadReport> oldValueList) ->
                    {
                        oldValueList.addAll(newValueList);
                        return oldValueList;
                    }));
        }
        Map<String,Object> result = new HashMap<>();
        result.put("vehicleLoadData",resultMap);

        String userLanguage = UserThreadLocalManager.getUserLanguage();
        Map<String,String> loadActionTypeMap = new HashMap<>();
        //获取所有动作翻译
        if(!CollectionUtils.isEmpty(resultMap)){
            for(VehicleLoadReport vehicleLoadReport : vehicleLoadReportList){
                if(!CollectionUtils.isEmpty(vehicleLoadReport.getActionLoad())){
                    for(String actionCode : vehicleLoadReport.getActionLoad().keySet()){
                        String key = actionCode;
                        if(actionCode.contains(Constant.SYSTEM_ACTION_PREFIX)){
                            key = "adapter.action.desc."+actionCode;
                        }
                        loadActionTypeMap.put(actionCode,i18nService.getValueFromI18n(key));
                    }
                }
            }
        }
        result.put("actionTranslate",loadActionTypeMap);
        List<VehicleStatus> statusTypeList = Arrays.asList(VehicleStatus.values());
        result.put("status",statusTypeList);
        List<CustomTask> customTasks = customTaskService.getAllCustomTaskBySiteId(siteId);

        Map<String, String> vehicleTaskTypeMap = new HashMap<>();

        for (CustomTask vehicleTaskType : customTasks){
            String value = i18nService.getValueFromI18n(vehicleTaskType.getName());
            vehicleTaskTypeMap.put(vehicleTaskType.getCode(), value);
        }
        for (CustomTask vehicleTaskType : GlobalMemory.customTaskMap.values()){
            if(!vehicleTaskTypeMap.containsKey(vehicleTaskType.getCode())){
                String value = i18nService.getValueFromI18n(vehicleTaskType.getName());
                vehicleTaskTypeMap.put(vehicleTaskType.getCode(), value);
            }
        }

        result.put("taskTypeTranslate", vehicleTaskTypeMap);
        return result;
    }


    public Map<String, Object> getStationData(StatisticsSearchParam param, Integer siteId) {

        LocalDateTime startTime = param.getStartTime();
        LocalDateTime endTime = param.getEndTime();

        if(startTime == null || endTime == null || startTime.isAfter(endTime)) return null;
        param.setSiteId(siteId);
        Query query = param.buildQuery();


        Map<String,Map<String, StationHistoryReport>> resultMap = new HashMap<>();

        List<StationHistoryReport> stationHistoryReports = mongoTemplate.find(query,StationHistoryReport.class);

        for(StationHistoryReport stationHistoryReport : stationHistoryReports){
            String period = stationHistoryReport.getPeriod();
            String stationCode = stationHistoryReport.getStationCode();
            Map<String,StationHistoryReport> reportMap = resultMap.get(period);
            if(reportMap == null){
                reportMap = new HashMap<>();
            }
            reportMap.put(stationCode,stationHistoryReport);
            resultMap.put(period,reportMap);
        }


        Map<String,Object> result = new HashMap<>();
        result.put("taskData",resultMap);

        return result;
    }
}
