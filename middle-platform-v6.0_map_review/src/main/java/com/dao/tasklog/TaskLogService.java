package com.dao.tasklog;

import com.dao.common.PageResponseData;
import com.dao.common.SpringDataPageable;
import com.dao.common.error.ErrorDefinitionService;
import com.dao.common.log.RMSLogService;
import com.dao.entity.error.ErrorDefinition;
import com.dao.entity.error.ErrorLevel;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.CustomWaitAction;
import com.dao.task.TaskService;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author qianl
 * @description: 记录小车上报问题 和 系统操作任务日志
 * @date 2021/11/29
 */
@Service
@Slf4j
public class TaskLogService {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskLogRepository taskLogRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private ErrorDefinitionService errorDefinitionService;

    @Autowired
    private FormTemplateService formTemplateService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog( RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @LazyInjectOnce
    private TaskService taskService;

    @LazyInjectOnce
    private CustomTaskService customTaskService;



    /**
     * 小车任务操作日志 单条记录保存警报
     */
    public void saveTaskLog(String id,String taskId, Integer siteId, String vehicleCode, String vehicleModel,String vehicleType, List<String> loads, String deviceId, String chargerId, LogType logType, String logId,
                            String logName, String description, LogLevel logLevel, String locationId,List<AdditionalInfo> detail,String operator,String loadId,String storageId,Object... arguments){
        TaskLog taskLog = new TaskLog(id,taskId,siteId,vehicleCode,vehicleModel,vehicleType,loads,deviceId,chargerId,logType,logId,logName,description,logLevel,locationId,detail,operator,loadId,storageId,arguments);
        saveTaskLog(taskLog);
    }

    public void saveTaskLog(TaskLog taskLog){
        if(taskLog != null){
            taskLogRepository.save(taskLog);
        }
    }

    public void saveTaskLogs(List<TaskLog> taskLogs){
        taskLogRepository.saveAll(taskLogs);
    }

    public List<TaskLog> getTaskLogByTaskIdAndCellIdAndLogId(String taskId,String locationId,String logId){
        return taskLogRepository.findAllByTaskIdAndLocationIdAndLogId(taskId,locationId,logId);
    }

    public List<TaskLog> getTaskLogByTaskIdAndCellIdAndLogIdAndDesc(String taskId,String locationId,String logId,String desc){
        return taskLogRepository.findAllByTaskIdAndLocationIdAndLogIdAndDescription(taskId,locationId,logId,desc);
    }

    public TaskLog findById(String id){
        return taskLogRepository.findById(id).orElse(null);
    }

    public List<TaskLog> findByIds(List<String> id){
        return taskLogRepository.findAllByIds(id);
    }


    public List<TaskLog> getTaskLogs(String taskId,String vehicleCode){
        if(!StringUtils.isEmpty(taskId)){
            if(!StringUtils.isEmpty(vehicleCode)){
                return taskLogRepository.getTaskLogsByTaskIdAndVehicleCode(taskId,vehicleCode);
            }else{
                return taskLogRepository.getTaskLogsByTaskId(taskId);
            }
        }else{
            if(!StringUtils.isEmpty(vehicleCode)){
                return taskLogRepository.getTaskLogsByVehicleCode(vehicleCode);
            }else{
                return null;
            }
        }
    }

    /**
     * 查询小车任务日志
     */
    public PageResponseData<TaskLog> getTaskLogsByParams(TaskLogSearchParam param) throws Exception {

        Query query = param.buildQuery();

        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()){
            throw new Exception("页面参数异常，请调整每页显示记录条数");
        }
        //每页条数
        pageable.setPageSize(param.getSize());

        //查询出一共的条数
        Long total =  mongoTemplate.count(query, TaskLog.class);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage  = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        //查询
        List<TaskLog> list = mongoTemplate.find(query.with(pageable), TaskLog.class);
        String userLanguage= UserThreadLocalManager.getUserLanguage();
        this.processTaskLog(list,userLanguage);
        PageResponseData<TaskLog> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list,param.getCurrent(),param.getSize(),total.intValue(),totalPage);
        return pageResponseData;
    }

    /**
     * 处理任务日志 先调formatTaskLog 再调rmsLog日志
     * @param logType 日志类型
     * @param taskId 任务id
     * @param vehicleCode 小车id
     * @param deviceId 设备id
     * @param chargerId 充电桩id
     * @param siteId siteId
     * @param logId 日志code
     * @param logName 日志名称
     * @return
     */
    public void formatTaskLog(LogType logType,String taskId,String vehicleCode,String vehicleType,String vehicleModel,String deviceId,String chargerId,
                                 Integer siteId,String logId,String logName,Map<String,String> errData,String operator,String description,String loadId,String storageId,LogLevel logLevel,Object... arguments){
        try{
            if(logType == null) return ;
            String locationId = null;
            List<String> loads  = null;
            List<AdditionalInfo> additionalInfoList = new ArrayList<>();
            AdditionalInfo preInfo = new AdditionalInfo();
            AdditionalInfo curInfo = new AdditionalInfo();
            if(operator == null){
                operator = "system";
            }
            rmsLogService.debug(siteId,"记录任务日志,当前taskId[{}],logType[{}],vehicleCode[{}],deviceId[{}],chargerId[{}],logId[{}],logName[{}],logId[{}],logLevel[{}]", taskId,logType,vehicleCode,deviceId,chargerId,logId,logName,logId,logLevel);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(!StringUtils.isEmpty(taskId)){
                if(taskId.contains("-")){
                    String[] strings = taskId.split("-");
                    taskId = strings[0];
                }
                VehicleTask executeTask = commonSiteMemory.getTaskFromExecute(taskId);
                VehicleTask pipelineTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                if(executeTask!=null){
                    if(StringUtils.isEmpty(vehicleCode)){
                        vehicleCode = executeTask.getCurrentVehicleCode();
                    }
                    if(StringUtils.isEmpty(vehicleType)){
                        vehicleType = executeTask.getVehicleType();
                    }
                    if(StringUtils.isEmpty(vehicleModel)){
                        vehicleModel = executeTask.getVehicleModel();
                    }
                    if(StringUtils.isEmpty(chargerId)){
                        chargerId = executeTask.getChargerId();
                    }
                    //todo 根据任务id 获取充电桩 和设备信息？
                }else{
                    if(pipelineTask!=null){
                        if(StringUtils.isEmpty(vehicleCode)){
                            vehicleCode = pipelineTask.getCurrentVehicleCode();
                        }
                        if(StringUtils.isEmpty(vehicleType)){
                            vehicleType = pipelineTask.getVehicleType();
                        }
                        if(StringUtils.isEmpty(vehicleModel)){
                            vehicleModel = pipelineTask.getVehicleModel();
                        }
                        if(StringUtils.isEmpty(chargerId)){
                            chargerId = pipelineTask.getChargerId();
                        }
                        //todo 根据任务id 获取充电桩 和设备信息？
                    }
                }
            }
            if(StringUtils.isEmpty(taskId)){
                return;
            }
            rmsLogService.debug(siteId,"记录任务日志,当前logType[{}],获取当前系统关联信息",logType);
            String id = taskId+"_"+logType;
            if(logType.equals(LogType.VEHICLE)){
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
                if(vehicleInfo != null){
                    //获取当前小车点位 和 自身载具
                    locationId = vehicleInfo.getCurrentLocationId();
                    vehicleType = vehicleInfo.getVehicleType();
                    if(!CollectionUtils.isEmpty(vehicleInfo.getContainers())){
                        loads = vehicleInfo.getContainers().stream().map(Container::getLoadUniqueId).collect(Collectors.toList());
                    }
                }
                ErrorDefinition errorDefinition = errorDefinitionService.getErrorDefinition(logId, vehicleType);
                if(null != errorDefinition){
                    description = errorDefinition.getDescription();
                    ErrorLevel level = errorDefinition.getLevel();
                    if(level != null){
                        if(level.equals(ErrorLevel.INFO)){ logLevel = LogLevel.INFO;}
                        if(level.equals(ErrorLevel.WARN)){ logLevel = LogLevel.WARN;}
                        if(level.equals(ErrorLevel.ERROR)){ logLevel = LogLevel.ERROR;}
                    }
                    if(!CollectionUtils.isEmpty(errorDefinition.getAdditionalInfo())){
                        for (String s : errorDefinition.getAdditionalInfo().keySet()) {
                            AdditionalInfo addInfo = new AdditionalInfo();
                            addInfo.setKey(s);
                            addInfo.setValue(errorDefinition.getAdditionalInfo().get(s));
                            additionalInfoList.add(addInfo);
                        }
                    }
                }
                if(locationId != null){
                    id = id + "_" + locationId;
                }
                if("3010".equals(logId)){
                    id = id+"_"+System.currentTimeMillis();
                }
            }else if(logType.equals(LogType.DEVICE)){
                if(deviceId != null){
                    id = id + "_" + deviceId;
                }
                //todo 设备错误等级？ 日志等级？
            }else if(logType.equals(LogType.CHARGER)){
                //todo 充电桩错误等级？ 日志等级？
                if(chargerId != null){
                    id = id + "_" + chargerId;
                }
            }
            if(logLevel != null){
                id = id + "_" + logLevel;
            }
            if(logId != null){
                id = id + "_" + logId;
            }
            if (LogType.WEBHOOK.equals(logType)) {
                saveTaskLog(null,taskId,siteId,vehicleCode,vehicleModel,vehicleType,loads,deviceId,chargerId,logType,logId,logName,description, logLevel,locationId, additionalInfoList,operator,loadId,storageId,arguments);
            } else {
                saveTaskLog(id,taskId,siteId,vehicleCode,vehicleModel,vehicleType,loads,deviceId,chargerId,logType,logId,logName,description, logLevel,locationId, additionalInfoList,operator,loadId,storageId,arguments);
            }
        }catch (Exception e){
            rmsLogService.error(siteId,e,e.getMessage());
        }
    }

    /**
     * 任务日志根据I18N格式化
     *
     * @return
     */
    public List<TaskLog> processTaskLog(List<TaskLog> TaskLogList, String languageType) {
        if (CollectionUtils.isEmpty(TaskLogList)) {
            return new ArrayList<>(TaskLogList);
        }

        Map<String, CustomTask> customTaskMap = new HashMap<>();
        for (TaskLog TaskLog : TaskLogList) {
            String taskId = TaskLog.getTaskId();
            Object[] reasonParam = TaskLog.getArguments();
            if(reasonParam != null){
                if(taskId != null){
                    CustomTask customTask = customTaskMap.get(taskId);
                    if(customTask == null){
                        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(TaskLog.getSiteId());
                        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                        if(vehicleTask == null){
                            vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                            if(vehicleTask == null){
                                vehicleTask = taskService.getTaskHistoryById(taskId);
                            }
                        }
                        if(vehicleTask != null){
                            customTask = customTaskService.getCustomTaskByCustomCode(vehicleTask.getSiteId(),vehicleTask.getCustomCode());
                            if(customTask != null){
                                customTaskMap.put(taskId,customTask);
                            }
                        }
                    }
                    if(customTask != null){
                        for(int i = 0;i < reasonParam.length;i++){
                            try {
                                Object reason = reasonParam[i];
                                if(reason == null){
                                    continue;
                                }
                                String param = String.valueOf(reasonParam[i]);
                                if(!CollectionUtils.isEmpty(customTask.getCustomActions())){
                                    CustomAction customAction = customTask.getCustomActions().get(param);
                                    if(customAction != null){
                                        param = i18nService.getValueFromI18n(customAction.getName());
                                    }else{
                                        if(!CollectionUtils.isEmpty(customTask.getCustomWaits())){
                                            CustomWaitAction customWaitAction = customTask.getCustomWaits().get(param);
                                            if(customWaitAction != null){
                                                param = i18nService.getValueFromI18n(customWaitAction.getName());
                                            }else{
                                                if(!CollectionUtils.isEmpty(customTask.getCustomPreActions())){
                                                    CustomAction preAction = customTask.getCustomPreActions().get(param);
                                                    if(preAction != null){
                                                        param = i18nService.getValueFromI18n(preAction.getName());
                                                    }
                                                }
                                            }
                                        }else{
                                            if(!CollectionUtils.isEmpty(customTask.getCustomPreActions())){
                                                CustomAction preAction = customTask.getCustomPreActions().get(param);
                                                if(preAction != null){
                                                    param = i18nService.getValueFromI18n(preAction.getName());
                                                }
                                            }
                                        }
                                    }
                                }
                                String trans = i18nService.getValueFromI18nByLanguage(param, UserThreadLocalManager.getUserLanguage());
                                if(trans == null){
                                    trans = "";
                                }
                                reasonParam[i] = trans;
                            }catch (Exception e){
                                e.printStackTrace();
                            }
                        }
                    }
                }
            }

            List<String> keys = new ArrayList<>();
            keys.add(TaskLog.getLogName());
            keys.add(TaskLog.getDescription());
            if (!CollectionUtils.isEmpty(TaskLog.getDetail())) {
                TaskLog.getDetail().forEach(item -> keys.add(item.getKey()));
            }
            Map<String, String> valueMap = i18nService.batchGetValueFromI18N(keys, languageType);
            if (reasonParam != null && reasonParam.length > 0) {
                String detailValue = valueMap.get(TaskLog.getDescription());
                FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, reasonParam);
                TaskLog.setDescription(ft.getMessage());

                String logName = valueMap.get(TaskLog.getLogName());
                FormattingTuple logNameFT = MessageFormatter.arrayFormat(logName, reasonParam);
                TaskLog.setLogName(logNameFT.getMessage());
            }else{
                TaskLog.setDescription(valueMap.get(TaskLog.getDescription()));
                TaskLog.setLogName(valueMap.get(TaskLog.getLogName()));
            }
            if (!CollectionUtils.isEmpty(TaskLog.getDetail())) {
                TaskLog.getDetail().forEach(item -> item.setKey(valueMap.get(item.getKey())));
            }
        }
        return TaskLogList;
    }

}
