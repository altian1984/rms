package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.PathActionTask;
import com.dao.util.SpringUtil;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.stream.Collectors;

/**
 *
 * 对任务路径时间时间预估
 * @author Jie.Tan
 * @date 2025/4/18 15:54
 */
@Slf4j
public class TimeEstimateVerticle extends AbstractVerticle {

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

    private long lastUpdatePathTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(1000, id -> {
            if (System.currentTimeMillis() - this.lastUpdatePathTime > 100) {
                updatePathTime();
                this.lastUpdatePathTime = System.currentTimeMillis();
            }
        });
    }

    private void updatePathTime() {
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
                // 判断这个siteId是否需要用到CBS
                if (!CBSData.cbsFlagMap.getOrDefault(siteId, false)) {
                    continue;
                }

                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

                Collection<PathActionTask> pathActionTasks = pathActionTaskMap.values();

                // 任务的顺序要和锁格的顺序一致
                List<PathActionTask> pathActionTaskList = sortVehicleTask(pathActionTasks);

                // 遍历pathActionTaskList，计算每个任务的路径时间
                for (PathActionTask pathActionTask : pathActionTaskList) {
                    checkPathTime(pathActionTask);
                }
            }
        }
    }

    // TODO: 检查排序的正确性
    private List<PathActionTask> sortVehicleTask(Collection<PathActionTask> pathActionTaskList) {
        // 给pathActionTaskList排序
        return pathActionTaskList.stream()
                .sorted(Comparator.comparingLong(PathActionTask::getStartTime))
                .collect(Collectors.toList());
    }

    private void checkPathTime(PathActionTask pathActionTask) {
        // 计算路径时间
        // 1. 计算每个任务的路径时间
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();

        Integer currentSequenceId= null;
        for (int i = 0; i < orderNodes.size() - 1; i++) {
            OrderNode orderNode = orderNodes.get(i);
            if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                continue;
            }
            if (currentSequenceId == null) {
                currentSequenceId = orderNode.getSequenceId();
            }

            long nodeEstimatedEndTime = orderNode.getEstimatedEndTime();
            OrderEdge orderEdge = getOrderEdgeBySequenceId(orderEdges, currentSequenceId);
            if (orderEdge == null) {
                continue;
            }

            boolean isNeedRecalculate = false;
            if (System.currentTimeMillis() - nodeEstimatedEndTime > 5_000) {
                // 节点已经超时，需要重新计算时间
                isNeedRecalculate = true;
                // 日志
                this.rmsLogService.trace(pathActionTask.getSiteId(), "小车[{}]节点[{}]估算超时，需要重新计算时间", orderNode.getVehicleUniqueId(), orderNode.getNodeId());
            }
            if (isNeedRecalculate) {
                // 重新计算时间
                calculatePathTime(pathActionTask);
            }
        }
    }

    private void calculatePathTime(PathActionTask pathActionTask) {
        // 计算路径时间
        // 1. 计算每个任务的路径时间
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();

        Integer currentSequenceId = null;
        for (int i = 0; i < orderNodes.size() - 1; i++) {
            OrderNode orderNode = orderNodes.get(i);
            if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                continue;
            }

            long startTime = System.currentTimeMillis();
            if (currentSequenceId == null) {
                currentSequenceId = orderNode.getSequenceId();
            } else {
                OrderEdge orderEdge = getOrderEdgeBySequenceId(orderEdges, currentSequenceId);
                if (orderEdge != null) {
                    startTime = orderEdge.getEstimatedEndTime();
                }
            }

            double estimatedCost = orderNode.getEstimatedCost(); // 预估的耗时
            long estimatedCostTime = (long) (estimatedCost * 1000);
            // orderNode更新预估开始时间为当前时间
            orderNode.setEstimatedStartTime(startTime);
            // orderNode更新预估结束时间为当前时间+预估耗时
            orderNode.setEstimatedEndTime(startTime + estimatedCostTime);

            OrderEdge nextOrderEdge = getOrderEdgeBySequenceId(orderEdges, currentSequenceId + 1);
            if (nextOrderEdge != null) {
                nextOrderEdge.setEstimatedStartTime(orderNode.getEstimatedEndTime());
                nextOrderEdge.setEstimatedEndTime((long) (orderNode.getEstimatedEndTime() + nextOrderEdge.getEstimatedCost() * 1000));
            }
        }
    }

    private OrderEdge getOrderEdgeBySequenceId(List<OrderEdge> orderEdges, Integer sequenceId) {
        for (OrderEdge orderEdge : orderEdges) {
            if (orderEdge.getSequenceId().equals(sequenceId)) {
                return orderEdge;
            }
        }
        return null;
    }

}
