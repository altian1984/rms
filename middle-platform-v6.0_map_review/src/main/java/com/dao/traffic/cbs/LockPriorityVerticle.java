package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Relation;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.model.path.JamModel;
import com.dao.model.path.LockPriority;
import com.dao.model.path.TrafficJamRelation;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.cbs.model.BlockRelation;
import com.dao.traffic.cbs.util.BlockRelationAssociationFinder;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.json.JsonObject;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.util.StringUtils;

import java.util.*;

/**
 * 锁格优先级
 *
 * @author Jie.Tan
 * @date 2025/4/25 16:06
 */
@Slf4j
public class LockPriorityVerticle extends AbstractVerticle {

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
        CBSManager.getCBSVertx().setPeriodic(50, id -> {
            if (System.currentTimeMillis() - this.lastCalcTime > 60) {
                doTask();
                this.lastCalcTime = System.currentTimeMillis();
            }
        });
    }

    private void doTask() {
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
                boolean on = CBSData.lockPriorityFlagMap.getOrDefault(siteId, false);
                try {
                    doSectionCalc(siteId, on, commonSiteMemoryManager);
                } catch (Exception e) {
                    this.rmsLogService.error(siteId, "计算锁格优先级异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
                }
            }
        }
    }

    private void doSectionCalc(Integer siteId, boolean on, CommonSiteMemoryManager commonSiteMemoryManager) {
        if (on) {
            try {
                long startTime = System.currentTimeMillis();
                doCalcLockPriority(commonSiteMemoryManager, siteId);
                long endTime = System.currentTimeMillis();
                if (endTime - startTime > 100) {
                    this.rmsLogService.trace(siteId, "锁格优先级计算耗时[{}]", endTime - startTime);
                }
            }
            catch (Exception e) {
                this.rmsLogService.error(siteId, "计算锁格优先级异常[{}], 详情[{}]", e.getMessage(), Arrays.toString(e.getStackTrace()));
            }

        }
        else {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
            for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {
                entry.getValue().setLockPriority(0);
            }
            this.rmsLogService.trace(siteId, "锁格优先级设置[{}]", "未开启");
        }
    }

    private static final int TASK_PRIORITY_REMAINING_PERCENT = 50;
    private void doCalcLockPriority(CommonSiteMemoryManager commonSiteMemoryManager, Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();

        Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {
            String vehicleId = entry.getKey();
            VehicleInfo vehicleInfo = entry.getValue();

            int speed = vehicleInfo.getSpeed(); // 车速
            int loadCount = (int) vehicleInfo.getContainers().stream().filter(container -> !StringUtils.isEmpty(container.getLoadUniqueId())).count();
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
            int vehicleSpecifications = 0; // 车辆规格
            if (vehicleModel != null) {
                vehicleSpecifications = vehicleModel.getTrafficPriority();
            }

            int taskPriority = 0; // 任务优先级
            int mapPriority = 0; // 地图路线优先级
            int remainingTraversableGrids = 0; // 剩余点位数
            int jamCount = 0; // 交通 拥堵 优先级
            int blockedTime = 0; // 阻塞时间
            int taskRemainingTime = 0; // 任务剩余时间
            int subTaskPriority = 0; // 子任务优先级

            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
            if (vehicleTask!= null) {
                taskPriority = vehicleTask.getJobPriority(); // 任务优先级
                Long expiredTimestamp = vehicleTask.getExpiredTimestamp();
                if (expiredTimestamp != null) {
                    // 越接近过期时间，优先级越高
                    long now = System.currentTimeMillis();
                    long diff = expiredTimestamp - now;
                    if (diff > 0) {
                        int remainPercent = (int) (diff / (expiredTimestamp - vehicleTask.getStartTime()) * 100);
                        if (remainPercent < 40) { // 剩余时间小于50%，优先级参与计算
                            taskRemainingTime = TASK_PRIORITY_REMAINING_PERCENT - remainPercent;
                        }
                    }
                    else { // 过期时间小于当前时间，已经过期的，优先级最高
                        taskRemainingTime = TASK_PRIORITY_REMAINING_PERCENT;
                    }
                }
            }

            PathActionTask pathActionTask = pathActionTaskMap.get(vehicleId);
            if (pathActionTask != null) {

                mapPriority = getMapPriority(pathActionTask); // 地图路线优先级
                remainingTraversableGrids = getLeftCellCount(pathActionTask); // 剩余点位数
                jamCount = getTrafficPriority(CBSData.trafficJamRelationMap.get(siteId), vehicleId); // 交通 拥堵 优先级
                long bTime = getBlockTime(pathActionTask);
                if (bTime > 0) {
                    // 转化成10秒
                    blockedTime = (int) (bTime / 1000 / 10);
                }
                subTaskPriority = (int) pathActionTask.getTrafficPriority();

//                // 任务剩余时间
//                long taskRemainTime = vehicleInfo.getTaskRemainTime();
//                // 任务开始时间
//                long startTime = pathActionTask.getStartTime();
//                // 计算taskRemainTime占任务总时间的百分比
//                if (startTime > 0 && taskRemainTime > 0) {
//                    long totalTime = (System.currentTimeMillis() - startTime) + taskRemainTime;
//                    if (totalTime > 0) {
//                        int remainPercent = (int) (taskRemainTime / totalTime * 100);
//                        taskRemainingTime = 100 - remainPercent;
//                    }
//                }
            }

            // 锁格优先级得分
            int score = getPriorityScore(siteId, taskPriority, subTaskPriority, loadCount, mapPriority,
                    taskRemainingTime, speed, vehicleSpecifications,
                    jamCount, blockedTime, remainingTraversableGrids);

            // 更新分数
            LockPriority lockPriority = CBSData.lockPriorityMap.computeIfAbsent(siteId, k -> new LockPriority(siteId));
            lockPriority.getPriorityMap().put(vehicleId, score);
            vehicleInfo.setLockPriority(score);
        }
    }

    // 遍历Site的任务
    private int getMapPriority(PathActionTask pathActionTask) {
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
        int mapPriority = 0;
        // 找到orderNodes里面的第一个没有released的节点。
        for (OrderNode orderNode : orderNodes) {
            if (!orderNode.isReleased()) {
                // 再根据orderNode的sequenceId，找到对应的OrderEdge。
                for (OrderEdge orderEdge : orderEdges) {
                    int nodeSequenceId = orderNode.getSequenceId() - 1;
                    if (orderEdge.getSequenceId() == nodeSequenceId) {
                        Relation relation = orderEdge.getRelation();
                        Map<String, Object> additional = relation.getAdditional();
                        String gsonJson = Util.GSON.toJson(additional);

                        JsonObject jsonObject = new JsonObject(gsonJson);
                        if (jsonObject.containsKey("dao")) {
                            JsonObject daoJson = jsonObject.getJsonObject("dao");
                            if (daoJson.containsKey("lockPriority")) {
                                mapPriority = Integer.parseInt(daoJson.getString("lockPriority").trim());
                                return mapPriority;
                            }
                        }
                    }
                }
            }
        }
        return 0;
    }

    // 遍历Site的任务
    private long getBlockTime(PathActionTask pathActionTask) {
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        List<OrderEdge> orderEdges = pathActionTask.getOrderEdges();
        int mapPriority = 0;
        // 找到orderNodes里面的第一个没有released的节点。
        for (int i = 0; i < orderNodes.size(); i++) {
            OrderNode orderNode = orderNodes.get(i);
            if (!orderNode.isReleased()) {
                // 看上个点是不是完成状态
                if (i > 0) {
                    OrderNode preOrderNode = orderNodes.get(i - 1);
                    if (ActionState.FINISHED.equals(preOrderNode.getActionState())) {
                        return System.currentTimeMillis() - preOrderNode.getFinishTime();
                    }
                }
            }
        }
        return 0;
    }

    // 获取剩余的点位数，即没有released的OrderNode
    private int getLeftCellCount(PathActionTask pathActionTask) {
        int result = 0;
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        for (OrderNode orderNode : orderNodes) {
            if (!orderNode.isReleased()) {
                result++;
            }
        }
        return result;
    }

    private int getTrafficPriority(TrafficJamRelation trafficJamRelation, String vehicleId) {
        int result = 0;
        if (trafficJamRelation == null) {
            return result;
        }

        Map<String, List<JamModel>> pathJamMap = trafficJamRelation.getPathJamMap();
        if (pathJamMap == null || pathJamMap.isEmpty()) {
            return 0;
        }
        List<BlockRelation> blockRelationList = getBlockRelations(pathJamMap);
        Map<String, Integer> associationsCount = BlockRelationAssociationFinder.findAssociationsCount(blockRelationList);
        if (associationsCount.containsKey(vehicleId)) {
            return associationsCount.get(vehicleId);
        }
        return result;
    }

//    public static LockPriority checkPriority(TrafficJamRelation trafficJamRelation) {
//
//        if (trafficJamRelation.isSorted()) {
//            // 已经排序过了，直接返回。
//            return null;
//        }
//
//        Map<String, List<JamModel>> pathJamMap = trafficJamRelation.getPathJamMap();
//        if (pathJamMap == null || pathJamMap.isEmpty()) {
//            return null;
//        }
//
//        List<BlockRelation> blockRelationList = getBlockRelations(pathJamMap);
//        Map<String, Integer> result = BlockRelationAssociationFinder.findAssociationsCount(blockRelationList);
//        // 遍历result，将value设置为优先级。
//        for (Map.Entry<String, Integer> entry : result.entrySet()) {
//            String vehicleId = entry.getKey();
//            Integer JamCount = entry.getValue();
//            int score = getPriorityScore(trafficJamRelation.getSiteId(), 1, 1, 1, JamCount, 1);
//             result.put(vehicleId, score);
//        }
//
//        LockPriority lockPriority = new LockPriority();
//        lockPriority.setPriorityMap(result);
//        lockPriority.setSiteId(trafficJamRelation.getSiteId());
//        lockPriority.setAreaCode(trafficJamRelation.getAreaCode());
//
//        // TODO： 保存到内存中。
//        // String key = lockPriority.getSiteId() + "_" + lockPriority.getAreaCode();
//        String key = lockPriority.getSiteId() + "";
//        CBSData.lockPriorityMap.put(key, lockPriority);
//        trafficJamRelation.setSorted(true);
//
//        return lockPriority;
//    }

    @NotNull
    public static List<BlockRelation> getBlockRelations(Map<String, List<JamModel>> pathJamMap) {
        List<BlockRelation> blockRelationList = new ArrayList<>();

        // 遍历pathJamMap，找出被谁阻挡的最多的小车，然后将其优先级设置为最高。
        // 比如小车A被小车B和小车C阻挡了，那么小车A的优先级就会被设置为最高。
        // 然后小车B和小车C的优先级就会被设置为第二高。
        for (Map.Entry<String, List<JamModel>> entry : pathJamMap.entrySet()) {
            String vehicleId = entry.getKey(); // 小车ID. 被阻挡
            List<JamModel> jamModels = entry.getValue();
            for (JamModel jamModel : jamModels) {
                String blockedByVehicleId = jamModel.getVehicleUniqueId(); // 阻挡的车
                BlockRelation blockRelation = new BlockRelation(blockedByVehicleId, vehicleId);
                blockRelationList.add(blockRelation);
            }
        }
        return blockRelationList;
    }

    //锁格优先级得分
    public static int getPriorityScore(int siteId, int taskPriority, int subTaskPriority, int loadCount, int mapAttribute,
                                       int taskRemainingTime, int speed, int vehicleSpecifications,
                                       int jamCount, int blockedTime, int RemainingTraversableGrids) {
        // 获取权重
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        assert formTemplateService != null;
        // 获取任务优先级权重
        Integer taskPriorityWeight = formTemplateService.getParamValue(siteId, "All", "taskPriorityWeight", 1);
        // 子任务优先级
        Integer subTaskPriorityTrafficWeight = formTemplateService.getParamValue(siteId, "All", "subTaskPriorityTrafficWeight", 1);
        // 获取载具数量权重
        Integer loadCountWeight = formTemplateService.getParamValue(siteId, "All", "loadCountWeight", 1);
        // 获取地图属性权重
        Integer mapAttributeWeight = formTemplateService.getParamValue(siteId, "All", "mapPriorityWeight", 1);
        // 获取任务剩余时间权重
        Integer taskRemainingTimeWeight = formTemplateService.getParamValue(siteId, "All", "taskRemainingTimeWeight", 1);
        // 获取速度权重
        Integer speedWeight = formTemplateService.getParamValue(siteId, "All", "vehicleSpeedStatusWeight", 1);
        // 获取车辆规格权重
        Integer vehicleSpecificationsWeight = formTemplateService.getParamValue(siteId, "All", "VehicleSpecificationsWeight", 1);
        // 获取堵车数量权重
        Integer jamCountWeight = formTemplateService.getParamValue(siteId, "All", "BlockedVehicleNumberWeight", 1);
        // 获取堵车时间权重
        Integer blockedTimeWeight = formTemplateService.getParamValue(siteId, "All", "BlockedTimeWeight", 1);
        // 获取剩余可通行网格数量权重
        Integer RemainingTraversableGridsWeight = formTemplateService.getParamValue(siteId, "All", "RemainingTraversableGridsWeight", 1);

        int speedScore = 0;
        if (speed > 0) {
            speedScore = speedWeight;
        }

        // 计算锁格优先级得分
        return taskPriority * taskPriorityWeight + subTaskPriority * subTaskPriorityTrafficWeight + loadCount * loadCountWeight + mapAttribute * mapAttributeWeight +
                taskRemainingTime * taskRemainingTimeWeight + speedScore + vehicleSpecifications * vehicleSpecificationsWeight +
                jamCount * jamCountWeight + blockedTime * blockedTimeWeight + RemainingTraversableGrids * RemainingTraversableGridsWeight;
    }

}
