package com.dao.traffic.heat;


import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.lock.LockCell;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.ErrorStatus;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.util.JsonUtils;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.map.HashedMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class HeatService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TrafficGeometricService trafficGeometricService;

    @Autowired
    private FormTemplateService formTemplateService;

    public static void main(String[] args) {

    }

    /**
     * site所有小车在点位逗留的时间
     *
     * @param siteId
     * @param base
     * @return
     */
    public Map<String, Double> getVehiclesStopCellCosts(Integer siteId, Double base, Integer maxStopCost, Integer functionMultiplier, Integer minStopCost) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null == commonSiteMemory) {
            return null;
        }
        // 记录所以小车当前逗留的点位时间
        if (CollectionUtils.isEmpty(commonSiteMemory.getVehicleInfoMap())) {
            return null;
        }

        Map<String, Double> vehiclesStoppedCellCostMap = new HashedMap();
        Iterator<Map.Entry<String, VehicleInfo>> entries = commonSiteMemory.getVehicleInfoMap().entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<String, VehicleInfo> entry = entries.next();
            String key = entry.getKey();

            try {
                VehicleInfo vehicleInfo = entry.getValue();
                if (null == vehicleInfo) {
                    continue;
                }
                if (!siteId.equals(vehicleInfo.getSiteId())) {
                    continue;
                }
                double stopTime = (System.currentTimeMillis() - vehicleInfo.getArriveTime()) / 1000d;
                Double times = functionMultiplier * Math.pow(base, stopTime) - functionMultiplier + minStopCost;
                Integer cost = times.intValue() > maxStopCost ? maxStopCost : times.intValue();

                String currentLocationId = vehicleInfo.getCurrentLocationId();
                Double savedCost = vehiclesStoppedCellCostMap.get(currentLocationId);
                if (null != savedCost) {
                    vehiclesStoppedCellCostMap.put(currentLocationId, savedCost + cost);
                } else {
                    vehiclesStoppedCellCostMap.put(currentLocationId, Double.valueOf(cost));
                }

                PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
                if (null != pathActionTask) {
                    int start = null == pathActionTask.getStartIndex() ? 0 : pathActionTask.getStartIndex();
                    int end = null == pathActionTask.getEndIndex() ? 0 : pathActionTask.getEndIndex();
                    List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                    int size = orderNodes.size();
                    if (end + 1 < size) {
                        OrderNode orderNode = orderNodes.get(end);
                        OrderNode nextOrderNode = orderNodes.get(end + 1);
                        if (null != orderNode && null != orderNode.getNodePosition()
                                && null != nextOrderNode && null != nextOrderNode.getNodePosition()) {
                            String locationId = orderNode.getNodePosition().getLocationId();
                            String nextLocationId = nextOrderNode.getNodePosition().getLocationId();
                            // TODO 下一个点的成本只需要增加 ，当前点到下一个点的成本
                            //vehiclesStoppedCellCostMap.put(nextLocationId, Double.valueOf(locationId));
                        }
                    }
                }

                VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatusMap().get(key);
                if (null != vehicleWorkStatusDTO && (ErrorStatus.ERROR.equals(vehicleWorkStatusDTO.getErrorStatus())
                        || OnlineStatus.OFFLINE.equals(vehicleWorkStatusDTO.getOnlineStatus()))) {
                    GeometricSys3 geometricSys = trafficGeometricService.getGeometricSys(siteId, vehicleInfo.getAreaCode());
                    List<LockCell> lockedCells = geometricSys.getLockCellsByVehicleUniqueId(vehicleWorkStatusDTO.getId());
                    if (!CollectionUtils.isEmpty(lockedCells)) {
                        Iterator<LockCell> it = lockedCells.iterator();
                        while (it.hasNext()) {
                            LockCell lockedCell = it.next();
                            if(lockedCell != null){
                                String lockLocationId = lockedCell.getLocationId();
                                if(lockLocationId != null){
                                    if (lockLocationId.equals(currentLocationId)) {
                                        continue;
                                    } else {
                                        Double lockCellCost = vehiclesStoppedCellCostMap.get(lockLocationId);
                                        if (null != lockCellCost) {
                                            lockCellCost = lockCellCost + cost;
                                        } else {
                                            lockCellCost = Double.valueOf(cost);
                                        }
                                        vehiclesStoppedCellCostMap.put(lockLocationId, lockCellCost);
                                    }
                                }
                            }
                        }
                    }
                }
            }catch (Exception e){
                rmsLogService.debug(siteId,"获取热度异常 [{}]: {}", e.getMessage(), JsonUtils.toJson(e.getStackTrace()));
            }

        }

        return vehiclesStoppedCellCostMap;
    }

    /**
     * site所有小车在点位逗留的时间带来的成本cost热度
     *
     * @param siteId
     * @param base
     * @param functionMultiplier
     * @param minStopCost
     * @return
     */
    public List<HeatDTO> getVehiclesStopCellHeats(Integer siteId, Double base, Integer functionMultiplier,
                                                Integer minStopCost, Integer maxStopCost, Map<String, SysCell> cellMap) {

        Map<String, Double> vehiclesStoppedCellCostMap = getVehiclesStopCellCosts(siteId, base, maxStopCost, functionMultiplier, minStopCost);
        if (CollectionUtils.isEmpty(vehiclesStoppedCellCostMap)) {
            return null;
        }


        List<HeatDTO> vehiclesStoppedCellHeats = new ArrayList<>();
        vehiclesStoppedCellCostMap.forEach((key, value) -> {
            int times = value.intValue();

            //int heat = times.intValue() / 100;
            int heat;
            if (times <= 3000) {
                heat = 1;
            } else if (times <= 10000) {
                heat = 2;
            } else if (times <= 20000) {
                heat = 3;
            } else if (times <= 50000) {
                heat = 4;
            } else if (times <= 130000) {
                heat = 5;
            } else if (times <= 210000) {
                heat = 6;
            } else if (times <= 550000) {
                heat = 7;
            } else if (times <= 1440000) {
                heat = 8;
            } else if (times <= 3770000) {
                heat = 9;
            } else {
                heat = 10;
            }
            SysCell cell = cellMap.get(String.valueOf(key));
            if (null != cell) {
                HeatDTO heatDTO = new HeatDTO(cell.getLocationId(), cell.getX(), cell.getY(), heat);
                vehiclesStoppedCellHeats.add(heatDTO);
            }
        });

        return vehiclesStoppedCellHeats;
    }

}
