package com.dao.traffic;

import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.lock.TFCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.traffic.dto.TrafficLockParam;

import java.util.List;
import java.util.Map;

public interface TrafficLockStrategy {

    /**
     * 锁格池子
     * @param siteId
     * @param pathActionTaskMap
     */
    void doTrafficManagement(Integer siteId, Map<String, PathActionTask> pathActionTaskMap);

    /**
     * 小车登录
     * @param vehicleInfo
     * @param vehicleModel
     * @return
     */
    Boolean vehicleLogin(VehicleInfo vehicleInfo, VehicleModel vehicleModel);

    /**
     * 删除小车锁格
     * @param vehicleInfo
     * @return
     */
    Boolean removeVehicle(VehicleInfo vehicleInfo);

    /**
     * 恢复暂停任务锁格
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     * @return
     */
    boolean resumeTask(Integer siteId, String vehicleUniqueId, String taskId);

    /**
     * 取消任务
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     * @param isForce
     * @return
     */
    boolean cancelTask(Integer siteId, String vehicleUniqueId, String taskId, boolean isForce);

    /**
     * 删除任务
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     * @return
     */
    boolean deleteTask(Integer siteId, String vehicleUniqueId, String taskId);

    /**
     * 小车登录重算
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     * @return
     */
    boolean reExecuteTaskForLogin(Integer siteId, String vehicleUniqueId, String taskId);

    /**
     * 任务锁格取消后
     * @param siteId
     * @param vehicleUniqueId
     * @return
     */
    boolean goIntoIdleAfterCancel(Integer siteId, String vehicleUniqueId);

    /**
     * 任务锁格
     * @param pathActionTask
     * @param vehicleInfo
     * @param pathActionTaskMap
     * @param commonSiteMemory
     * @return
     */
    boolean lockNodes(PathActionTask pathActionTask, VehicleInfo vehicleInfo,int orderNodesSize, TrafficLockParam trafficLockParam,
                      Map<String, PathActionTask> pathActionTaskMap, CommonSiteMemory commonSiteMemory);

    /**
     * 任务解锁
     * @param pathActionTask
     * @param commonSiteMemory
     */
    void unlockNode(PathActionTask pathActionTask,int orderNodesSize, TrafficLockParam trafficLockParam, CommonSiteMemory commonSiteMemory);

    /**
     * 是否可以切换任务
     * @param siteId
     * @param vehicleUniqueId
     * @param taskId
     * @return
     */
    boolean checkCanChangeTask(Integer siteId, String vehicleUniqueId, String taskId);

    /**
     * 创建任务锁格
     * @param orderNode
     * @param vehicleAction
     */
    void buildTaskLockCell(CommonSiteMemory commonSiteMemory,OrderNode orderNode, VehicleAction vehicleAction, Map<String,Object> params);

    /**
     * 创建任务锁格
     * @param orderNode
     * @param lastOrderNode
     */
    void buildTaskOrderLockCell(CommonSiteMemory commonSiteMemory,OrderNode lastOrderNode,OrderNode orderNode,VehicleModel vehicleModel, VehicleInfo vehicleInfo, Map<String,Object> params);

    /**
     * 获取锁格
     * @param siteId
     * @param trafficLockDTO
     * @return
     */
    List<TFCell> getLockCellsByUniqueIds(Integer siteId, TrafficLockDTO trafficLockDTO);
}
