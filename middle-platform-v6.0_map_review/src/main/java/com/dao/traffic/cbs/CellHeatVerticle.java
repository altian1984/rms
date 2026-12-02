package com.dao.traffic.cbs;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.mapc.TMap;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.model.path.LockPriority;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.cbs.dto.SitePointHeatDTO;
import com.dao.traffic.cbs.model.*;
import com.dao.traffic.cbs.util.HeatUtil;
import com.dao.util.SpringUtil;
import io.vertx.core.AbstractVerticle;
import lombok.extern.slf4j.Slf4j;

import java.util.*;

/**
 * 点位热度计算
 * @author Jie.Tan
 * @date 2025/5/6 16:57
 */
@Slf4j
public class CellHeatVerticle extends AbstractVerticle {

    private RMSLogService rmsLogService;

    private CommonSiteMemoryManager commonSiteMemoryManager;

    private MatrixMapService mapService;

    private static final Map<Integer, NodeIdCircularBufferStorage> siteNodeRealTimeHeatStorageMap = new HashMap<>();

    private static final Map<Integer, NodeIdCircularBufferStorage> siteNodeFutureHeatStorageMap = new HashMap<>();

    private static final Map<String, VehicleStayDurationData> vehicleStayDurationDataHashMap = new HashMap<>();

    private static final Map<Integer, LocationStayDurationData> siteLocationStayDurationDataHashMap = new HashMap<>();


    public CellHeatVerticle() {

    }

    public void start() throws Exception {
        super.start();
        this.rmsLogService = new RMSLogService();
        rmsLogService.setLog(log);
        this.initPeriod();
    }

    public void stop() throws Exception {
        super.stop();
    }

    private static final long PERIODIC_INTERVAL = 500;
    private static final long CALC_INTERVAL = 100;

    private long lastCalcTime = 0;
    private void initPeriod() {
        CBSManager.getCBSVertx().setPeriodic(PERIODIC_INTERVAL, id -> {
            if (System.currentTimeMillis() - this.lastCalcTime > CALC_INTERVAL) {
                refreshTaskHeat();
                this.lastCalcTime = System.currentTimeMillis();
            }
        });
    }

    private void refreshTaskHeat() {
        if (this.commonSiteMemoryManager == null) {
            this.commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        }
        if (this.mapService == null) {
            this.mapService = SpringUtil.getBean(MatrixMapService.class);
        }
        if (commonSiteMemoryManager == null) {
            this.rmsLogService.error(null,"CellHeatCalculate - commonSiteMemoryManager is null");
            return;
        }
        if (mapService == null) {
            this.rmsLogService.error(null,"CellHeatCalculate - mapService is null");
            return;
        }

        // 获取权重
        FormTemplateService formTemplateService = SpringUtil.getBean(FormTemplateService.class);
        if (formTemplateService == null) {
            this.rmsLogService.error(null,"CellHeatCalculate - formTemplateService is null");
            return;
        }

        boolean isSiteLock = commonSiteMemoryManager.isSystemLock();
        if (isSiteLock) {
            Set<Integer> siteIds = commonSiteMemoryManager.getSiteIds();

            for (Integer siteId : siteIds) {
                // 判断这个siteId是否需要用到点位热度
                SitePointHeatDTO sitePointHeatDTO = CBSData.sitePointHeatDTOMap.computeIfAbsent(siteId, key -> new SitePointHeatDTO());
                if (!CBSData.pointHeatFlagMap.getOrDefault(siteId, false)) {
                    sitePointHeatDTO.setActive(false);
                    sitePointHeatDTO.clear();
                    continue;
                } else {
                    sitePointHeatDTO.setActive(true);
                }

                // 获取任务优先级权重
                Integer realTimeHeatWeight = formTemplateService.getParamValue(siteId, "All", "realTimeHeatWeight", 6);
                Integer futureHeatWeight = formTemplateService.getParamValue(siteId, "All", "futureHeatWeight", 4);

                Integer realTimeHeatSamplingCount = formTemplateService.getParamValue(siteId, "All", "realTimeHeatSamplingCount", 360);
                Integer futureHeatSamplingCount = formTemplateService.getParamValue(siteId, "All", "futureHeatSamplingCount", 120);
                Integer futureHeatSelectNodeCount = formTemplateService.getParamValue(siteId, "All", "futureHeatSelectNodeCount", 5);
                Integer costOfUnitHeat = formTemplateService.getParamValue(siteId, "All", "costOfUnitHeat", 100);

                NodeIdCircularBufferStorage realTimeHeatStorage = siteNodeRealTimeHeatStorageMap.computeIfAbsent(siteId, key -> new NodeIdCircularBufferStorage(realTimeHeatSamplingCount));
                NodeIdCircularBufferStorage futureHeatStorage = siteNodeFutureHeatStorageMap.computeIfAbsent(siteId, key -> new NodeIdCircularBufferStorage(futureHeatSamplingCount));
                realTimeHeatStorage.updateBufferCapacity(realTimeHeatSamplingCount);
                futureHeatStorage.updateBufferCapacity(futureHeatSelectNodeCount);
                LocationStayDurationData locationStayDurationData = siteLocationStayDurationDataHashMap.computeIfAbsent(siteId, key -> new LocationStayDurationData());
                locationStayDurationData.clear();

                // 先计算实时热度
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
                Set<String> allNodeIdsAt = new HashSet<>();
                for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {
                    String vehicleId = entry.getKey();
                    VehicleInfo vehicleInfo = entry.getValue();
                    try {
                        if (vehicleInfo == null) {
                            continue;
                        }

                        String currentLocationId = vehicleInfo.getCurrentLocationId();
                        allNodeIdsAt.add(currentLocationId);

                        VehicleStayDurationData vehicleStayDurationData = vehicleStayDurationDataHashMap.computeIfAbsent(vehicleId, key -> new VehicleStayDurationData());
                        vehicleStayDurationData.setLocationId(currentLocationId);
                        vehicleStayDurationData.setArriveTime(vehicleInfo.getArriveTime());

                        locationStayDurationData.addLocation(currentLocationId, vehicleStayDurationData.getArriveTime());

                    } catch (Exception e) {
                        this.rmsLogService.debug(siteId, "CellHeatCalculate - 计算点位热度失败，vehicleId:{}，异常[{}]", vehicleId,  Arrays.toString(e.getStackTrace()));
                    }
                }
                realTimeHeatStorage.addUsedNodeIds(allNodeIdsAt);

                //再看预测热度
                // 计算任务热度
                Set<String> allNodeIdsToPass = new HashSet<>();
                for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {
                    String vehicleId = entry.getKey();
                    List<String> nodeIdsToPass = calculateTaskHeat(vehicleId, commonSiteMemory, futureHeatSelectNodeCount);
                    allNodeIdsToPass.addAll(nodeIdsToPass);
                }
                futureHeatStorage.addUsedNodeIds(allNodeIdsToPass);

                // 计算任务热度
                updateHeatToAStart(siteId, realTimeHeatStorage, futureHeatStorage, realTimeHeatWeight, futureHeatWeight, costOfUnitHeat, locationStayDurationData);
            }
        }
    }

    // 计算小车点位热度
    private void calculateVehicleHeat(String vehicleId, VehicleInfo vehicleInfo, NodeIdCircularBufferStorage realTimeHeatStorage) {
        // 1. 实时热度
        // 采样小车的点位
        String currentLocationId = vehicleInfo.getCurrentLocationId();
        realTimeHeatStorage.add(currentLocationId, true);
    }

    private void updateHeatToAStart(Integer siteId, NodeIdCircularBufferStorage realTimeHeatStorage, NodeIdCircularBufferStorage futureHeatStorage,
                                    Integer realTimeHeatWeight, Integer futureHeatWeight, Integer costOfUnitHeat, LocationStayDurationData locationStayDurationData ) {
        TMap tMap = CBSManager.siteTimeInfluenceMap.computeIfAbsent(siteId, key -> new TMap(siteId));
        SitePointHeatDTO sitePointHeatDTO = CBSData.sitePointHeatDTOMap.computeIfAbsent(siteId, key -> new SitePointHeatDTO());


        // 对实时热度和预测热度进行加权平均
        // 1. 合并所有的点位
        Set<String> allNodeIds = new HashSet<>();
        allNodeIds.addAll(realTimeHeatStorage.getUsedNodeIds());
        allNodeIds.addAll(futureHeatStorage.getUsedNodeIds());

        // 2. 计算每个点位的热度
        for (String nodeId : allNodeIds) {
            int sourceRealTimeHeat = realTimeHeatStorage.queryNodeUseCount(nodeId);
            int sourceFutureHeat = futureHeatStorage.queryNodeUseCount(nodeId);
            long duration = locationStayDurationData.getDuration(nodeId);

            // 3. 加权平均
            int realTimeHeat = sourceRealTimeHeat * realTimeHeatWeight;
            int futureHeat = sourceFutureHeat * futureHeatWeight;
            int heat = (realTimeHeat + futureHeat) / (realTimeHeatWeight + futureHeatWeight);
            int heatCost = heat * costOfUnitHeat;

            tMap.getNodeHeat().put(nodeId, heatCost);
            tMap.getNodeHeatUpdateTime().put(nodeId, System.currentTimeMillis());

            sitePointHeatDTO.clear();
            sitePointHeatDTO.getHeatMap().put(nodeId, heat);
            sitePointHeatDTO.getRealTimeHeatMap().put(nodeId, sourceRealTimeHeat);
            sitePointHeatDTO.getFutureHeatMap().put(nodeId, sourceFutureHeat);
        }
    }

    private List<String> calculateTaskHeat(String vehicleId, CommonSiteMemory commonSiteMemory, Integer futureHeatSelectNodeCount) {
        // 2. 预测热度
        // 检查 commonSiteMemory 是否为 null
        if (commonSiteMemory == null) {
            return Collections.emptyList();
        }
        PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskMap().get(vehicleId);
        // 检查 pathActionTask 是否为 null
        if (pathActionTask == null) {
            return Collections.emptyList();
        }

        List<String> nodeIdsToPass = new ArrayList<>();
        List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
        // 检查 orderNodes 是否为 null
        if (orderNodes == null) {
            return Collections.emptyList();
        }
        int count = 0;
        for (OrderNode orderNode : orderNodes) {
            if (ActionState.FINISHED.equals(orderNode.getActionState())) {
                continue;
            }
            nodeIdsToPass.add(orderNode.getNodeId());
            if (count >= futureHeatSelectNodeCount) {
                break;
            }
            count++;
        }
        return nodeIdsToPass;
    }

    // 计算点位热度
    private void calculateCellHeat(PathActionTask task) {
        calculateTaskCellHeat(task);
    }

    private void calculateTaskCellHeat(PathActionTask task) {
        Integer siteId = task.getSiteId();

        String locationId = task.getCurrentCell().getLocationId();
        long stayTime = calculatePointStayTime(task);
        int jam = calculatePointJam(task);

        // 将stayTime转化为秒级，类型转化为int，提升计算效率
        stayTime = stayTime / 1000;
        if (stayTime > Integer.MAX_VALUE) {
            stayTime = Integer.MAX_VALUE;
        }
        int intStayTime = (int) stayTime;

        int a = CBSData.waitingTimeCoefficientMap.getOrDefault(siteId, 1000);
        int b = CBSData.congestionCoefficientMap.getOrDefault(siteId, 1000);
        int heatValue = HeatUtil.getHeatValue(intStayTime, jam, a, b);

        PointHeat pointHeat = CBSData.pointHeatMap.computeIfAbsent(locationId, k -> new PointHeat());
        HeatData heatData = new HeatData(heatValue, System.currentTimeMillis());
        pointHeat.getHeatMap().put(locationId, heatData);

        if (!CBSManager.siteTimeInfluenceMap.containsKey(siteId)) {
            TMap tMap = new TMap();
            tMap.setSiteId(siteId);
            CBSManager.siteTimeInfluenceMap.put(siteId, tMap);
        }
        TMap tMap = CBSManager.siteTimeInfluenceMap.get(siteId);

        tMap.getNodeHeat().put(locationId, heatValue);
        tMap.getNodeHeatUpdateTime().put(locationId, System.currentTimeMillis());
    }

    // 计算点位停留时间
    private long calculatePointStayTime(PathActionTask task) {
        String locationId = task.getCurrentCell().getLocationId();

        for (int i = 0; i < task.getOrderNodes().size(); i++) {
            OrderNode orderNode = task.getOrderNodes().get(i);
            if (locationId.equals(orderNode.getNodeId())) {
                long startTime = orderNode.getStartTime();
                return System.currentTimeMillis() - startTime;
            }
        }
        return 0;
    }

    // 计算点位拥堵的情况
    private int calculatePointJam(PathActionTask task) {
        String locationId = task.getCurrentCell().getLocationId();

        Integer siteId = task.getSiteId();
        String areaCode = null;

        for (int i = 0; i < task.getOrderNodes().size(); i++) {
            OrderNode orderNode = task.getOrderNodes().get(i);
            if (locationId.equals(orderNode.getNodeId())) {
                areaCode = orderNode.getAreaCode();
            }
        }

        LockPriority lockPriority = CBSData.lockPriorityMap.get(siteId);
        if (lockPriority == null) {
            return 0;
        }
        if (!lockPriority.getPriorityMap().containsKey(locationId)) {
            return 0;
        }
        return lockPriority.getPriorityMap().get(locationId);
    }

}
