package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.TrafficTaskService;
import com.dao.traffic.cbs.model.PointHeat;
import com.dao.util.SpringUtil;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import com.dao.util.NullSafeConcurrentMap;

/**
 * @author Jie.Tan
 * @date 2025/4/18 15:14
 */
@Slf4j
public class SortRecalculatePathVerticle extends AbstractVerticle {

    RMSLogService rmsLogService;

    public void start() throws Exception {
        super.start();
        this.rmsLogService = new RMSLogService();
        this.rmsLogService.setLog(log);
        this.initPeriod();
    }

    public void stop() throws Exception {
        super.stop();
    }

    private long lastCalcTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(1000, id -> {
            if (System.currentTimeMillis() - this.lastCalcTime > 100) {
                checkTask();
                this.lastCalcTime = System.currentTimeMillis();
            }
        });
    }

    // 检查任务，看看是否有需要重新计算路径的任务
    private void checkTask() {
        CommonSiteMemoryManager commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        if (commonSiteMemoryManager == null) {
            return;
        }
        MatrixMapService mapService = SpringUtil.getBean(MatrixMapService.class);
        if (mapService == null) {
            return;
        }

        boolean isSiteLock = commonSiteMemoryManager.isSystemLock();
        if (isSiteLock) {
            Set<Integer> siteIds = commonSiteMemoryManager.getSiteIds();
            for (Integer siteId : siteIds) {

                boolean sortRecalculateFlagMapOrDefault = CBSData.sortRecalculateFlagMap.getOrDefault(siteId, false);
                if (!sortRecalculateFlagMapOrDefault) {
                    continue;
                }

                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
                List<PathActionTask> pathActionTaskList = new ArrayList<>(pathActionTaskMap.values());

                // 按创建的时间排序
                sortVehicleTask(pathActionTaskList);

                // 遍历任务列表，计算时间, 看时间是否超时
                for (PathActionTask pathActionTask : pathActionTaskList) {
                    boolean overTimeAtNode = isOverTimeAtNode(pathActionTask);
                    if (overTimeAtNode) {
                        // 日志
                        this.rmsLogService.trace(pathActionTask.getSiteId(), "分拣场景，小车[{}]任务[{}]超时，需要重新计算路径", pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId());
                        // 重新计算路径
                        calculatePath(pathActionTask, commonSiteMemory);
                        continue;
                    }

                    boolean futureNodeCongestion = isFutureNodeCongestion(pathActionTask, commonSiteMemory);
                    if (futureNodeCongestion) {
                        // 重新计算路径
                        calculatePath(pathActionTask, commonSiteMemory);
                    }
                }
            }
        }
    }

    private void sortVehicleTask(List<PathActionTask> pathActionTaskList) {
        // 根据时间进行升序排序
        pathActionTaskList.sort(Comparator.comparingLong(PathActionTask::getStartTime));
    }

    // 判断pathActionTask在点位上是否超时
    private boolean isOverTimeAtNode(PathActionTask pathActionTask) {
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        // 遍历orderNodes，判断每个节点的时间是否超时
        for (OrderNode orderNode : orderNodes) {
            double estimatedCost = orderNode.getEstimatedCost() - 1000; // 预估耗时
            long atTime = orderNode.getAtTime(); // 回复时间
            long passTime = System.currentTimeMillis() - atTime; // 已经过的时间
            if (passTime - estimatedCost > getDeviationTimeBySiteId(pathActionTask.getSiteId())) {
                return true;
            }
        }
        return false;
    }

    // 判断将来的小车是否会拥堵
    private boolean isFutureNodeCongestion(PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory) {

        for (int i = 0; i < pathActionTask.getOrderNodes().size(); i++) {
            OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
            if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                continue;
            }
            if (orderNode.isReleased()) {
                continue;
            }
            String nodeId = orderNode.getNodeId();
            String key = pathActionTask.getSiteId() + "_" + orderNode.getAreaCode();

            PointHeat pointHeat = CBSData.pointHeatMap.get(key);

            if (pointHeat.getHeatMap().containsKey(nodeId)) {
                int heatValue = pointHeat.getHeatMap().get(nodeId).getHeat();
                if (heatValue > 100_0000) {
                    // 重新计算路径
                    this.rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]未来点位[{}]拥堵，需要重新计算路径", pathActionTask.getVehicleUniqueId(), pathActionTask.getTaskId(), nodeId);
                    return true;
                }
            }
        }
        return false;
    }

    private final Map<String, Long> vehicleSortReSearchPathTimeMap = new NullSafeConcurrentMap<>();

    private void calculatePath(PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory) {
        String vehicleUniqueId = pathActionTask.getVehicleUniqueId();

        OrderNode currentNode = null, nextNode = null;
        // 遍历pathActionTask.getOrderNodes()，找到释放的最后一个节点设置为currentNode，未释放的第一个节点设置为nextNode
        Integer firstUnReleasedSequenceId = null;
        for (int i = 0; i < pathActionTask.getOrderNodes().size(); i++) {
            OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
            if (orderNode.isReleased()) {
                continue;
            }
            firstUnReleasedSequenceId = orderNode.getSequenceId();
            break;
        }

        if (firstUnReleasedSequenceId != null) {
            for (int i = 0; i < pathActionTask.getOrderNodes().size(); i++) {
                OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
                if (orderNode.getSequenceId() == (firstUnReleasedSequenceId-1)) {
                    currentNode = orderNode;
                }
                if (orderNode.getSequenceId().equals(firstUnReleasedSequenceId)) {
                    nextNode = orderNode;
                    break;
                }
            }
        }

        if (currentNode != null && nextNode != null) {
            this.rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]超时，需要重新计算路径, currentNode[{}], nextNode[{}]", vehicleUniqueId, pathActionTask.getTaskId(), currentNode.getNodeId(), nextNode.getNodeId());
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(pathActionTask.getVehicleUniqueId());
            if (vehicleInfo != null) {
                long pathTimeMapOrDefault = vehicleSortReSearchPathTimeMap.getOrDefault(vehicleUniqueId, 0L);
                if (System.currentTimeMillis() - pathTimeMapOrDefault > 10_000) {
                    doReExecutePath(pathActionTask, commonSiteMemory, currentNode, nextNode, vehicleInfo);
                    vehicleSortReSearchPathTimeMap.put(pathActionTask.getVehicleUniqueId(), System.currentTimeMillis());
                }
                else {
                    this.rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]超时，需要重新计算路径，但是10秒内已经重新计算过路径，不再重新计算", vehicleUniqueId, pathActionTask.getTaskId());
                }
            }
        }
        else {
            this.rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]任务[{}]超时，需要重新计算路径, currentNode[{}], nextNode[{}]", vehicleUniqueId, pathActionTask.getTaskId(), currentNode, nextNode);
        }
    }

    private int getDeviationTimeBySiteId(Integer siteId) {

        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        if (formTemplateService == null) {
            return 10000;
        }
        return formTemplateService.getParamValue(siteId, "All", "pathDeviationTimeThreshold", 10000);
    }

    private void doReExecutePath(PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory, OrderNode currentNode, OrderNode nextNode, VehicleInfo vehicleInfo) {

        pathActionTask.setReExecuteTime(System.currentTimeMillis());
        pathActionTask.setTaskStatus(TaskStatus.ReExecuting);

        VehicleNoChangeDTO vehicleNoChangeDTO = new VehicleNoChangeDTO();
        vehicleNoChangeDTO.setTaskId(pathActionTask.getTaskId());
        vehicleNoChangeDTO.setSiteId(pathActionTask.getSiteId());
        vehicleNoChangeDTO.setVehicleCode(pathActionTask.getVehicleCode());
        vehicleNoChangeDTO.setAvoidLocationId(null); // 计算路径时必经点位
        if (currentNode != null) {
            vehicleNoChangeDTO.setCurrentLocationId(currentNode.getNodePosition().getLocationId());
            vehicleNoChangeDTO.setNodeSequenceId(currentNode.getSequenceId());
            vehicleNoChangeDTO.setCurrentDirection(currentNode.getTargetAngle());
            vehicleNoChangeDTO.setCurrentNDirection(currentNode.getTargetNAngle());
            pathActionTask.setReExecuteSequence(currentNode.getSequenceId());
            // pathActionTask.setReExecuteSequence(currentNode.getSequenceId() - 1);
        }
        if (nextNode != null) {
            vehicleNoChangeDTO.setNextLocationId(nextNode.getNodePosition().getLocationId());
        }

        vehicleNoChangeDTO.setVehicleModel(pathActionTask.getVehicleModel());
        vehicleNoChangeDTO.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
        vehicleNoChangeDTO.setIsBlockNextCell(false); // 下一个点位是否需要block
        vehicleNoChangeDTO.setOrderUpdateId(pathActionTask.getOrderUpdateId());
        if (null != vehicleInfo) {
            // 清除所有锁系，保持当前锁格，删除改任务
            this.rmsLogService.trace(pathActionTask.getSiteId(),"任务[{}]逻辑区[{}]小车[{}]当前位置[{}],任务状态lockFailedOrderNodeSequence 删除其他位置锁格removeAllExceptCurrent", pathActionTask.getTaskId(), vehicleInfo.getAreaCode(),
                    vehicleInfo.getVehicleCode(), vehicleInfo.getCurrentNaviId());

            TrafficGeometricService trafficGeometricService = SpringUtil.getBean(TrafficGeometricService.class);
            if (trafficGeometricService != null) {
                trafficGeometricService.removeAllExceptCurrent(pathActionTask.getSiteId(), vehicleInfo, pathActionTask.getVehicleUniqueId(), vehicleInfo.getCurrentNaviId(), false, commonSiteMemory);
                trafficGeometricService.removeOtherLogic(pathActionTask.getSiteId(), vehicleInfo.getAreaCode(), pathActionTask.getVehicleUniqueId());
            }
        }

        TrafficTaskService trafficTaskService = SpringUtil.getBean(TrafficTaskService.class);
        if (trafficTaskService != null) {
            trafficTaskService.reExecuting(vehicleNoChangeDTO);
        }
    }


}
