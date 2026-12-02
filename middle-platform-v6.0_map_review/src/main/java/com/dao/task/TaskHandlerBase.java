package com.dao.task;



import com.dao.dto.base.ResultDTO;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.memory.CommonSiteMemory;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.CustomCheckParam;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.CustomWaitAction;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.VehicleScore;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.TaskLimiter;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.traffic.PathActionTask;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;

import java.util.List;
import java.util.Map;

public interface TaskHandlerBase {

    /**
     * 初始状态   执行中  暂停  取消 完成 失败
     */

    /**
     * 提交任务到 排程池
     * @param vehicleTask
     * @param commonSiteMemory
     * @return
     */
    VehicleTask submit(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory);

    /**
     *  打分 资源分配  任务转移到 执行池 init 任务
     * @param vehicleTask
     * @param commonSiteMemory
     * @param memoryNeedLockDTO
     * @return
     */
    ResultDTO<VehicleTaskPrepare> prepare(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, MemoryNeedLockDTO memoryNeedLockDTO);

    /**
     * 准备阶段限流
     * @param vehicleTask
     * @return
     */
    TaskLimiter taskPrepareLimit(VehicleTask vehicleTask,String code,String type,List<TaskLimiter> taskLimits, CommonSiteMemory commonSiteMemory);

    /**
     * 任务 运行状态  计算路径 锁格  发送路径
     * @param vehicleTask
     * @param commonSiteMemory
     */
    PathActionTask execute(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory);

    /**
     * 获取子任务目标
     * @param vehicleId
     * @param commonSiteMemory
     * @return
     */
    PathActionTask getStepTaskTargetLocation(String vehicleId,String currentLocationId,Integer currentAngle,CommonSiteMemory commonSiteMemory);

    /**
     * 动态子任务路径计算build
     * @param vehicleId
     * @param aStarPathDTO
     * @param commonSiteMemory
     */
    void buildStepTaskPath(PathActionTask pathActionTask, AStarPathDTO aStarPathDTO, String vehicleId, CommonSiteMemory commonSiteMemory);

    /**
     *  任务不应该有这个
     * @param vehicleTask
     * @param commonSiteMemory
     */
    void release(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory);

    /**
     * 任务结束
     * @param vehicleTask
     * @param currentStepId
     * @param commonSiteMemory
     */
    void end(VehicleTask vehicleTask, Integer currentStepId, CommonSiteMemory commonSiteMemory);

    /**
     * 取消任务
     * @param vehicleTask
     * @param commonSiteMemory
     * @param isForce
     */
    void cancel(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory,boolean isForce);//需要考虑异步返回结果， 先看排程池，再看运行池，要有flag判断保证顺序看，用同一个内存对象

    /**
     * 任务成功取消
     * @param vehicleTask
     * @param commonSiteMemory
     */
    void taskCanceled(VehicleTask vehicleTask, PathActionTask pathActionTask,CommonSiteMemory commonSiteMemory);
    /**
     * 重试 下发路径   暂时不要
     * @param vehicleTask
     * @param commonSiteMemory
     */
    @TaskSync
    void reTry(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory);

    /**
     * 重新规划路径 下发
     * @param vehicleTask
     * @param vehicleNoChangeDTO
     * @param commonSiteMemory
     */
    void reExecute(VehicleTask vehicleTask, VehicleNoChangeDTO vehicleNoChangeDTO, CommonSiteMemory commonSiteMemory);


    /**
     * 处理任务错误信息 进入错误状态
     * @param vehicleTask
     * @param commonSiteMemory
     */
    void error(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory);


    /**
     *  暂停 非错误 和非结束状态热任务
     * @param vehicleTask

     */
    @TaskSync
    void pause(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory);

    //保存记录
    void saveTaskPathHistory(PathActionTask pathActionTask,String actionCode ,String actionName, String taskId, Integer siteId, Integer step, boolean isForce);

    //判断小车状态
    boolean needRunPreAction(CustomCheckParam customCheckParam, Map<String,Object> replaceParams, Map<String,Object> requestParams, Map<String,Object> actualTarget);

    Map<String, VehicleScore> findCustomTaskCanUseVehicle(VehicleTask vehicleTask,CustomTask customTask, CommonSiteMemory commonSiteMemory);

    List<String> sortFindResource(Map<String, AppointResource> appointResourceMap, VehicleTask vehicleTask, String actionName, String actionCode, Map<String,Object> replaceParam, Map<String,Object> appointTargetMap, VehicleTaskPrepare vehicleTaskPrepare);

    ResultDTO<VehicleTaskPrepare> checkCanUseVehicle(Integer siteId, VehicleTask vehicleTask, String canUseVehicle, String appointVehicle, CommonSiteMemory commonSiteMemory, boolean useWorkVehicle, boolean useRestVehicle, Long waitVehicleOutTime, boolean workingVehicle, VehicleWorkStatusDTO vehicleWorkStatusDTO);

    /**
     * 是否跳过任务
     * @param currentTaskId
     * @param commonSiteMemory
     * @return
     */
    boolean skipTask(String currentTaskId, CommonSiteMemory commonSiteMemory);

    /**
     * 任务结束
     * @param vehicleTask
     * @param commonSiteMemory
     * @param customTask
     */
    void finishTask(VehicleTask vehicleTask,CommonSiteMemory commonSiteMemory,CustomTask customTask);

    /**
     * 获取回去的区域
     * @param backZone
     * @param vehicleTask
     * @param commonSiteMemory
     * @return
     */
    List<String> getBackCells(List<AppointResource> backZone,VehicleTask vehicleTask,CommonSiteMemory commonSiteMemory);

    /**
     * 任务变成wait状态
     * @param vehicleTask
     * @param currentStepId
     * @param customWaitAction
     * @param commonSiteMemory
     */
    void taskChangeWait(VehicleTask vehicleTask, Integer currentStepId, CustomWaitAction customWaitAction, CommonSiteMemory commonSiteMemory);
}