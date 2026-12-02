package com.dao.traffic;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.lock.TFCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.service.FormTemplateService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;


/**
 * 路径锁格服务
 *
 * @author：AlexTian
 * @date: 2020/3/29
 */
@Slf4j
@Service
public class TrafficLockService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TrafficLockHandler trafficLockHandler;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private TrafficStrategyService trafficStrategyService;

    /**
     * 锁格策略
     * @param commonSiteMemory
     * @return
     */
    public TrafficLockStrategy trafficLockStrategy(CommonSiteMemory commonSiteMemory){
        String item = null;
        if(commonSiteMemory != null){
            TrafficStrategy trafficStrategy = commonSiteMemory.getCurrentTrafficStrategy();
            if(trafficStrategy != null){
                item = trafficStrategy.getTrafficStrategyType();
            }
        }
        TrafficLockStrategy trafficLockStrategy = SpringUtil.getBeanByName(Constant.VEHICLE_LOCK_POOL+item, TrafficLockStrategy.class);
        if(trafficLockStrategy == null){
            trafficLockStrategy = trafficLockHandler;
        }
        return trafficLockStrategy;
    }



    /**
     * 小车登录锁格
     *
     * @param vehicleInfo
     * @return
     */
    public Boolean vehicleLogin(VehicleInfo vehicleInfo, VehicleModel vehicleModel) {
        if(vehicleInfo == null){
            return false;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
        return trafficLockStrategy(commonSiteMemory).vehicleLogin(vehicleInfo,vehicleModel);
    }

    /**
     * 删除小车锁格
     *
     * @param vehicleInfo
     * @return
     */
    public Boolean removeVehicle(VehicleInfo vehicleInfo) {
        if (null != vehicleInfo) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
            return trafficLockStrategy(commonSiteMemory).removeVehicle(vehicleInfo);
        }
        return true;
    }

    /**
     * 小车已取消任务
     * adapter->lock
     *
     * @param vehicleUniqueId
     */
    public void adapterTaskCanceled(String vehicleUniqueId, String taskStepId, Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleUniqueId);
        if (vehicle == null || vehicle.getSiteId() == null || vehicle.getVehicleType() == null || !vehicle.getRegister()) {
            return;
        }
        try {
            Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
            PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
            if (pathActionTask != null && pathActionTask.getTaskStepId().equals(taskStepId)) {
                rmsLogService.debug(vehicle.getSiteId(), "收到adapter取消小车[{}]任务[{}]成功,任务是否强制取消[{}]!", vehicleUniqueId, taskStepId, pathActionTask.isForce());
                pathActionTask.setTaskStatus(TaskStatus.Cancelled);
//                if (!pathActionTask.isForce()) {
//                    rmsLogService.debug(vehicle.getSiteId(), "通知执行队列[{}]任务取消完成!", taskStepId);
//                    trafficTaskService.taskCancel(pathActionTask);
//                }
            }
        } catch (Exception e) {
            rmsLogService.error(vehicle.getSiteId(), "收到adapter取消小车[{}]任务[{}]出现异常:{}", vehicleUniqueId, taskStepId, Util.getExceptionInfo(e));
        }

    }

    /**
     * 恢复小车正在暂停的任务
     * 中台->resume
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     */
    public boolean resumeTask(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return trafficLockStrategy(commonSiteMemory).resumeTask(siteId, vehicleUniqueId, taskId);
    }

    /**
     * 取消小车正在执行的任务
     * 中台->lock
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     */
    public boolean cancelTask(Integer siteId, String vehicleUniqueId, String taskId, boolean isForce) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return trafficLockStrategy(commonSiteMemory).cancelTask(siteId, vehicleUniqueId, taskId, isForce);
    }

    /**
     * 删除小车已经完成的任务
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     */
    public boolean deleteTask(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return trafficLockStrategy(commonSiteMemory).deleteTask(siteId, vehicleUniqueId, taskId);
    }

    /**
     * 小车拍急停重新登录后，重新规划路径。
     * <p>
     * 中台->lock
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     */
    public boolean reExecuteTaskForLogin(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return trafficLockStrategy(commonSiteMemory).reExecuteTaskForLogin(siteId, vehicleUniqueId, taskId);
    }



    /**
     * 适配器要求改变小车状态
     *
     * @param siteId
     * @param vehicleUniqueId
     */
    public boolean goIntoIdleAfterCancel(Integer siteId, String vehicleUniqueId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return trafficLockStrategy(commonSiteMemory).goIntoIdleAfterCancel(siteId, vehicleUniqueId);
    }


    /**
     * 交通管控，路径锁格和下发
     *
     * @param siteId
     * @param pathActionTaskMap
     */
    public void doTrafficManagement(Integer siteId, Map<String, PathActionTask> pathActionTaskMap) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        trafficLockStrategy(commonSiteMemory).doTrafficManagement(siteId, pathActionTaskMap);
    }

    /**
     * 系统动作，设备动作下发
     *
     * @param siteId
     * @param pathActionTaskMap
     */
    public void sendActions(Integer siteId, Map<String, PathActionTask> pathActionTaskMap) throws Exception {
        if (null != pathActionTaskMap && !pathActionTaskMap.isEmpty()) {

            long start = System.currentTimeMillis();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Iterator<Map.Entry<String, PathActionTask>> taskIterator = pathActionTaskMap.entrySet().iterator();
            while (taskIterator.hasNext()) {
                try {
                    Map.Entry<String, PathActionTask> taskEntry = taskIterator.next();
                    if (null != taskEntry) {
                        PathActionTask pathActionTask = taskEntry.getValue();
                        if (null == pathActionTask) {
                            rmsLogService.error(siteId, "任务为Null不能执行锁格");
                            continue;
                        }
                        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                        if (CollectionUtils.isEmpty(orderNodes)) {
                            rmsLogService.error(siteId, "小车[{}]执行任务ID:[{}]的路径协议为空,任务不能执行", pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                            continue;
                        }

                    }
                } catch (Exception e) {
                    rmsLogService.error(siteId, e, "任务[{}]抢锁出现异常[{}]!", Util.getExceptionInfo(e));
                }
            }
        }
    }



    /**
     * 申请下一个确认任务的点位
     *
     * @param siteId
     * @param vehicleUniqueId
     * @return
     */
    public boolean applyConfirmLocation(Integer siteId, String vehicleUniqueId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
        PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(pathActionTask.getVehicleCode(), pathActionTask.getVehicleModel());
        if (null == vehicleWorkStatusDTO || null == pathActionTask) {
            return false;
        }
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        if (CollectionUtils.isNotEmpty(orderNodes)) {
            int lockedIndex = null != pathActionTask.getEndIndex() ? pathActionTask.getEndIndex() : 0;
            if (lockedIndex < orderNodes.size() - 2) {
                pathActionTask.setTaskStatus(TaskStatus.Cancel);
                pathActionTask.setForce(true);
                rmsLogService.debug(siteId, "小车[{}]执行任务ID[{}]: 取消任务,任务状态先变为Cancel.",
                        pathActionTask.getVehicleCode(), pathActionTask.getTaskId());
                pathActionTask.setArriveCurrentCellTime(System.currentTimeMillis());
                return true;
            }
        } else {
            return false;
        }

        return true;
    }

    /**
     * 切换小车回休息区任务
     * 中台->lock
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     */
    public boolean changeRestTask(Integer siteId, String vehicleUniqueId, String taskId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return trafficLockStrategy(commonSiteMemory).checkCanChangeTask(siteId, vehicleUniqueId, taskId);
    }




    /**
     * 适配器获取任务
     *
     * @param siteId
     * @param vehicleUniqueId
     * @return
     */
    public boolean getTaskForAdapter(Integer siteId, String vehicleUniqueId) {
        if (null != vehicleUniqueId && null != siteId) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if (null != commonSiteMemory) {
                Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
                if (null != pathActionTaskMap && pathActionTaskMap.containsKey(vehicleUniqueId)) {
                    PathActionTask pathActionTask = pathActionTaskMap.get(vehicleUniqueId);
                    pathActionTask.setSendForLogin(true);
                }
            }
        }
        return true;
    }

    /**
     * build任务锁格
     * @param siteId
     * @param orderNode
     * @param vehicleAction
     */
    public void buildTaskLockCell(Integer siteId, OrderNode orderNode, VehicleAction vehicleAction, Map<String,Object> params){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        trafficLockStrategy(commonSiteMemory).buildTaskLockCell(commonSiteMemory,orderNode, vehicleAction, params);
    }

    /**
     * build任务锁格
     * @param siteId
     * @param orderNode
     * @param lastNode
     */
    public void buildTaskOrderLockCell(Integer siteId, OrderNode lastNode, OrderNode orderNode,VehicleModel vehicleModel,VehicleInfo vehicleInfo, Map<String,Object> params){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        trafficLockStrategy(commonSiteMemory).buildTaskOrderLockCell(commonSiteMemory, lastNode, orderNode, vehicleModel, vehicleInfo, params);
    }

    /**
     * 获取锁格
     * @param siteId
     * @param trafficLockDTO
     */
    public List<TFCell> getLockCellsByUniqueIds(Integer siteId,TrafficLockDTO trafficLockDTO){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return trafficLockStrategy(commonSiteMemory).getLockCellsByUniqueIds(siteId, trafficLockDTO);
    }
}
