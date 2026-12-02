package com.dao.task;

import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.GlobalMemory;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.CustomWaitAction;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.tasklog.*;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;

@Component
@Slf4j
public class TaskFailedReasonService {

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private I18nService i18nService;

    public void startPrepare(CommonSiteMemory commonSiteMemory) {
        Map<String, VehicleTask> pipelineTaskMap = commonSiteMemory.getPipelineTaskMap();
        Map<String, Map<String, VehicleTaskPrepare>> taskFailedReasons = commonSiteMemory.getTaskFailedReasons();
        if (null == pipelineTaskMap || pipelineTaskMap.isEmpty()) {
            taskFailedReasons.clear();
            commonSiteMemory.setTaskFailedReasons(new NullSafeConcurrentMap<>());
        }
        boolean recoverTaskFailedLog = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "All", "recoverTaskFailedLog", false);
        if(!CollectionUtils.isEmpty(taskFailedReasons) && recoverTaskFailedLog){
            try {
                findResourceFailed(taskFailedReasons,commonSiteMemory);
            }catch (Exception e){
                e.printStackTrace();
            }
        }
    }

    public void saveVehicleTaskPrepare(CommonSiteMemory commonSiteMemory, String taskId, String vehicleUniqueId,VehicleTaskPrepare vehicleTaskPrepare) {
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
        if(vehicleTask == null){
            return;
        }
        if(!vehicleTask.isQueryFailedReason()){
            //页面查询这个任务的失败原因时在开始记录，否则就不记录，降低内存使用
            return;
        }
        Map<String, Map<String, VehicleTaskPrepare>> taskFailedReasons = commonSiteMemory.getTaskFailedReasons();
//        if (taskFailedReasons.containsKey(taskId)) {
            Map<String, VehicleTaskPrepare> vehicleTaskPrepareMap = taskFailedReasons.get(taskId);
            if(vehicleTaskPrepareMap == null){
                vehicleTaskPrepareMap = new HashMap<>();
            }
            vehicleTaskPrepareMap.put(vehicleUniqueId,vehicleTaskPrepare);
            taskFailedReasons.put(taskId, vehicleTaskPrepareMap);
//        boolean recoverTaskFailedLog = formTemplateService.getParamValue(commonSiteMemory.getSiteId(), "All", "recoverTaskFailedLog", true);
//        if(recoverTaskFailedLog && vehicleTask != null && vehicleTask.getCurrentStepId() != null && vehicleTask.getCurrentStepId() != 0){
//            //任务从执行队列转会prepare
//            buildPathFailed(vehicleTask,vehicleTaskPrepare);
//        }
//        }
    }

    public void saveVehicleTaskPrepare(CommonSiteMemory commonSiteMemory, String taskId, Map<String, VehicleTaskPrepare> vehicleTaskPrepares) {
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
        if(vehicleTask == null){
            return;
        }
        if(!vehicleTask.isQueryFailedReason()){
            //页面查询这个任务的失败原因时在开始记录，否则就不记录，降低内存使用
            return;
        }
        Map<String, Map<String, VehicleTaskPrepare>> taskFailedReasons = commonSiteMemory.getTaskFailedReasons();
        if (taskFailedReasons.containsKey(taskId)) {
            taskFailedReasons.put(taskId, vehicleTaskPrepares);
        }
    }

    public Map<String, VehicleTaskPrepare> queryTaskFailedReason(CommonSiteMemory commonSiteMemory, String taskId, Map<String, VehicleTask> pipelineTaskMap) {
        Map<String, Map<String, VehicleTaskPrepare>> taskFailedReasons = commonSiteMemory.getTaskFailedReasons();
        if (null == pipelineTaskMap) {
            taskFailedReasons.clear();
            commonSiteMemory.setTaskFailedReasons(new NullSafeConcurrentMap<>());
        } else if (!pipelineTaskMap.containsKey(taskId)) {
            removeTaskFailedReason(taskFailedReasons, taskId);
        } else {
            if (!taskFailedReasons.containsKey(taskId)) {
                taskFailedReasons.put(taskId, new HashMap<>());
            }

            VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
            if(vehicleTask != null){
                vehicleTask.setQueryFailedReason(true);
            }

            return taskFailedReasons.get(taskId);

//            int count = 0;
//            while (null == vehicleTaskPrepareMap && count < 50) {
//                vehicleTaskPrepareMap = taskFailedReasons.get(taskId);
//                count ++;
//                try {
//                    Thread.sleep(100);
//                } catch (InterruptedException e) {
//                    e.printStackTrace();
//                }
//            }

//            if (null != vehicleTaskPrepareMap) {
//                Map<String, VehicleTaskPrepare> reason = new HashMap<>();
//                Iterator<Map.Entry<String, VehicleTaskPrepare>> iterator = vehicleTaskPrepareMap.entrySet().iterator();
//                while (iterator.hasNext()) {
//                    Map.Entry<String, VehicleTaskPrepare> entry = iterator.next();
//                    String clone = Util.GSON.toJson(vehicleTaskPrepareMap);
//                    reason.put(entry.getKey(), Util.GSON.fromJson(clone, VehicleTaskPrepare.class));
//                }
//                removeTaskFailedReason(taskFailedReasons, taskId);
//                return reason;
//            }

//            String clone = Util.GSON.toJson(vehicleTaskPrepareMap);
//            Map<String, VehicleTaskPrepare> reason = SerializationUtils.clone((HashMap<String, VehicleTaskPrepare>) vehicleTaskPrepareMap);
//            return reason;
        }
        return null;

    }

    public void removeTaskFailedReason(Map<String, Map<String, VehicleTaskPrepare>> taskFailedReasons, String taskId) {
        taskFailedReasons.remove(taskId);
    }

    private void findResourceFailed(Map<String,Map<String,VehicleTaskPrepare>> vehicleTaskPrepareMap,CommonSiteMemory commonSiteMemory){
        String logId = "prepareFailed";

        Map<String, TaskLog> taskLogMap = new HashMap<>();
        for(Map.Entry<String,Map<String,VehicleTaskPrepare>> taskEntry : vehicleTaskPrepareMap.entrySet()){
            String taskId = taskEntry.getKey();
            Map<String,VehicleTaskPrepare> vehicleTaskPrepares = taskEntry.getValue();
            if(!CollectionUtils.isEmpty(vehicleTaskPrepares)){
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                if(vehicleTask != null){
                    Integer siteId = vehicleTask.getSiteId();
                    Integer step = vehicleTask.getCurrentStepId();
                    if(step == null){
                        step = 0;
                    }
                    for(VehicleTaskPrepare vehicleTaskPrepare : vehicleTaskPrepares.values()){
                        String vehicleCode = vehicleTaskPrepare.getVehicleCode();
                        String locationId = "-1";
                        VehicleInfo vehicleInfo = null;
                        if(vehicleTaskPrepare.getVehicleUniqueId() == null){
                            vehicleCode = "NONE";
                        }else{
                            vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleTaskPrepare.getVehicleUniqueId());
                            if(vehicleInfo != null){
                                locationId = vehicleInfo.getCurrentLocationId();
                            }
                        }

                        if(!CollectionUtils.isEmpty(vehicleTaskPrepare.getFailedReasonKeys())){
                            for(String key : vehicleTaskPrepare.getFailedReasonKeys().keySet()){
                                String failedKey = vehicleTaskPrepare.getFailedReasonKeys().get(key);
                                List<String> params = null;
                                if(!CollectionUtils.isEmpty(vehicleTaskPrepare.getFailedReasonParams())){
                                    params = vehicleTaskPrepare.getFailedReasonParams().get(key);
                                }
                                StringBuilder id = new StringBuilder(taskId + "_" + locationId + "_" + logId + "_" + vehicleCode + "_" + failedKey);

                                TaskLog taskLog = createFailedTaskLog(null,id.toString(),siteId,taskId,vehicleCode,locationId,logId,step,failedKey,params,vehicleInfo);
                                taskLogMap.put(id.toString(),taskLog);
                                break;
                            }
                        }else{
                            String description = "wcs.taskException.task.prepareFailed";
                            String id = taskId+"_"+locationId+"_"+logId+"_"+vehicleCode+"_"+description;
                            TaskLog taskLog = createFailedTaskLog(null,id,siteId,taskId,vehicleCode,locationId,logId,step,description,null,vehicleInfo);
                            taskLogMap.put(id,taskLog);
                        }
                    }
                }
            }
        }
        if(!CollectionUtils.isEmpty(taskLogMap)){
            List<TaskLog> taskLogs = taskLogService.findByIds(new ArrayList<>(taskLogMap.keySet()));
            for(TaskLog taskLog : taskLogs){
                List<AdditionalInfo> additionalInfos = taskLog.getDetail();
                for(AdditionalInfo additionalInfo : additionalInfos){
                    if("count".equals(additionalInfo.getKey())){
                        String count = additionalInfo.getValue();
                        if(StringUtils.isEmpty(count)){
                            count = "0";
                        }
                        additionalInfo.setValue(String.valueOf(Integer.parseInt(count)+1));
                        break;
                    }
                }
                taskLog.setUpdateTime(LocalDateTime.now());
                taskLogMap.remove(taskLog.getId());
            }
            taskLogs.addAll(taskLogMap.values());
            taskLogService.saveTaskLogs(taskLogs);
        }
    }

    public TaskLog createFailedTaskLog(TaskLog taskLog,String id,Integer siteId,String taskId,String vehicleCode,String locationId,String logId,Integer step,String description,List<String> params,VehicleInfo vehicleInfo){
        if(taskLog == null){
            taskLog = new TaskLog();
            taskLog.setId(id);
            //当前是新增
            taskLog.setSiteId(siteId);
            taskLog.setTaskId(taskId);
            taskLog.setVehicleCode(vehicleCode);
            if(vehicleInfo != null){
                taskLog.setVehicleType(vehicleInfo.getVehicleType());
                taskLog.setVehicleModel(vehicleInfo.getVehicleModel());
            }
            taskLog.setLocationId(locationId);
            taskLog.setLogType(LogType.SYSTEM);
            taskLog.setLogLevel(LogLevel.INFO);
            taskLog.setLogId(logId);
            taskLog.setLogName(logId);
            List<AdditionalInfo> additionalInfos = new ArrayList<>();
            AdditionalInfo additionalInfo = new AdditionalInfo();
            additionalInfo.setKey("step");
            additionalInfo.setValue(String.valueOf(step));
            additionalInfos.add(additionalInfo);
            AdditionalInfo count = new AdditionalInfo();
            count.setKey("count");
            count.setValue("0");
            additionalInfos.add(count);
            taskLog.setDetail(additionalInfos);
            taskLog.setOperator("system");
            taskLog.setDescription(description);
            if(params != null){
                taskLog.setArguments(params.toArray());
            }
        }
        List<AdditionalInfo> additionalInfos = taskLog.getDetail();
        for(AdditionalInfo additionalInfo : additionalInfos){
            if("count".equals(additionalInfo.getKey())){
                String count = additionalInfo.getValue();
                if(StringUtils.isEmpty(count)){
                    count = "0";
                }
                additionalInfo.setValue(String.valueOf(Integer.parseInt(count)+1));
                break;
            }
        }
        taskLog.setUpdateTime(LocalDateTime.now());
        return taskLog;
    }

    public void saveTaskLog(TaskLog taskLog,String id,Integer siteId,String taskId,String vehicleCode,String locationId,String logId,Integer step,String description,List<String> params,VehicleInfo vehicleInfo){
        createFailedTaskLog(taskLog, id, siteId, taskId, vehicleCode, locationId, logId, step, description, params, vehicleInfo);
        taskLogService.saveTaskLog(taskLog);
    }

    public Map<String,VehicleTaskPrepare> getTaskFailedReasonById(CommonSiteMemory commonSiteMemory,String taskId){
        Map<String, VehicleTaskPrepare> vehicleTaskPrepareMap = new HashMap<>();
        CustomTask customTask = commonSiteMemory.getVehicleCustomTask(taskId);
        Map<String, VehicleTask> pipelineTaskMap = commonSiteMemory.getPipelineTaskMap();
        Map<String,VehicleTaskPrepare> taskPrepareMap = queryTaskFailedReason(commonSiteMemory, taskId, pipelineTaskMap);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
        if(vehicleTask == null){
            vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        }
        if (null != taskPrepareMap && vehicleTask != null) {
            List<String> vehicleUniqueIds = vehicleTask.getCanUseVehicles();
            if(!CollectionUtils.isEmpty(vehicleUniqueIds)){
                if(TaskStatus.New.equals(vehicleTask.getTaskStatus())){
                    taskPrepareMap.putAll(commonSiteMemory.getVehicleCanNotUse());
                }
                VehicleTaskPrepare taskPrepare = commonSiteMemory.getTaskCanNotPrepare().get(taskId);
                if(taskPrepare != null){
                    taskPrepareMap.put(taskId,taskPrepare);
                }
                Iterator<String> prepareIterator = taskPrepareMap.keySet().iterator();
                while (prepareIterator.hasNext()){
                    String vehicleUniqueId = prepareIterator.next();
                    if(!vehicleUniqueIds.contains(vehicleUniqueId) && !taskId.equals(vehicleUniqueId) && !"NONE".equals(vehicleUniqueId)){
                        continue;
                    }
                    VehicleTaskPrepare vehicleTaskPrepare = taskPrepareMap.get(vehicleUniqueId);
                    if(vehicleTaskPrepare == null){
                        continue;
                    }
                    String vehicleType = vehicleTaskPrepare.getVehicleType();
                    String translateParam = i18nService.getValueFromI18nByLanguage(vehicleType, UserThreadLocalManager.getUserLanguage());
                    if(translateParam == null){
                        translateParam = vehicleType;
                    }
                    vehicleTaskPrepare.setVehicleTypeName(translateParam);
                    List<String> reason = new ArrayList<>();
                    for(Map.Entry<String,String> entry:vehicleTaskPrepare.getFailedReasonKeys().entrySet()){
                        String key = entry.getKey();
                        String value = entry.getValue();
                        List<String> params = vehicleTaskPrepare.getFailedReasonParams().get(key);
                        String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
                        if(translateValue != null){
                            if(CollectionUtils.isEmpty(params)){
                                params = new ArrayList<>();
                            }
                            List<String> reasonParam = new ArrayList<>();
                            for(String param: params){
                                if(customTask != null){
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
                                }
                                String vehicleTypeName = i18nService.getValueFromI18nByLanguage(param, UserThreadLocalManager.getUserLanguage());
                                if(vehicleTypeName == null){
                                    vehicleTypeName = "";
                                }
                                reasonParam.add(vehicleTypeName);
                            }
                            FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                            reason.add(ft.getMessage());
                        }
                    }
                    vehicleTaskPrepare.setFailedReasons(reason);
                    vehicleTaskPrepareMap.put(vehicleUniqueId,vehicleTaskPrepare);
                }
            }
        }
        return vehicleTaskPrepareMap;
    }
}
