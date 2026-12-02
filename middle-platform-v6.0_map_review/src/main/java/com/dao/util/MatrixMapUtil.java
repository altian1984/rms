package com.dao.util;


import com.dao.entity.action.ParamType;
import com.dao.entity.device.DeviceEntity;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.*;
import com.dao.memory.GlobalMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/04/16
 */
@Slf4j
public class MatrixMapUtil {

    /**
     * 根据logicId查询地图
     *
     * @param layout
     * @param areaCode
     * @return
     */
    public static LogicMap getLogMapByLogicId(Layout layout, String areaCode) {
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        if (!CollectionUtils.isEmpty(logicMapList) && areaCode != null && !ParamType.ELEVATOR.toString().equals(areaCode)) {
            return logicMapList.get(areaCode);
        }
        return null;
    }

    /**
     * 获取scope
     *
     * @param matrixMap
     * @return
     */
    public static ScopeInfo getScope(MatrixMap matrixMap, String mapScopeCode) {
        if(mapScopeCode == null){
            mapScopeCode = Constant.DEFAULT;
        }
        return matrixMap.getRouteMap().get(mapScopeCode);
    }

    /**
     * 获取全部的工作站
     *
     * @return
     */
    public static List<Station> getAllStation(Layout layout) {
        List<Station> workStationList = new ArrayList<>();
        if(layout != null){
            Map<String,LogicMap> logicMapList = layout.getAreaList();
            if (!CollectionUtils.isEmpty(logicMapList)) {
                for (LogicMap logicMap : logicMapList.values()) {
                    Util.listAddAll(workStationList, logicMap.getStationList());
                }
            }
        }
        return workStationList;
    }

    /**
     * 查询全部公用的站点
     *
     * @return
     */
    public static Map<String, Station> getAllStations(Layout layout) {
        Map<String, Station> commonFunctionLocationMap = new HashMap<>();
        if(layout == null){
            return commonFunctionLocationMap;
        }
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        List<Station> stationList;
        if (!CollectionUtils.isEmpty(logicMapList)) {
            for (LogicMap logicMap : logicMapList.values()) {
                stationList = logicMap.getStationList();
                if (CollectionUtils.isEmpty(stationList)) {
                    continue;
                }
                for (Station station : stationList) {
                    commonFunctionLocationMap.put(station.getCode(), station);
                }
            }
        }
        return commonFunctionLocationMap;
    }

    /**
     * 查询指定的公用的站点
     *
     * @return
     */
    public static Station getStationByStationCode(Layout layout, String station) {
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        List<Station> stationList;
        if (!CollectionUtils.isEmpty(logicMapList)) {
            for (LogicMap logicMap : logicMapList.values()) {
                stationList = logicMap.getStationList();
                if (!CollectionUtils.isEmpty(stationList)) {
                    for(Station commonFunctionLocation : stationList){
                        if(commonFunctionLocation.getCode().equals(station)){
                            return commonFunctionLocation;
                        }
                    }
                }

            }
        }
        return null;
    }

    /**
     * 根据站点停止点查询station
     * @param layout
     * @param locationId
     * @return
     */
    public static Map<String, Station> getStationByStopLocationId(Layout layout, String locationId) {
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        List<Station> stationList;
        Map<String, Station> stationMap = new HashMap<>(); //key-stationCode
        if (!CollectionUtils.isEmpty(logicMapList)) {
            for (LogicMap logicMap : logicMapList.values()) {
                stationList = logicMap.getStationList();
                if (!CollectionUtils.isEmpty(stationList)) {
                    for(Station commonFunctionLocation : stationList){
                        if(commonFunctionLocation.getStopLocationId().equals(locationId)){
                            stationMap.put(commonFunctionLocation.getCode(), commonFunctionLocation);
                        }
                    }
                }

            }
        }
        return stationMap;
    }

    /**
     * 根据逻辑区id查询充电桩
     *
     * @param startAreaCode
     * @param endAreaCode
     * @param layout
     * @return
     */
    public static List<MapCharger> getChargerListByLogicId(String startAreaCode, String endAreaCode, Layout layout) {
        List<MapCharger> chargerList = new ArrayList<>();
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        if(startAreaCode != null){
            if(endAreaCode == null && ParamType.ELEVATOR.toString().equals(startAreaCode)){
                for(LogicMap logicMap : logicMapList.values()){
                    if(logicMap != null){
                        Util.listAddAll(chargerList, logicMap.getChargerList());
                    }
                }
            }else{
                LogicMap logicMap = logicMapList.get(startAreaCode);
                if(logicMap != null){
                    Util.listAddAll(chargerList, logicMap.getChargerList());
                }
            }

        }

        if (endAreaCode != null && !endAreaCode.equals(startAreaCode)) {
            LogicMap logicMap = logicMapList.get(endAreaCode);
            if(logicMap != null){
                Util.listAddAll(chargerList, logicMap.getChargerList());
            }
        }

        return chargerList;
    }

    /**
     * 获取地图中定义的全部充电桩
     *
     * @param layout
     * @return
     */
    public static List<MapCharger> getAllChargerList(Layout layout) {
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        List<MapCharger> mapChargers = new ArrayList<>();
        if (!CollectionUtils.isEmpty(logicMapList)) {
            for (LogicMap logicMap : logicMapList.values()) {
                Util.listAddAll(mapChargers, logicMap.getChargerList());
            }
        }
        return mapChargers;
    }

    /**
     * 获取地图中定义的全部充电桩
     *
     * @param layout
     * @return
     */
    public static MapCharger getMapCharger(Layout layout,String chargerCode) {
        if(chargerCode == null || layout == null){
            return null;
        }
        Map<String,LogicMap> logicMapList = layout.getAreaList();
        if (!CollectionUtils.isEmpty(logicMapList)) {
            for (LogicMap logicMap : logicMapList.values()) {
                if(!CollectionUtils.isEmpty(logicMap.getChargerMap())){
                    MapCharger mapCharger = logicMap.getChargerMap().get(chargerCode);
                    if(mapCharger != null){
                        return mapCharger;
                    }
                }
            }
        }
        return null;
    }

    public static Elevator getElevator(Layout layout, String code){
        if(code == null || layout == null){
            return null;
        }
        List<Elevator> elevators = layout.getElevatorList();
        if(CollectionUtils.isEmpty(elevators)){
            return null;
        }
        for(Elevator elevator : elevators){
            if(code.equals(elevator.getCode())){
                return elevator;
            }
        }
        return null;
    }

    public static List<DeviceEntity> getDevice(String locationCode){
        if(StringUtils.isEmpty(locationCode)){
            return null;
        }
        return GlobalMemory.deviceMap.values().stream().filter(deviceEntity -> locationCode.equals(deviceEntity.getDeviceLocation())).collect(Collectors.toList());
    }

    /**
     * 根据 电梯楼层获取logicId
     * @param layout
     * @param code
     * @param floor
     * @return
     */
    public static String getElevatorLogicId(Layout layout,String code,Integer floor){
        if(code == null || layout == null || floor ==null){
            return null;
        }
        List<Elevator> elevators = layout.getElevatorList();
        if(CollectionUtils.isEmpty(elevators)){
            return null;
        }
        for(Elevator elevator : elevators){
            if(code.equals(elevator.getCode())){
                Map<String, LogicLocation> logicLocations = elevator.getLogicLocations();
                if(!CollectionUtils.isEmpty(logicLocations)){
                    for (String key : logicLocations.keySet()) {
                        LogicLocation logicLocation = logicLocations.get(key);
                        if(logicLocation!=null && floor.equals(logicLocation.getFloorNumber())){
                            return key;
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * 根据logicId获取等待点
     *
     * @param startMatrixMap
     * @param endMatrixMap
     * @return
     */
    public static List<String> getWaitCellByLogicId(MatrixMap startMatrixMap, MatrixMap endMatrixMap,String mapScopeCode,String targetScopeCode) {
        if(mapScopeCode == null){
            mapScopeCode = Constant.DEFAULT;
        }
        if(targetScopeCode == null){
            targetScopeCode = Constant.DEFAULT;
        }
        List<String> locationIds = new ArrayList<>();
        if (startMatrixMap != null) {
            ScopeInfo scope = getScope(startMatrixMap,mapScopeCode);
            if(scope != null && scope.getWaitLocationIds() != null){
                locationIds.addAll(scope.getWaitLocationIds());
            }
            if (endMatrixMap != null && !startMatrixMap.getAreaCode().equals(endMatrixMap.getAreaCode())) {
                scope = getScope(endMatrixMap,targetScopeCode);
                if(scope != null && scope.getWaitLocationIds() != null){
                    locationIds.addAll(scope.getWaitLocationIds());
                }
            }
        }
        return locationIds;
    }

    /**
     * 根据logicId获取跟车点
     *
     * @param startMatrixMap
     * @param endMatrixMap
     * @return
     */
    public static List<String> getFollowCellByLogicId(MatrixMap startMatrixMap, MatrixMap endMatrixMap,String mapScopeCode,String targetScopeCode) {
        if(mapScopeCode == null){
            mapScopeCode = Constant.DEFAULT;
        }
        if(targetScopeCode == null){
            targetScopeCode = Constant.DEFAULT;
        }
        List<String> locationIds = new ArrayList<>();
        if (startMatrixMap != null) {
            ScopeInfo scope = getScope(startMatrixMap,mapScopeCode);
            if(scope != null && scope.getFollowLocationIds() != null){
                locationIds.addAll(scope.getFollowLocationIds());
            }
            if (endMatrixMap != null && !startMatrixMap.getAreaCode().equals(endMatrixMap.getAreaCode())) {
                scope = getScope(endMatrixMap,targetScopeCode);
                if(scope != null && scope.getFollowLocationIds() != null){
                    locationIds.addAll(scope.getFollowLocationIds());
                }
            }
        }
        return locationIds;
    }


    /**
     * 查询充电桩中对应的充电点位
     *
     * @param mapChargerList
     * @return
     */
    public static List<String> getChargerCellId(List<MapCharger> mapChargerList) {
        List<String> chargerCellIdList = new ArrayList<>();
        List<ChargerCell> chargingCells;
        if (!CollectionUtils.isEmpty(mapChargerList)) {
            for (MapCharger mapCharger : mapChargerList) {
                chargingCells = mapCharger.getChargingCells();
                for (ChargerCell chargingCell : chargingCells) {
                    if(chargingCell.getLocationId() != null){
                        chargerCellIdList.add(chargingCell.getLocationId());
                    }
                }
            }
        }
        return chargerCellIdList;
    }


    /**
     * 获取所有block点
     *
     * @param startMatrixMap
     * @param endMatrixMap
     * @return
     */
    public static List<String> getBlockCellsByStartAndEnd(MatrixMap startMatrixMap, MatrixMap endMatrixMap,String mapScopeCode,String targetMapScopeCode) {
        if(mapScopeCode == null){
            mapScopeCode = Constant.DEFAULT;
        }
        List<String> blockCells = new ArrayList<>();
        if (startMatrixMap != null) {
            ScopeInfo scope = startMatrixMap.getRouteMap().get(mapScopeCode);
            if(scope != null && scope.getBlockLocationIds() != null){
                blockCells.addAll(scope.getBlockLocationIds());
            }
        }
        if (endMatrixMap != null && (startMatrixMap == null ||  !endMatrixMap.getAreaCode().equals(startMatrixMap.getAreaCode()))) {
            ScopeInfo scope = endMatrixMap.getRouteMap().get(targetMapScopeCode);
            if(scope != null && scope.getBlockLocationIds() != null){
                blockCells.addAll(scope.getBlockLocationIds());
            }
        }
        return blockCells;
    }

    /**
     * 根据起点和终点返回货架的
     *
     * @param matrixMap
     * @return
     */
    public static List<String> getAllBlockCells(MatrixMap matrixMap,String mapScopeCode) {
        if(mapScopeCode == null){
            mapScopeCode = Constant.DEFAULT;
        }
        List<String> blockCells = new ArrayList<>();
        ScopeInfo scope = matrixMap.getRouteMap().get(mapScopeCode);
        if(scope != null && scope.getBlockLocationIds() != null){
            blockCells.addAll(scope.getBlockLocationIds());
        }
        return blockCells;
    }

    /**
     * @param layout
     * @return
     */
    public static RestCell getRestCell(Layout layout,String code) {
        if(layout == null){
            return null;
        }
        Map<String,LogicMap> logicAreaList = layout.getAreaList();
        if(!CollectionUtils.isEmpty(logicAreaList)){
            for(LogicMap logicMap : logicAreaList.values()){
                if(!CollectionUtils.isEmpty(logicMap.getRestLocationMap())){
                    RestCell restCell = logicMap.getRestLocationMap().get(code);
                    if(restCell != null){
                        return restCell;
                    }
                }
            }
        }
        return null;
    }

    /**
     * @param layout
     * @return
     */
    public static List<RestCell> getAllRestCell(Layout layout) {
        List<RestCell> vehicleCellList = new ArrayList<>();
        if(layout == null){
            return vehicleCellList;
        }
        Map<String,LogicMap> logicAreaList = layout.getAreaList();
        if(!CollectionUtils.isEmpty(logicAreaList)){
            for(LogicMap logicMap : logicAreaList.values()){
                Util.listAddAll(vehicleCellList, logicMap.getRestLocations());
            }
        }
        return vehicleCellList;
    }


    public static List<RestCell> getRestCellIdsByLogicId(String startAreaCode, String endAreaCode, Layout layout,String vehicleModel, String vehicleType) {
        List<RestCell> vehicleCellList = new ArrayList<>();
        if (startAreaCode != null) {
            if(endAreaCode == null && ParamType.ELEVATOR.toString().equals(startAreaCode)){
                for(LogicMap logicMap : layout.getAreaList().values()){
                    Util.listAddAll(vehicleCellList, logicMap.getRestLocations());
                }
            }else{
                Util.listAddAll(vehicleCellList, layout.getAreaList().get(startAreaCode).getRestLocations());
            }
        }
        if (endAreaCode != null){
            Util.listAddAll(vehicleCellList, layout.getAreaList().get(endAreaCode).getRestLocations());
        }
        return vehicleCellList;
    }

    /**
     * 根据起点终点查询休息点的id
     *
     * @param startAreaCode
     * @param endAreaCode
     * @param layout
     * @return
     */
    public static List<String> getSafetyCellIdsByStartAndEnd(String startAreaCode, String endAreaCode, Layout layout, List<String> supportMapIds) {
        List<String> vehicleCellList = new ArrayList<>();
        if (startAreaCode != null) {
            if(endAreaCode == null && ParamType.ELEVATOR.toString().equals(startAreaCode)){
                for(LogicMap logicMap : layout.getAreaList().values()){
                    if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getSafeAreaLocationIds())){
                        for(String taskLocationId : logicMap.getSafeAreaLocationIds()){
                            SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                            if(sysCell != null && sysCell.getCellMap() != null){
                                if(CollectionUtils.isEmpty(supportMapIds)){
                                    vehicleCellList.add(taskLocationId);
                                }else{
                                    for(String mapId : sysCell.getCellMap().keySet()){
                                        if(supportMapIds.contains(mapId)){
                                            vehicleCellList.add(taskLocationId);
                                        }
                                    }
                                }
                            }
                        }
                    }

                }
            }else{
                LogicMap logicMap = layout.getAreaList().get(startAreaCode);
                if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getSafeAreaLocationIds())){
                    for(String taskLocationId : logicMap.getSafeAreaLocationIds()){
                        SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                        if(sysCell != null && sysCell.getCellMap() != null){
                            if(CollectionUtils.isEmpty(supportMapIds)){
                                vehicleCellList.add(taskLocationId);
                            }else{
                                for(String mapId : sysCell.getCellMap().keySet()){
                                    if(supportMapIds.contains(mapId)){
                                        vehicleCellList.add(taskLocationId);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (endAreaCode != null && !endAreaCode.equals(startAreaCode)){
            LogicMap logicMap = layout.getAreaList().get(endAreaCode);
            if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getSafeAreaLocationIds())){
                for(String taskLocationId : logicMap.getSafeAreaLocationIds()){
                    SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                    if(sysCell != null && sysCell.getCellMap() != null){
                        if(CollectionUtils.isEmpty(supportMapIds)){
                            vehicleCellList.add(taskLocationId);
                        }else{
                            for(String mapId : sysCell.getCellMap().keySet()){
                                if(supportMapIds.contains(mapId)){
                                    vehicleCellList.add(taskLocationId);
                                }
                            }
                        }
                    }
                }
            }
        }
        return vehicleCellList;
    }

    /**
     * 根据起点终点查询旋转点的id
     *
     * @param startAreaCode
     * @param endAreaCode
     * @param layout
     * @return
     */
    public static List<String> getRotateCellIdsByStartAndEnd(String startAreaCode, String endAreaCode, Layout layout, List<String> supportMapIds) {
        List<String> vehicleCellList = new ArrayList<>();
        if (startAreaCode != null) {
            if(endAreaCode == null && ParamType.ELEVATOR.toString().equals(startAreaCode)){
                for(LogicMap logicMap : layout.getAreaList().values()){
                    if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getRotateLocationIds())){
                        for(String taskLocationId : logicMap.getRotateLocationIds()){
                            SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                            if(sysCell != null && sysCell.getCellMap() != null){
                                if(CollectionUtils.isEmpty(supportMapIds)){
                                    vehicleCellList.add(taskLocationId);
                                }else{
                                    for(String mapId : sysCell.getCellMap().keySet()){
                                        if(supportMapIds.contains(mapId)){
                                            vehicleCellList.add(taskLocationId);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }else{
                LogicMap logicMap = layout.getAreaList().get(startAreaCode);
                if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getRotateLocationIds())){
                    for(String taskLocationId : logicMap.getRotateLocationIds()){
                        SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                        if(sysCell != null && sysCell.getCellMap() != null){
                            if(CollectionUtils.isEmpty(supportMapIds)){
                                vehicleCellList.add(taskLocationId);
                            }else{
                                for(String mapId : sysCell.getCellMap().keySet()){
                                    if(supportMapIds.contains(mapId)){
                                        vehicleCellList.add(taskLocationId);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (endAreaCode != null && !endAreaCode.equals(startAreaCode)){
            LogicMap logicMap = layout.getAreaList().get(endAreaCode);
            if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getRotateLocationIds())){
                for(String taskLocationId : logicMap.getRotateLocationIds()){
                    SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                    if(sysCell != null && sysCell.getCellMap() != null){
                        if(CollectionUtils.isEmpty(supportMapIds)){
                            vehicleCellList.add(taskLocationId);
                        }else{
                            for(String mapId : sysCell.getCellMap().keySet()){
                                if(supportMapIds.contains(mapId)){
                                    vehicleCellList.add(taskLocationId);
                                }
                            }
                        }
                    }
                }
            }
        }
        return vehicleCellList;
    }

    /**
     * 根据起点终点查询接任务点的id
     *
     * @param startAreaCode
     * @param endAreaCode
     * @param layout
     * @return
     */
    public static List<String> getTaskeCellIdsByStartAndEnd(String startAreaCode, String endAreaCode, Layout layout, List<String> supportMapIds) {
        List<String> vehicleCellList = new ArrayList<>();
        if (startAreaCode != null) {
            List<String> rotateLocationIds = getTaskeCellIdsByLogicId(startAreaCode,layout,supportMapIds);
            if(!CollectionUtils.isEmpty(rotateLocationIds)){
                vehicleCellList.addAll(rotateLocationIds);
            }
        }
        if (endAreaCode != null && !endAreaCode.equals(startAreaCode)){
            List<String> rotateLocationIds = getTaskeCellIdsByLogicId(endAreaCode,layout,supportMapIds);
            if(!CollectionUtils.isEmpty(rotateLocationIds)){
                vehicleCellList.addAll(rotateLocationIds);
            }
        }
        return vehicleCellList;
    }

    /**
     * 根据起点终点查询接任务点的id
     *
     * @param areaCode
     * @param layout
     * @return
     */
    public static List<String> getTaskeCellIdsByLogicId(String areaCode, Layout layout, List<String> supportMapIds) {
        List<String> vehicleCellList = new ArrayList<>();
        if (areaCode != null) {
            if(ParamType.ELEVATOR.toString().equals(areaCode)){
                for(LogicMap logicMap : layout.getAreaList().values()){
                    if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getTaskLocationIds())){
                        for(String taskLocationId : logicMap.getTaskLocationIds()){
                            SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                            if(sysCell != null && sysCell.getCellMap() != null){
                                if(CollectionUtils.isEmpty(supportMapIds)){
                                    if(!vehicleCellList.contains(taskLocationId)){
                                        vehicleCellList.add(taskLocationId);
                                    }
                                }else{
                                    for(String mapId : sysCell.getCellMap().keySet()){
                                        if(supportMapIds.contains(mapId)){
                                            if(!vehicleCellList.contains(taskLocationId)){
                                                vehicleCellList.add(taskLocationId);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }else{
                LogicMap logicMap = layout.getAreaList().get(areaCode);
                if(logicMap != null && !CollectionUtils.isEmpty(logicMap.getTaskLocationIds())){
                    for(String taskLocationId : logicMap.getTaskLocationIds()){
                        SysCell sysCell = layout.getSysCellMap().get(taskLocationId);
                        if(sysCell != null && sysCell.getCellMap() != null){
                            if(CollectionUtils.isEmpty(supportMapIds)){
                                if(!vehicleCellList.contains(taskLocationId)){
                                    vehicleCellList.add(taskLocationId);
                                }
                            }else{
                                for(String mapId : sysCell.getCellMap().keySet()){
                                    if(supportMapIds.contains(mapId)){
                                        if(!vehicleCellList.contains(taskLocationId)){
                                            vehicleCellList.add(taskLocationId);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return vehicleCellList;
    }




    /**
     * 获取辅助旋转点
     *
     * @param rotateCellIds
     * @return
     */
    public static List<Integer> getAssistRotateCellIds(List<Integer> rotateCellIds) {
        if (!CollectionUtils.isEmpty(rotateCellIds) && rotateCellIds.size() > 1) {
            return new ArrayList<>(rotateCellIds.subList(1, rotateCellIds.size()));
        }
        return new ArrayList<>(1);
    }

    /**
     * 获取点位间的距离
     *
     * @return
     */
    public static Integer getCellDistance(SysCell currentCell, SysCell targetCell) {

        if (null == targetCell || null == currentCell) {
            return 1000000;
        }
        Integer targetCellX = targetCell.getX();
        Integer targetCellY = targetCell.getY();
        Integer distance = Math.abs(targetCellX - currentCell.getX()) + Math.abs(targetCellY - currentCell.getY());

        if (currentCell.getAreaCode() == null || targetCell.getAreaCode() == null || !currentCell.getAreaCode().equals(targetCell.getAreaCode())) {
            distance = distance + 1000000;
        }

        return distance;
    }

    /**
     * 根据逻辑区查询巷道
     *
     * @param startMatrixMap
     * @param endMatrixMap
     * @param mapScopeCode
     * @return
     */
    public static List<Tunnel> getTunnelByStartAndEnd(MatrixMap startMatrixMap, MatrixMap endMatrixMap, String mapScopeCode, String targetScopeCode) {
        if(mapScopeCode == null){
            mapScopeCode = Constant.DEFAULT;
        }
        ScopeInfo scope = getScope(startMatrixMap,mapScopeCode);
        List<Tunnel> tunnelList = new ArrayList<>();
        if(scope != null){
            Util.listAddAll(tunnelList, scope.getTunnels());
        }
        if (endMatrixMap != null && (startMatrixMap == null || !endMatrixMap.getAreaCode().equals(startMatrixMap.getAreaCode()))) {
            scope = getScope(endMatrixMap,targetScopeCode);
            if(scope != null){
                Util.listAddAll(tunnelList, scope.getTunnels());
            }
        }
        return tunnelList;
    }

    /**
     * 根据门架code查询 门架信息
     *
     * @param layout
     * @return
     */
    public static MapGantryPoint getMapGantryByMapCode(Layout layout, String mapCode, String loadSpec) {
        if(StringUtils.isEmpty(mapCode) || layout == null || StringUtils.isEmpty(loadSpec)){
            return null;
        }
        Map<String,LogicMap> logicMaps = layout.getAreaList();
        MapGantry gantry = null;
        if(!CollectionUtils.isEmpty(logicMaps)){
            for (LogicMap logicMap : logicMaps.values()) {
                List<MapGantry> gantries = logicMap.getGantries();
                if(gantry == null &&!CollectionUtils.isEmpty(gantries)){
                    for (MapGantry value : gantries) {
                        if(mapCode.equals(value.getCode())){
                            gantry = value;
                            break;
                        }
                    }
                }
            }
        }
        if(gantry!=null && !CollectionUtils.isEmpty(gantry.getMapGantryPoints())){
            List<MapGantryPoint> points = gantry.getMapGantryPoints();
            List<MapGantryPoint> matchPoints = points.stream().filter(item->!CollectionUtils.isEmpty(item.getPodSpecificationCode())
                    && item.getPodSpecificationCode().contains(loadSpec)).collect(Collectors.toList());
            if(!CollectionUtils.isEmpty(matchPoints)){
                return matchPoints.get(0);
            }
        }
        return null;
    }


    public static MapGantry getMapGantryCodeByStationCode(Layout layout,String mapCode){
        if(StringUtils.isEmpty(mapCode) || layout == null){
            return null;
        }
        Map<String,LogicMap> logicMaps = layout.getAreaList();
        MapGantry gantry = null;
        if(!CollectionUtils.isEmpty(logicMaps)){
            for (LogicMap logicMap : logicMaps.values()) {
                List<MapGantry> gantries = logicMap.getGantries();
                if(gantry == null &&!CollectionUtils.isEmpty(gantries)){
                    for (MapGantry value : gantries) {
                        if(mapCode.equals(value.getCode())){
                            gantry = value;
                            break;
                        }
                    }
                }
            }
        }
        return gantry;
    }

    public static String getMapGantryCodeByStationLocationId(Layout layout,String locationId){
        if(StringUtils.isEmpty(locationId) || layout == null ){
            return null;
        }
        Map<String,LogicMap> logicMaps = layout.getAreaList();
        String mapCode = null;
        if(!CollectionUtils.isEmpty(logicMaps)){
            for (LogicMap logicMap : logicMaps.values()) {
                List<MapGantry> gantries = logicMap.getGantries();
                if(!CollectionUtils.isEmpty(gantries)){
                    for (MapGantry value : gantries) {
                        if(!CollectionUtils.isEmpty(value.getMapGantryPoints())){
                            long count = value.getMapGantryPoints().stream().filter(item->locationId.equals(item.getPointCode())).count();
                            if(count >0 ){
                                mapCode = value.getCode();
                                return mapCode;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * 获取zongMakerCode
     * @param locationId
     * @param layout
     * @return
     */
    public static List<String> getZoneMakerCode(String locationId, Layout layout){
        if(StringUtils.isEmpty(locationId) || layout == null ){
            return null;
        }
        Map<String,LogicMap> logicAreaList = layout.getAreaList();
        List<String> zoneMakerCodes = new ArrayList<>();
        if (!CollectionUtils.isEmpty(logicAreaList)){
            for (LogicMap logicMap : logicAreaList.values()){
                List<ZoneMarker> zoneMarkers = logicMap.getZoneMarker();
                if (!CollectionUtils.isEmpty(zoneMarkers)){
                    for(ZoneMarker zoneMarker : zoneMarkers){
                        zoneMakerCodes.add(zoneMarker.getCode());
                    }
                }
            }
        }
        return zoneMakerCodes;
    }

    /**
     * 获取点位有关系所有点位
     *
     * @param matrixMap
     * @param cellId
     * @return
     */
    public static Map<String, List<Relation>> getRelatedCellIds(MatrixMap matrixMap, String cellId) {

        Map<String, List<Relation>> relationMap = new HashMap<>();
        if (null != matrixMap && null != matrixMap.getRouteMap()) {
            Iterator<Map.Entry<String, ScopeInfo>> scopeIterator = matrixMap.getRouteMap().entrySet().iterator();
            while (scopeIterator.hasNext()) {
                ScopeInfo scope = scopeIterator.next().getValue();
                if (null != scope && null != scope.getRelationMap()) {
                    Iterator<Relation> relationIterator = scope.getRelationMap().values().iterator();
                    while (relationIterator.hasNext()) {
                        Relation relation = relationIterator.next();
                        if (relation.getTarget().equals(cellId)) {
                            List<Relation> relations = relationMap.get(relation.getSource());
                            if(relations == null){
                                relations = new ArrayList<>();
                            }
                            relations.add(relation);
                            relationMap.put(relation.getSource(), relations);
                        }
                    }
                }
            }
        }
        return relationMap;
    }

    /**
     * 获取点位有关系所有点位
     *
     * @param matrixMap
     * @return
     */
    public static Map<String, Map<String,List<Relation>>> getRelates(MatrixMap matrixMap,String scopeCode) {
        Map<String, Map<String,List<Relation>>> relationMap = new HashMap<>();
        if (null != matrixMap && null != matrixMap.getRouteMap() && scopeCode != null) {
            ScopeInfo scope = matrixMap.getRouteMap().get(scopeCode);
            if (null != scope && null != scope.getRelationMap()) {
                Iterator<Relation> relationIterator = scope.getRelationMap().values().iterator();
                while (relationIterator.hasNext()) {
                    Relation relation = relationIterator.next();
                    if (relation != null) {
                        Cell sourceCell = matrixMap.getCellMap().get(relation.getSource());
                        Cell targetCell = matrixMap.getCellMap().get(relation.getTarget());
                        Map<String,List<Relation>> relations = relationMap.get(sourceCell.getLocationId());
                        if(relations == null){
                            relations = new HashMap<>();
                        }
                        List<Relation> relationList = relations.get(targetCell.getLocationId());
                        if(relationList == null){
                            relationList = new ArrayList<>();
                        }
                        relationList.add(relation);
                        relations.put(targetCell.getLocationId(),relationList);
                        relationMap.put(sourceCell.getLocationId(), relations);
                    }
                }
            }
        }
        return relationMap;
    }

    public static Relation getRelationById(MatrixMap matrixMap, String mapScopeCode, String relationId) {
        if(mapScopeCode == null){
            mapScopeCode = Constant.DEFAULT;
        }
        ScopeInfo scope = getScope(matrixMap,mapScopeCode);
        if(scope != null && null != scope.getRelationMap()){
            return scope.getRelationMap().get(relationId);
        }
        return null;
    }

    public static Cell getCellByMap(Layout layout,MatrixMap matrixMap,MatrixMap targetMatrixMap,String locationId){
        Cell cell = null;
        if(layout != null && layout.getSysCellMap() != null && locationId != null && layout.getSysCellMap().containsKey(locationId)){
            SysCell sysCell = layout.getSysCellMap().get(locationId);
            if(sysCell.getCellMap() != null){
                if(matrixMap != null){
                    cell = sysCell.getCellMap().get(matrixMap.getId());
                }
                if(cell == null && targetMatrixMap != null){
                    cell = sysCell.getCellMap().get(targetMatrixMap.getId());
                }
            }
        }
        return cell;
    }
}
