package com.dao.traffic.cbs;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.lock.LockCell;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficGeometricService;
import com.dao.traffic.model.MapTrafficInfo;
import com.dao.traffic.cbs.model.VehicleTrafficInfo;
import com.dao.util.SpringUtil;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @date 2025 11
 */
public class VehiclePathEnhancementUtil {


    public static MapTrafficInfo getMapTrafficInfo(Integer siteId) {

        MapTrafficInfo mapTrafficInfo = new MapTrafficInfo();
        mapTrafficInfo.setSiteId(siteId);

        List<VehicleTrafficInfo> vehicleTrafficInfoList = VehiclePathEnhancementUtil.getVehicleTrafficInfo(siteId);

        // 根据AreaCode分组
        Map<String, List<VehicleTrafficInfo>> vehicleTrafficInfoMap = new HashMap<>();
        for (VehicleTrafficInfo vehicleTrafficInfo : vehicleTrafficInfoList) {
            String areaCode = vehicleTrafficInfo.getAreaCode();
            if (StringUtils.isBlank(areaCode)) {
                continue;
            }
            vehicleTrafficInfoMap.computeIfAbsent(areaCode, k -> new ArrayList<>()).add(vehicleTrafficInfo);
        }

        // 合并车辆流量信息和地图信息
        for (Map.Entry<String, List<VehicleTrafficInfo>> entry : vehicleTrafficInfoMap.entrySet()) {
            String areaCode = entry.getKey();

            if (mapTrafficInfo.getGraphMapMap().containsKey(areaCode)) {
                continue;
            }

            // TODO：获取地图信息
            GraphMap graphMap = null;

            if (graphMap != null) {
                mapTrafficInfo.getGraphMapMap().put(areaCode, graphMap);
            }

        }

        mapTrafficInfo.setVehicleTrafficInfoMap(vehicleTrafficInfoMap);

        return mapTrafficInfo;
    }


    /**
     * 获取站点下的所有车辆流量信息
     * @param siteId 站点id
     * @return 站点下的所有车辆流量信息
     */
    public static List<VehicleTrafficInfo> getVehicleTrafficInfo(Integer siteId) {

        List<VehicleTrafficInfo> vehicleTrafficInfoList = new ArrayList<>();

        CommonSiteMemoryManager commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        if (commonSiteMemoryManager == null) {
            return vehicleTrafficInfoList;
        }

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (commonSiteMemory == null) {
            return vehicleTrafficInfoList;
        }

        TrafficGeometricService trafficGeometricService = SpringUtil.getBean(TrafficGeometricService.class);

        Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();
        Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
        Map<String, GeometricSys3> geometricSys3Map = new HashMap<>();

        for (Map.Entry<String, VehicleInfo> entry : vehicleInfoMap.entrySet()) {
            String vehicleId = entry.getKey();
            VehicleInfo vehicleInfo = entry.getValue();
            String currentLocationId = vehicleInfo.getCurrentLocationId();
            VehicleTrafficInfo vehicleTrafficInfo = new VehicleTrafficInfo(vehicleId);
            vehicleTrafficInfo.setCurrentLocationId(currentLocationId);
            vehicleTrafficInfoList.add(vehicleTrafficInfo);

            PathActionTask pathActionTask = pathActionTaskMap.get(vehicleId);
            if (pathActionTask == null) {
                continue;
            }
            vehicleTrafficInfo.setTaskId(pathActionTask.getTaskId());
            vehicleTrafficInfo.setStayTime(System.currentTimeMillis() - vehicleInfo.getArriveTime());

            List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
            for (OrderNode node : orderNodes) {
                boolean isCurrentNode = StringUtils.equals(node.getNodeId(), currentLocationId);
                if (ActionState.FINISHED.equals(node.getActionState()) || !isCurrentNode) {
                    continue;
                }

                VehicleTrafficInfo.BriefPathPoint briefPathPoint = new VehicleTrafficInfo.BriefPathPoint(
                        node.getNodeId(),
                        node.getNodePosition().getX().intValue(),
                        node.getNodePosition().getY().intValue(),
                        node.getAngle(),
                        node.getSequenceId()
                );
                vehicleTrafficInfo.getPathPoints().add(briefPathPoint);

                String areaCode = node.getAreaCode();
                if (StringUtils.isBlank(areaCode)) {
                    continue;
                }

                if (trafficGeometricService == null) {
                    continue;
                }

                GeometricSys3 geometricSys = geometricSys3Map.get(areaCode);
                if (geometricSys == null) {
                    geometricSys = trafficGeometricService.getGeometricSys(siteId, areaCode);
                    geometricSys3Map.put(areaCode, geometricSys);
                }

                if (geometricSys != null) {
                    List<LockCell> allLockedCells = geometricSys.getAllLockedCells();
                    for (LockCell lockCell : allLockedCells) {
                        if (!StringUtils.equals(lockCell.getVehicleUniqueId(), vehicleId)) {
                            continue;
                        }
                        if (!StringUtils.equals(lockCell.getNodeId(), currentLocationId)) {
                            continue;
                        }
                        VehicleTrafficInfo.BriefLockCell briefLockCell = new VehicleTrafficInfo.BriefLockCell(
                                lockCell.getNodeId(),
                                lockCell.getGeoModel().getPosition().getX(),
                                lockCell.getGeoModel().getPosition().getY(),
                                Math.round(lockCell.getGeoModel().getAngle())
                        );
                        vehicleTrafficInfo.getLockCells().add(briefLockCell);
                    }
                }

                VehicleTrafficInfo.BriefLockCell briefLockCell = new VehicleTrafficInfo.BriefLockCell(
                        node.getNodeId(),
                        node.getNodePosition().getX().intValue(),
                        node.getNodePosition().getY().intValue(),
                        node.getAngle()
                );
                vehicleTrafficInfo.getLockCells().add(briefLockCell);
            }
        }
        return vehicleTrafficInfoList;
    }


    /**
     * 增强车辆交通信息
     * @param vehicleTrafficInfo 车辆交通信息
     */
    public static void enhanceVehicleTrafficInfo(VehicleTrafficInfo vehicleTrafficInfo) {

    }




}
