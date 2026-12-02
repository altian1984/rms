package com.dao.vehicle.adapter;

import com.dao.dto.adapter.vehicle.AdapterResponseDTO;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.dto.task.vda5050.VehicleOrder;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.memory.CommonSiteMemory;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.entity.VehicleTask;
import com.dao.traffic.PathActionTask;

import java.util.List;
import java.util.Map;

public interface AdapterTaskBuildInter {

    /**
     * 点位动作build
     *
     * @param pathActionTask
     * @param orderNode
     * @param vehicleModel
     * @param vehicleAction
     * @param params
     * @param commonSiteMemory
     * @return
     */
    List<VehicleAction> buildOrderNode(PathActionTask pathActionTask,OrderNode lastOrderNode, OrderNode orderNode, VehicleModel vehicleModel,
                                       VehicleAction vehicleAction, Map<String, Object> params,
                                       CommonSiteMemory commonSiteMemory);

    /**
     * 路线动作build
     *
     * @param pathActionTask
     * @param orderNode
     * @param orderEdge
     * @param vehicleModel
     * @param vehicleAction
     * @param nodeCanUseAction
     * @param params
     * @param commonSiteMemory
     * @return
     */
    VehicleAction buildOrderEdge(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderEdge lastOrderEdge, OrderNode orderNode, OrderEdge orderEdge,
                                 VehicleModel vehicleModel, VehicleAction vehicleAction,
                                 List<VehicleAction> nodeCanUseAction, Map<String, Object> params, CommonSiteMemory commonSiteMemory);

    /**
     * 默认行驶和转弯build
     *
     * @param pathActionTask
     * @param lastOrderNode 上一个点
     * @param lastOrderEdge 上一条线
     * @param orderNode 当前点
     * @param orderEdge 当前线
     * @param vehicleModel
     * @param vehicleUniqueId
     * @param commonSiteMemory
     */
    void buildPathAction(PathActionTask pathActionTask, OrderNode lastOrderNode, OrderEdge lastOrderEdge, OrderNode orderNode, OrderEdge orderEdge,
                         VehicleModel vehicleModel, String vehicleUniqueId, CommonSiteMemory commonSiteMemory);

    /**
     * 点位动作排序
     *
     * @param orderNode
     * @param siteId
     */
    void orderNodeActionSort(OrderNode orderNode,Integer siteId);

    /**
     * 路径拼接
     *
     * @param firstTask
     * @param nextTask
     * @return
     */
    PathActionTask buildPathJoint(PathActionTask firstTask, PathActionTask nextTask);

    /**
     * 取消任务
     *
     * @param siteId
     * @param vehicleModelCode
     * @param serialNumber
     * @param orderId
     */
    void cancelVehicleTask(Integer siteId, String vehicleModelCode, String serialNumber, String orderId);

    /**
     * 强制取消任务
     *
     * @param siteId
     * @param serialNumber
     * @param orderId
     */
    void forceCancelVehicleTask(Integer siteId, String serialNumber, String orderId);

    /**
     * 动作是否是取放载具
     *
     * @param vehicleActions
     * @return
     */
    List<CustomLoadParam> checkUpAndDownSort(List<VehicleAction> vehicleActions);

    /**
     * 点位锁格build
     *
     * @param orderNode
     * @param lastOrderNode
     * @param commonSiteMemory
     * @param vehicleModel
     * @param vehicleInfo
     * @return
     */
    OrderNode buildOrderNodeLock(OrderNode orderNode, OrderNode lastOrderNode, CommonSiteMemory commonSiteMemory,
                                 VehicleModel vehicleModel, VehicleInfo vehicleInfo, Map<String,Object> params);

    /**
     * 判断小车能不能用
     *
     * @param vehicleInfo
     * @param vehicleTask
     * @return
     */
    boolean checkCanUseVehicle(VehicleInfo vehicleInfo, VehicleTask vehicleTask, CustomTask customTask);

    /**
     * 下发车辆任务
     *
     * @param siteId
     * @param vehicleModelCode
     * @param vehicleCode
     * @param vehicleOrder     车辆任务
     */
    AdapterResponseDTO handleVehicleTask(Integer siteId, String vehicleModelCode, String vehicleCode, VehicleOrder vehicleOrder);

    /**
     * 获取小车到目标点停止后的方向
     *
     * @param locationId
     * @param matrixMap
     * @param commonSiteMemory
     * @return
     */
    Integer getTargetLocationVehicleAngle(String locationId, MatrixMap matrixMap, CommonSiteMemory commonSiteMemory);
}
