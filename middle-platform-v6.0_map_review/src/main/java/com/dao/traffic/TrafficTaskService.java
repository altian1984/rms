package com.dao.traffic;


import com.dao.common.log.RMSLogService;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.message.MessagePub;
import com.dao.task.TaskDispatcher;
import com.dao.task.TaskManager;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * @author：wangrifeng
 * @date: 2020/7/7
 */
@Slf4j
@Service
public class TrafficTaskService {

    @Value("${thread_sleep_time}")
    private int threadSleepTime;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskDispatcher taskDispatcher;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @LazyInjectOnce
    private TaskManager taskManager;


    /**
     * 任务结束通知
     * @param pathActionTask
     */
    public void taskFinish(PathActionTask pathActionTask) {
        if(!commonSiteMemoryManager.isSystemLock()){
            return;
        }
        if (pathActionTask.getSiteId() == null || pathActionTask.getVehicleUniqueId() == null) {
            rmsLogService.error(pathActionTask.getSiteId(), "发送finish消息未填写siteId或vehicleCode!");
            return;
        }
        Integer siteId = pathActionTask.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.taskFinished(pathActionTask);
        taskManager.taskPoolHandler(commonSiteMemory).doExecute(pathActionTask.getSiteId(), pathActionTask.getTaskId(), commonSiteMemory);
    }

    /**
     * 任务取消成功通知
     * @param pathActionTask
     */
    public void taskCancel(PathActionTask pathActionTask) {
        if(!commonSiteMemoryManager.isSystemLock()){
            rmsLogService.error(pathActionTask.getSiteId(), "当前系统不是主服务!");
            return;
        }
        if (pathActionTask.getSiteId() == null || pathActionTask.getVehicleUniqueId() == null) {
            rmsLogService.error(pathActionTask.getSiteId(), "任务取消未填写siteId或vehicleCode!");
            return;
        }
        Integer siteId = pathActionTask.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.trafficCancelled(pathActionTask);
        rmsLogService.debug(pathActionTask.getSiteId(), "小车[{}]任务[{}]取消成功!", pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId());
        //taskDispatcher.taskCanceled(vehicleTask,pathActionTask);
    }

    /**
     * 任务取消成功通知
     * @param pathActionTask
     */
    public void taskCancelled(PathActionTask pathActionTask) {
        if(!commonSiteMemoryManager.isSystemLock()){
            rmsLogService.error(pathActionTask.getSiteId(), "当前系统不是主服务!");
            return;
        }
        if (pathActionTask.getSiteId() == null || pathActionTask.getVehicleUniqueId() == null) {
            rmsLogService.error(pathActionTask.getSiteId(), "任务取消未填写siteId或vehicleCode!");
            return;
        }
        Integer siteId = pathActionTask.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
        taskDispatcher.taskCanceled(vehicleTask,pathActionTask);
    }

    /**
     * 任务重算通知
     * @param vehicleNoChangeDTO
     */
    public void reExecuting(VehicleNoChangeDTO vehicleNoChangeDTO) {
        if (vehicleNoChangeDTO.getSiteId() == null || vehicleNoChangeDTO.getVehicleUniqueId() == null) {
            rmsLogService.error(vehicleNoChangeDTO.getSiteId(), "任务取消未填写siteId或vehicleCode!");
            return;
        }
        rmsLogService.debug(vehicleNoChangeDTO.getSiteId(), true, "小车[{}]任务[{}]nochange已发送，是否需要重算[{}],是否需要回复[{}]!", vehicleNoChangeDTO.getVehicleCode(), vehicleNoChangeDTO.getTaskId(), vehicleNoChangeDTO.getNeedReloadPath(), vehicleNoChangeDTO.getIsAck());
        taskDispatcher.reExecute(vehicleNoChangeDTO);
    }

    public void sendVehicleUiMessage(Integer siteId) {
        if (commonSiteMemoryManager.isSystemLock()) {
            try {
                messagePub.sendUiMessage(siteId);
                messagePub.sendVehicleStatusUiMessage(siteId);
            } catch (Exception e) {
                rmsLogService.error(siteId, "sendVehicleUiMessage线程异常[{}]!", Util.getExceptionInfo(e));
            }
        }
    }

    /**
     * 判断小车状态是否正常
     * @param siteId
     * @param taskId
     * @return
     */
    public boolean checkVehicleTaskStatus(Integer siteId,String taskId){
        if(taskId == null){
            return true;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        return taskDispatcher.checkVehicleTaskStatus(vehicleTask,commonSiteMemory);
    }

    /**
     * 判断小车状态是否正常
     * @param siteId
     * @param taskId
     * @return
     */
    public boolean checkVehicleTaskStatus(Integer siteId,String taskId,VehicleInfo vehicleInfo){
        if(taskId == null){
            return true;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        return taskDispatcher.checkVehicleTaskStatus(vehicleTask,commonSiteMemory,vehicleInfo);
    }

}
