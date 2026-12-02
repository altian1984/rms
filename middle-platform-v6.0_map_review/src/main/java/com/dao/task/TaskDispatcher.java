package com.dao.task;



import com.dao.matrixMap.dto.AStarPathDTO;
import com.google.gson.reflect.TypeToken;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.load.Load;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.*;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.*;
import com.dao.traffic.PathActionTask;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import java.lang.reflect.Type;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

@Component
@Slf4j
public class TaskDispatcher {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;


    private TaskHandlerBase findByTaskType(VehicleTask vehicleTask) {
        String item = vehicleTask.getItem();
        TaskHandlerBase taskHandlerBase = null;
        if(item != null){
            taskHandlerBase = SpringUtil.getBeanByName(Constant.VEHICLE_TASK+item,TaskHandlerBase.class);
        }
        if(taskHandlerBase == null){
            taskHandlerBase = (TaskHandlerBase) SpringUtil.getBean(Constant.VEHICLE_TASK+VehicleTaskType.CUSTOM.toString());
        }
        return taskHandlerBase;
    }

    public VehicleTask submit(VehicleTask vehicleTask) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            return taskHandlerBase.submit(vehicleTask, commonSiteMemory);
        }
        return vehicleTask;
    }

    public ResultDTO<VehicleTaskPrepare> prepare(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, MemoryNeedLockDTO memoryNeedLockDTO) {
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            return taskHandlerBase.prepare(vehicleTask, commonSiteMemory, memoryNeedLockDTO);
        }
        ResultDTO<VehicleTaskPrepare> resultDTO = new ResultDTO<>();
        resultDTO.setCode("-1");
        return resultDTO;
    }

    public void execute(VehicleTask vehicleTask) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            taskHandlerBase.execute(vehicleTask, commonSiteMemory);
        }

    }

    public PathActionTask getStepTaskTarget(String vehicleId,String currentLocationId,Integer currentAngle,Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        PathActionTask lockTask = commonSiteMemory.getPathActionTaskMap().get(vehicleId);
        if(lockTask == null){
            //当前不存在锁格任务，不需要动态切换路径
            return null;
        }
        VehicleTask vehicleTask = commonSiteMemory.getExecuteTaskMap().get(lockTask.getTaskId());
        if(vehicleTask == null){
            return null;
        }
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            return taskHandlerBase.getStepTaskTargetLocation(vehicleId, currentLocationId, currentAngle, commonSiteMemory);
        }
        return null;
    }

    public void buildStepTaskTarget(PathActionTask pathActionTask, AStarPathDTO aStarPathDTO, String vehicleId, CommonSiteMemory commonSiteMemory) {
        if(pathActionTask != null && aStarPathDTO != null){
            VehicleTask vehicleTask = commonSiteMemory.getExecuteTaskMap().get(pathActionTask.getTaskId());
            TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
            if (taskHandlerBase != null) {
                taskHandlerBase.buildStepTaskPath(pathActionTask, aStarPathDTO, vehicleId, commonSiteMemory);
            }
        }
    }

    @TaskSync
    public void release(VehicleTask vehicleTask) {
        if (vehicleTask != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
            TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
            if (taskHandlerBase != null) {
                taskHandlerBase.release(vehicleTask, commonSiteMemory);
            }
        }
    }

    public void end(VehicleTask vehicleTask, Integer currentStepId) {
        if (vehicleTask != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
            TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
            if (taskHandlerBase != null) {
                rmsLogService.info(vehicleTask.getSiteId(), "任务end:[{}][{}][{}]", vehicleTask.getTaskId(), currentStepId, vehicleTask.getCurrentActionCode());
                taskHandlerBase.end(vehicleTask, currentStepId, commonSiteMemory);
            }
        }
    }

    @TaskSync
    public void taskCanceled(VehicleTask vehicleTask,PathActionTask pathActionTask) {
        if (vehicleTask != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
            TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
            if (taskHandlerBase != null) {
                //updateTaskLoad(vehicleTask);
                taskHandlerBase.taskCanceled(vehicleTask, pathActionTask, commonSiteMemory);
                //commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
            }
        }
    }

    /**
     * 重算任务
     *
     *
     * @param vehicleNoChangeDTO
     */
    public void reExecute(VehicleNoChangeDTO vehicleNoChangeDTO) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleNoChangeDTO.getSiteId());
        VehicleTask vehicleTask = null;
        if(vehicleNoChangeDTO.getTaskId() != null){
            vehicleTask = commonSiteMemory.getTaskFromExecute(vehicleNoChangeDTO.getTaskId());
        }else{
            vehicleTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleNoChangeDTO.getVehicleCode(),vehicleNoChangeDTO.getVehicleModel());
        }
        VehicleNoChangeDTO noChange = commonSiteMemory.getFormVehicleNextCellNoChange(vehicleNoChangeDTO.getVehicleCode(),vehicleNoChangeDTO.getVehicleModel());
        if(noChange != null && vehicleNoChangeDTO.getTaskId() == null){
            //当前已经有nochange在申请
            rmsLogService.debug(vehicleNoChangeDTO.getSiteId(),"小车[{}][{}]已在申请新路径!",vehicleNoChangeDTO.getVehicleModel(),vehicleNoChangeDTO.getVehicleCode());
            return;
        }
        if(vehicleTask != null && (TaskStatus.Executing.equals(vehicleTask.getTaskStatus()) || TaskStatus.Wait.equals(vehicleTask.getTaskStatus()) || TaskStatus.New.equals(vehicleTask.getTaskStatus()))){
            rmsLogService.debug(vehicleNoChangeDTO.getSiteId(),"收到小车[{}]任务[{}]的nochange申请!",vehicleNoChangeDTO.getVehicleCode(),vehicleNoChangeDTO.getTaskId());
            try{
                TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
                if (taskHandlerBase != null) {
                    PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel());
                    taskHandlerBase.saveTaskPathHistory(pathActionTask,vehicleTask.getCurrentActionCode(),null,vehicleTask.getTaskId(),vehicleTask.getSiteId(), vehicleTask.getCurrentStepId(), false);
                }
            } catch (Exception e){
                rmsLogService.error(commonSiteMemory.getSiteId(),"小车[{}]重算任务[{}]记录历史时出现异常:{}!",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),Util.getExceptionInfo(e));
            }
            reExecute(vehicleTask,vehicleNoChangeDTO,commonSiteMemory);
        }else{
            if(vehicleTask != null && (vehicleTask.getTaskStatus().equals(TaskStatus.Finished) || vehicleTask.getTaskStatus().equals(TaskStatus.Cancelled))){
                commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
            }
            rmsLogService.debug(vehicleNoChangeDTO.getSiteId(),"当前小车[{}]无任务!",vehicleNoChangeDTO.getVehicleCode());
            commonSiteMemory.saveToVehicleNextCellNoChange(vehicleNoChangeDTO);
        }

    }

    @TaskSync
    public void reExecute(VehicleTask vehicleTask,VehicleNoChangeDTO vehicleNoChangeDTO,CommonSiteMemory commonSiteMemory){
        if(vehicleTask == null){
            return;
        }
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if(taskHandlerBase != null){
            taskHandlerBase.reExecute(vehicleTask, vehicleNoChangeDTO, commonSiteMemory);
        }
    }

    @TaskSync
    public void error(VehicleTask vehicleTask) {
        if (vehicleTask == null) {
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            taskHandlerBase.error(vehicleTask, commonSiteMemory);
        }
    }

    public TaskLimiter checkTaskLimit(VehicleTask vehicleTask,String code,String type,List<TaskLimiter> taskLimits) {
        if (vehicleTask == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleTask.getSiteId());
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            return taskHandlerBase.taskPrepareLimit(vehicleTask,code,type,taskLimits, commonSiteMemory);
        }
        return null;
    }

    public Map<String, VehicleScore> findCanUseVehicles(VehicleTask vehicleTask,CustomTask customTask, CommonSiteMemory commonSiteMemory){
        if (customTask == null) {
            return null;
        }
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            return taskHandlerBase.findCustomTaskCanUseVehicle(vehicleTask, customTask, commonSiteMemory);
        }
        return null;
    }

    public List<String> sortFindResource(Map<String, AppointResource> appointResourceMap, VehicleTask vehicleTask, String actionName, String actionCode, Map<String,Object> replaceParam, Map<String,Object> appointTargetMap, VehicleTaskPrepare vehicleTaskPrepare){
        if (vehicleTask == null) {
            return null;
        }
        TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
        if (taskHandlerBase != null) {
            return taskHandlerBase.sortFindResource(appointResourceMap, vehicleTask, actionName, actionCode, replaceParam, appointTargetMap, vehicleTaskPrepare);
        }
        return null;
    }

    /**
     * 判断小车当前状态
     * @param vehicleTask
     * @param commonSiteMemory
     * @return
     */
    public boolean checkVehicleTaskStatus(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory){
        boolean flag = true;
        if(vehicleTask == null){
            return flag;
        }
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
        return checkVehicleTaskStatus(vehicleTask, commonSiteMemory,vehicleInfo);
    }

    public boolean skipTask(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory){
        boolean flag = false;
        if(vehicleTask != null){
            try {
                flag = findByTaskType(vehicleTask).skipTask(vehicleTask.getTaskId(),commonSiteMemory);
            }catch (Exception e){
                rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]尝试跳过出现异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
            }
        }
        return flag;
    }

    /**
     * 判断小车当前状态
     * @param vehicleTask
     * @param commonSiteMemory
     * @return
     */
    public boolean checkVehicleTaskStatus(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory,VehicleInfo vehicleInfo){
        boolean flag = true;
        if(vehicleTask == null){
            return flag;
        }
        if(vehicleInfo == null){
            rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]的使用的小车[{}]不存在!",vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode());
            return flag;
        }
        PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
        if(pathActionTask == null){
            //锁格内存不存在可能内存重启
            //查看任务当前路径，是否需要重新更新内存
            rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]的锁格内存不存在!",vehicleTask.getTaskId());
            return flag;
        }
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderNode> nodes = orderNodes.stream().filter(orderNode->orderNode.isReleased() && orderNode.getNodePosition().getLocationId() != null && orderNode.getNodePosition().getLocationId().equals(vehicleInfo.getCurrentLocationId())).collect(Collectors.toList());
        boolean unlockCell = false;
        if(CollectionUtils.isEmpty(nodes)){
            unlockCell = true;
        }else{
            OrderNode node = nodes.get(nodes.size()-1);
            if(ActionState.FINISHED.equals(node.getActionState()) && node.getSequenceId() < orderNodes.size()-1){
                OrderNode nextNode = orderNodes.get(node.getSequenceId()+1);
                if(ActionState.FINISHED.equals(nextNode.getActionState())){
                    unlockCell = true;
                }
            }
        }
        if(unlockCell){
            rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]的使用的小车[{}]点位[{}]不在锁格范围内!当前任务路径[{}]",vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleInfo.getCurrentLocationId(), Util.GSON.toJson(pathActionTask));
            return flag;
        }
        if(!TaskStatus.New.equals(vehicleTask.getTaskStatus()) && !TaskStatus.Executing.equals(vehicleTask.getTaskStatus())){
            rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]状态[{}]无需判断!",vehicleTask.getTaskId(),vehicleTask.getTaskStatus());
            flag = false;
            return flag;
        }

        if(vehicleTask.getCurrentStepId() != null && vehicleTask.getCurrentActionCode() != null && vehicleTask.getVehicleStepTasks() != null){
            TaskHandlerBase taskHandlerBase = findByTaskType(vehicleTask);
            CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
            if(customTask != null){
                String actionCode = vehicleTask.getCurrentActionCode();
                CustomAction customAction = customTask.getCustomActions().get(actionCode);
                CustomWaitAction customWaitAction = null;
                if(customTask.getCustomWaits() != null){
                    customWaitAction = customTask.getCustomWaits().get(actionCode);
                }
                Map<String,Object> replaceParams = null;
                List<CustomCheckParam> preActions = null;
                if(customAction != null){
                    replaceParams = customAction.getReplaceParams();
                    preActions = customAction.getCheckParams();
                }else if(customWaitAction != null){
                    replaceParams = customWaitAction.getReplaceParams();
                    preActions = customWaitAction.getCheckParams();
                }
                if(preActions != null){
                    Map<String,Object> appointTarget = vehicleTask.getActualTarget();
                    if(appointTarget == null){
                        appointTarget = new NullSafeConcurrentMap<>();
                    }
                    List<CustomLoadParam> vehicleContainers = new ArrayList<>();

                    for(Container container : vehicleInfo.getContainers()){
                        CustomLoadParam customLoadParam = new CustomLoadParam();
                        customLoadParam.setStorageId(String.valueOf(container.getIndex()));
                        if(container.getLoadUniqueId() != null){
                            Load load = commonSiteMemory.getLoadById(container.getLoadUniqueId());
                            if(load == null){
                                continue;
                            }
                            customLoadParam.setLoadId(load.getId());
                            customLoadParam.setLoadCode(load.getLoadCode());
                            customLoadParam.setAngle(load.getAngle());
                        }
                        vehicleContainers.add(customLoadParam);
                    }
                    if(!CollectionUtils.isEmpty(vehicleContainers)){
                        String clone = Util.GSON.toJson(vehicleContainers);
                        Type type = new TypeToken<List<CustomLoadParam>>() {
                        }.getType();
                        appointTarget.put(Constant.vehicleContainers,Util.GSON.fromJson(clone,type));
                    }
                    for(CustomCheckParam customCheckParam : preActions){
                        boolean needRunPreAction = taskHandlerBase.needRunPreAction(customCheckParam,replaceParams,vehicleTask.getRequestParams(), appointTarget);
                        if(!needRunPreAction){
                            flag = false;
                            break;
                        }
                    }
                }
            }
        }
        return flag;
    }
}
