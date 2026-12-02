package com.dao.task;

import com.dao.common.lock.LockStoreCellValue;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.mapc.TMap;
import com.dao.mapc.model.DynamicPathCostModel;
import com.dao.mapc.model.LaneData;
import com.dao.mapc.model.LaneVehicleData;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;
import com.dao.task.dto.BlockPathDTO;
import com.dao.task.entity.VehicleTaskType;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.traffic.cbs.CBSData;
import com.dao.traffic.cbs.CBSManager;
import com.dao.traffic.dto.PathSearchResultDTO;
import com.google.gson.reflect.TypeToken;
import com.dao.common.log.RMSLogService;
import com.dao.device.DeviceService;
import com.dao.device.adapter.DeviceAdapterDispatcher;
import com.dao.dto.base.vda5050.*;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.OperateType;
import com.dao.entity.action.ParamType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.mapc.AStarGraphBuilder;
import com.dao.mapc.AStarShortestPath;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.dto.GraphEdgeDTO;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.*;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.custom.dto.CustomTaskParserParam;
import com.dao.scene.custom.entity.TargetAction;
import com.dao.sysaction.SystemActionDispatcher;
import com.dao.task.dto.BuildPathActionParam;
import com.dao.task.dto.BuildPathParam;
import com.dao.task.dto.MapScopeParam;
import com.dao.task.entity.TaskBuildParam;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.estop.entity.EStop;
import com.dao.traffic.estop.entity.EStopType;
import com.dao.traffic.heat.HeatService;
import com.dao.traffic.lock.ResourceLockService;
import com.dao.util.*;
import jdk.nashorn.api.scripting.ScriptObjectMirror;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/06/30
 */

@Slf4j
@Service
public class TaskPathService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private HeatService heatService;

    @Autowired
    private ResourceLockService resourceLockService;

    @Autowired
    private SystemActionDispatcher systemActionDispatcher;

    @Autowired
    private DeviceAdapterDispatcher deviceAdapterDispatcher;

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private TaskBuildService taskBuildService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @LazyInjectOnce
    private TaskService taskService;

    @LazyInjectOnce
    private TaskLogService taskLogService;

    /**
     * 计算vehicle的路径
     *
     * @param matrixMap
     * @param scopeCode
     * @param sourceVertex
     * @param targetVertex
     * @param starShortestPath
     * @return
     */
    public AStarPathDTO getDrivePath(MatrixMap matrixMap, String scopeCode, String sourceVertex, String targetVertex,
                                     AStarShortestPath starShortestPath, String taskId, String vehicleCode, List<String> passPoints,
                                     VehicleInfo vehicleInfo, VehicleNoChangeDTO vehicleNoChangeDTO, boolean isBlockTarget, Integer agvCurrentDirection, List<TaskBuildParam> taskBuildParams) {

        if (!CollectionUtils.isEmpty(passPoints)) {
            passPoints.add(targetVertex);
            List<String> pathLocationIds = new ArrayList<>();
            List<Relation> relations = new ArrayList<>();
            for (String passPoint : passPoints) {
                AStarShortestPath starShortestPath1 = getEmptyAStarShortestPath(matrixMap, vehicleInfo, agvCurrentDirection, taskId, sourceVertex, targetVertex, scopeCode, vehicleNoChangeDTO, isBlockTarget, taskBuildParams);
                AStarPathDTO partPath = calculatePath(matrixMap, scopeCode, sourceVertex, passPoint, starShortestPath1, taskId, vehicleCode, vehicleInfo);
                if (null == partPath || CollectionUtils.isEmpty(partPath.getPathLocationIds())) {
                    pathLocationIds = null;
                    break;
                }
                if (CollectionUtils.isEmpty(pathLocationIds)) {
                    pathLocationIds.addAll(partPath.getPathLocationIds());
                    if (!CollectionUtils.isEmpty(partPath.getRelations())) {
                        relations.addAll(partPath.getRelations());
                    }
                } else {
                    partPath.getPathLocationIds().remove(0);
                    if (!CollectionUtils.isEmpty(partPath.getPathLocationIds())) {
                        pathLocationIds.addAll(partPath.getPathLocationIds());
                    }
                    if (!CollectionUtils.isEmpty(partPath.getRelations())) {
                        relations.addAll(partPath.getRelations());
                    }
                }
                sourceVertex = passPoint;
            }
            if (null != pathLocationIds) {
                return new AStarPathDTO(pathLocationIds, relations);
            } else {
                return null;
            }
        } else {
            return calculatePath(matrixMap, scopeCode, sourceVertex, targetVertex, starShortestPath, taskId, vehicleCode, vehicleInfo);
        }
    }

    private AStarPathDTO calculatePath(MatrixMap matrixMap, String scopeCode, String sourceVertex, String targetVertex, AStarShortestPath starShortestPath, String taskId, String vehicleCode, VehicleInfo vehicleInfo) {
        Integer siteId = matrixMap.getSiteId();
        if (sourceVertex == null || targetVertex == null) {
            rmsLogService.error(siteId, "任务[{}]起点或目标点为null!", taskId);
            return null;
        }
        rmsLogService.debug(siteId, "vehicle [{}] task [{}] find a path from [{}] to [{}],scopeCode[{}]", vehicleCode, taskId, sourceVertex, targetVertex, scopeCode);

        if (!(CollectionUtils.isEmpty(starShortestPath.getBlockPoints()) && CollectionUtils.isEmpty(starShortestPath.getBlockLines()))) {

            String blockPointsStr = JsonUtils.toJson(starShortestPath.getBlockPoints());
            if (blockPointsStr.length() > 20) {
                blockPointsStr = blockPointsStr.substring(0, 20) + "..." + "size:" + starShortestPath.getBlockPoints().size();
            }
            String blockLinesStr = JsonUtils.toJson(starShortestPath.getBlockLines());
            if (blockLinesStr.length() > 30) {
                blockLinesStr = blockLinesStr.substring(0, 30) + "..." + "size:" + starShortestPath.getBlockLines().size();
            }

            rmsLogService.debug(siteId, "计算任务路径有Block内容，任务[{}],小车[{}],blockPoints[{}],blockLines[{}]",
                    taskId,vehicleCode,blockPointsStr,blockLinesStr);
        }

        List<String> result = null;
        if (sourceVertex.equals(targetVertex)) {
            result = new ArrayList<>();
            result.add(targetVertex);
            return new AStarPathDTO(result, null);
        }
        AStarPathDTO aStarPathDTO = null;
        try {
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(matrixMap.getSiteId());
            SysCell currentCell = layout.getSysCellMap().get(sourceVertex);
            SysCell endCell = layout.getSysCellMap().get(targetVertex);
            Cell sourceCell = currentCell.getCellMap().get(matrixMap.getId());
            Cell targetCell = endCell.getCellMap().get(matrixMap.getId());

            aStarPathDTO = this.getPath(siteId, taskId, starShortestPath, sourceCell, targetCell, vehicleCode, vehicleInfo);
            if (aStarPathDTO != null) {
                if(!CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())){
                    List<String> locations = new ArrayList<>();
                    for(String cellId : aStarPathDTO.getPathLocationIds()){
                        Cell cell = matrixMap.getCellMap().get(cellId);
                        locations.add(cell.getLocationId());
                    }
                    aStarPathDTO.setPathLocationIds(locations);
                }
                rmsLogService.debug(siteId, "vehicle [{}] task [{}] from [{}] to [{}],scopeCode[{}],find a path [{}]", vehicleCode, taskId, sourceVertex, targetVertex, scopeCode, JsonUtils.toJson(aStarPathDTO.getPathLocationIds()));
            }

        } catch (Exception e) {
            rmsLogService.errorOnly(siteId, e, "met a error when calling the getPath method of org.jgrapht.alg.shortestpath.AStarShortestPath, param is first para sourceVertex :{} second para targetVertex :{}", sourceVertex, targetVertex);
            //throw new LatentTaskExecuteException(siteId, taskId, "wcs.taskException.pathCountError", e);
            Map<String, String> blockPoints =  starShortestPath.getBlockPoints();
            Map<String, String> blockLines = starShortestPath.getBlockLines();
            String blockPointsStr = JsonUtils.toJson(blockPoints.values());
            if (blockPointsStr.length() > 20) {
                blockPointsStr = blockPointsStr.substring(0, 20) + "..." + "size:" + blockPoints.size();
            }
            String blockLinesStr = JsonUtils.toJson(blockLines.values());
            if (blockLinesStr.length() > 30) {
                blockLinesStr = blockLinesStr.substring(0, 30) + "..." + "size:" + blockLines.size();
            }
            rmsLogService.debug(siteId, "未能获取路径,任务[{}],小车[{}]从 [{}] 到 [{}] 的路径,blockPoints[{}],blockLines[{}],异常[{}]", taskId,vehicleCode, sourceVertex, targetVertex, blockPointsStr,blockLinesStr, e.getMessage());

            long lastFailedTime = findPathFailedTimeMap.getOrDefault(siteId, 0L);
            boolean isTimeOk = System.currentTimeMillis() - lastFailedTime > 1000 * 60 * 10;
            if (isTimeOk)  { // 限制频繁打印
                Map<String, Line> lineDataMap = TaskPathService.getStringLineMap(starShortestPath);
                rmsLogService.trace(siteId, "未能获取小车[{}]从 [{}] 到 [{}] 的路径,lineDataMap[{}]", vehicleCode, sourceVertex, targetVertex, JsonUtils.toJson(lineDataMap));
            }
        }

        if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
            Map<String, String> blockLines = starShortestPath.getBlockLines();
            Map<String, String> blockPoints =  starShortestPath.getBlockPoints();
            String blockPointsStr = JsonUtils.toJson(blockPoints.values());
            if (blockPointsStr.length() > 20) {
                blockPointsStr = blockPointsStr.substring(0, 20) + "..." + "size:" + blockPoints.size();
            }
            String blockLinesStr = JsonUtils.toJson(blockLines.values());
            if (blockLinesStr.length() > 30) {
                blockLinesStr = blockLinesStr.substring(0, 30) + "..." + "size:" + blockLines.size();
            }
            rmsLogService.debug(siteId, "未能获取路径, 任务[{}],小车[{}]从 [{}] 到 [{}] 的路径，blockPoints[{}]，blockLines[{}]", taskId, vehicleCode, sourceVertex, targetVertex, blockPointsStr, blockLinesStr);

            long lastFailedTime = findPathFailedTimeMap.getOrDefault(siteId, 0L);
            boolean isTimeOk = System.currentTimeMillis() - lastFailedTime > 1000 * 60 * 2;
            if (isTimeOk) { // 限制频繁打印
                Map<String, Line> lineDataMap = getStringLineMap(starShortestPath);
                rmsLogService.debug(siteId, "未能获取小车[{}]从 [{}] 到 [{}] 的路径,blockLines[{}],blockPoints[{}],lineDataMap[{}]", vehicleCode, sourceVertex, targetVertex, JsonUtils.toJson(blockLines.values()), JsonUtils.toJson(blockPoints.values()), JsonUtils.toJson(lineDataMap));
                findPathFailedTimeMap.put(siteId, System.currentTimeMillis());
            }

            // 记录blockPoints和blockLines到任务路径里面
            Map<String,String> errData = new HashMap<>();
            errData.put("blockLines", JsonUtils.toJson(starShortestPath.getBlockLines()));
            errData.put("blockPoints", JsonUtils.toJson(starShortestPath.getBlockPoints()));
            String desc = "BlockPoints: " + JsonUtils.toJson(starShortestPath.getBlockPoints().values()) + ", BlockLines: " + JsonUtils.toJson(starShortestPath.getBlockLines().values());
            taskLogService.formatTaskLog(LogType.SYSTEM,taskId,vehicleCode, vehicleInfo.getVehicleType(),null,null,null,
                    siteId, TaskLogConstant.PATH_CALCAULATE_FAILED,TaskLogConstant.PATH_CALCAULATE_FAILED_NAME,errData, UserThreadLocalManager.getUserName(),desc,"",null, LogLevel.ERROR);
        }
        vehicleInfo.setPathCalculateTime(System.currentTimeMillis());
        return aStarPathDTO;
    }

    @NotNull
    public static Map<String, Line> getStringLineMap(AStarShortestPath starShortestPath) {
        GraphMap graphMap = starShortestPath.getGraphMap();
        Map<String, Line> lineDataMap = new HashMap<>();
        for (Point point: graphMap.getPointMap().values()) {
            for(Line line: point.getOutLines()) {
                if (lineDataMap.containsKey(line.getId())) {
                    continue;
                }
                Line tmpLine = new Line(line);
                Point source = new Point(tmpLine.getSource().getId(), tmpLine.getSource().getX(), tmpLine.getSource().getY());
                Point target = new Point(tmpLine.getTarget().getId(), tmpLine.getTarget().getX(), tmpLine.getTarget().getY());
                tmpLine.setSource(source);
                tmpLine.setTarget(target);
                lineDataMap.put(line.getId(), tmpLine);
            }
            for (Line line: point.getInLines()) {
                if (lineDataMap.containsKey(line.getId())) {
                    continue;
                }
                Line tmpLine = new Line(line);
                Point source = new Point(tmpLine.getSource().getId(), tmpLine.getSource().getX(), tmpLine.getSource().getY());
                Point target = new Point(tmpLine.getTarget().getId(), tmpLine.getTarget().getX(), tmpLine.getTarget().getY());
                tmpLine.setSource(source);
                tmpLine.setTarget(target);
                lineDataMap.put(line.getId(), tmpLine);
            }
        }
        return lineDataMap;
    }

    private static final Map<Integer, Long> findPathFailedTimeMap = new NullSafeConcurrentMap<>();

    /**
     * 获取从起点到目标点的路径
     *
     * @return
     */
    private AStarPathDTO getPath(Integer siteId, String taskId, AStarShortestPath starShortestPath, Cell startCell, Cell targetCell, String vehicleCode, VehicleInfo vehicleInfo) {
        if (starShortestPath == null) {
            //vehicleStatusService.goIntoVehicleStatusError(siteId, vehicleCode, taskId, "未能算出任务[" + taskId + "]路径");
        }

        int loadCount = 0;
        if (!CollectionUtils.isEmpty(vehicleInfo.getContainers())) {
            loadCount = (int) vehicleInfo.getContainers().stream()
                    .filter(container -> {
                        return !org.apache.commons.lang3.StringUtils.isEmpty(container.getLoadCode()) && !org.apache.commons.lang3.StringUtils.equals("0", container.getLoadCode());
                    }).count();
        }
        boolean isHeavy = loadCount > 0;

        assert starShortestPath != null;
        return starShortestPath.getPath(startCell, targetCell, null, isHeavy);
    }

    /**
     * 获取从起点到目标点的路径
     *
     * @return
     */
    private AStarPathDTO getPath(Integer siteId, AStarShortestPath starShortestPath, Cell startCell, Cell targetCell) {
        if (starShortestPath == null) {
            //vehicleStatusService.goIntoVehicleStatusError(siteId, vehicleCode, taskId, "未能算出任务[" + taskId + "]路径");
        }


        assert starShortestPath != null;
        return starShortestPath.getPath(startCell, targetCell, null);
    }

    /**
     * 创建用于计算空车路径的JGraph地图对象
     *
     * @param map
     * @return
     */
    public AStarShortestPath getAStarShortest(MatrixMap map, VehicleInfo vehicleInfo, Integer currentDirection, String scopeCode) {
//        long startTime = System.currentTimeMillis();
        Set<String> tempExcludeCells = new HashSet<>();
        Integer siteId = map.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        //TODO 不需要区分重算的时候才排除 if (isReCalculatePath) {
        //临时不可走点
        List<String> tempLockedCells = commonSiteMemory.getTemporaryLockCellsWhichNotLockedByVehicle(vehicleInfo);
        if (tempLockedCells != null) {
            tempExcludeCells.addAll(tempLockedCells);
        }
        //被其他小车锁定的目标点（不包含任务锁定）


        //获取急停区域影响的CellId
        if (vehicleInfo != null && !commonSiteMemory.getVehicleEStopFlag(vehicleInfo.getId())) {
            Map<String, EStop> eStopMap = commonSiteMemory.getEStopMap();
            if (null != eStopMap) {
                Iterator<Map.Entry<String, EStop>> iterator = eStopMap.entrySet().iterator();
                while (iterator.hasNext()) {
                    Map.Entry<String, EStop> entry = iterator.next();
                    if (null != entry) {
                        EStop eStop = entry.getValue();
                        if (null != eStop && eStop.isActivated() && map.getId().equals(eStop.getMapId()) && EStopType.Area.equals(eStop.getEstopType())) {
                            if (!CollectionUtils.isEmpty(eStop.getEStopLocationIds())) {
                                tempExcludeCells.addAll(eStop.getEStopLocationIds());
                            }
                        }
                    }
                }
            }
        }

        Map<String, String> blockPoints = new HashMap<>();
        if (!CollectionUtils.isEmpty(tempExcludeCells)) {
            for (String locationId : tempExcludeCells) {
                blockPoints.put(locationId, locationId);
            }
        }
        //TODO 不再使用电梯路径计算方法
        List<GraphEdgeDTO> graphEdgeS = new ArrayList<>(1);

//        log.info("空车graph参数准备,花费时间为：{}ms", System.currentTimeMillis() - startTime);

        Integer turnCoefficient = formTemplateService.getParamValue(siteId, "All", "turnCoefficient", 5000);

        Integer emptyHighwayCoefficient = formTemplateService.getParamValue(siteId, "All", "emptyHighwayCoefficient", 20);

        Double costBase = formTemplateService.getParamValue(siteId, "All", "costBase", 1.01);

        Integer maxStopCost = formTemplateService.getParamValue(siteId, "All", "maxStopCost", 100000000);

        Integer minStopCost = formTemplateService.getParamValue(siteId, "All", "minStopCost", 1500);

        Integer functionMultiplier = formTemplateService.getParamValue(siteId, "All", "functionMultiplier", 40000);

        Integer greenCost = formTemplateService.getParamValue(siteId, "All", "greenCost", 1);
        Integer blueCost = formTemplateService.getParamValue(siteId, "All", "blueCost", 3);
        Integer yellowCost = formTemplateService.getParamValue(siteId, "All", "yellowCost", 10);
        Integer redCost = formTemplateService.getParamValue(siteId, "All", "redCost", 100);
        Integer vehicleWidthOffset = formTemplateService.getParamValue(siteId, "All", "vehicleWidthOffset", 100);
        Integer startCost = formTemplateService.getParamValue(siteId, "All", "startTurnCost", 100);

        Integer checkBestPathCells = formTemplateService.getParamValue(siteId, "All", "checkBestPathCells", 5);
        Boolean isDynamicPathAlgorithm = formTemplateService.getParamValue(siteId, "All", "isDynamicPathAlgorithm", false);
        Boolean dynamicallyAdjustCosts = formTemplateService.getParamValue(siteId, "All", "dynamicallyAdjustCosts", false);
        Boolean newDynamicPath = formTemplateService.getParamValue(siteId, "All", "isNewDynamicPathEffect", false);
        Double coefficientOfEmptyVehicleInStorage = formTemplateService.getParamValue(siteId, "All", "coefficientOfEmptyVehicleInStorage", 1.0);
        Double coefficientOfHeavyVehicleInStorage = formTemplateService.getParamValue(siteId, "All", "coefficientOfHeavyVehicleInStorage", 1.0);

        BlockPathDTO blockPathDTO = resourceLockService.getBlockPaths(layout, map, scopeCode, vehicle, vehicleInfo, vehicleWidthOffset * 2, checkBestPathCells);
        Map<String, String> blockLines = null;
        if(blockPathDTO != null){
            blockLines = blockPathDTO.getBlockLines();
            if(!CollectionUtils.isEmpty(blockPathDTO.getBlockLocations())){
                for(String locationId : blockPathDTO.getBlockLocations()){
                    blockPoints.put(locationId,locationId);
                }
            }
        }

        Map<String, Double> vehiclesStopCellCosts = heatService.getVehiclesStopCellCosts(siteId, costBase, maxStopCost, functionMultiplier, minStopCost);
        AStarShortestPath starShortestPath = null;
        try {
            starShortestPath = new AStarGraphBuilder(greenCost, blueCost, yellowCost, redCost).getGraphMap(map, scopeCode,
                    emptyHighwayCoefficient, turnCoefficient, currentDirection, blockLines, blockPoints, vehiclesStopCellCosts, null);
        } catch (Exception e) {
            rmsLogService.apiError(null, e, "计算空车路径时发生异常:[{}]", Util.getExceptionInfo(e));
        }
        if (starShortestPath != null) {
//            String id = siteId + "_" + map.getId() + "_" + scopeCode;
//            starShortestPath.setTMap(CBSManager.tMapMap.getOrDefault(id, new TMap()));
            starShortestPath.setTMap(CBSManager.siteTimeInfluenceMap.computeIfAbsent(siteId, k -> new TMap()));
            starShortestPath.setDynamicPathCostModel(CBSManager.dynamicPathCostModelMap.computeIfAbsent(siteId, k -> new DynamicPathCostModel()));
            starShortestPath.setDynamicPathAlgorithm(isDynamicPathAlgorithm);
            starShortestPath.setDynamicallyAdjustCosts(dynamicallyAdjustCosts);
            starShortestPath.setNewDynamicPathEffect(newDynamicPath);
            starShortestPath.setStartTurnCost(startCost);
            starShortestPath.setCoefficientOfEmptyVehicleInStorage(coefficientOfEmptyVehicleInStorage);
            starShortestPath.setCoefficientOfHeavyVehicleInStorage(coefficientOfHeavyVehicleInStorage);
            starShortestPath.setMapStorageLocationIds(commonSiteMemory.getCellStorageMap().keySet());
        }
        return starShortestPath;
    }

    /**
     * 创建用于计算空车路径的JGraph地图对象
     *
     * @param map
     * @return
     */
    public AStarShortestPath getEmptyAStarShortestPath(MatrixMap map, VehicleInfo vehicleInfo, Integer currentDirection, String taskId, String startLocationId, String targetLocationId, String scopeCode,
                                                       VehicleNoChangeDTO vehicleNoChangeDTO, boolean isBlockTarget, List<TaskBuildParam> taskBuildParams) {
//        long startTime = System.currentTimeMillis();
        Set<String> tempExcludeCells = new HashSet<>();
        Integer siteId = map.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
        //TODO 不需要区分重算的时候才排除 if (isReCalculatePath) {
        //临时不可走点
        List<String> tempLockedCells = commonSiteMemory.getTemporaryLockCellsWhichNotLockedByVehicle(vehicleInfo);
        if (tempLockedCells != null) {
            tempExcludeCells.addAll(tempLockedCells);
        }
        //被其他小车锁定的目标点（不包含任务锁定）
        List<String> lockedTargetCells = targetLocationLockService.getTargetCellLockByVehicleExceptTheVehicle(siteId, vehicleInfo);
        if (lockedTargetCells != null && isBlockTarget) {
            tempExcludeCells.addAll(lockedTargetCells);
        }
        List<LockStoreCellValue> lockStoreCellValues = new ArrayList<>();
        lockStoreCellValues.addAll(commonSiteMemory.getLoadStorageLockMap().values());
        Boolean canRemoveTaskLoad = formTemplateService.getParamValue(siteId, "All", "canRemoveTaskLoad", true);
        if (!canRemoveTaskLoad) {
            lockStoreCellValues.addAll(commonSiteMemory.getTaskStorageLockMap().values());
        }
        if (!CollectionUtils.isEmpty(lockStoreCellValues)) {
            for(LockStoreCellValue lockStoreCellValue : lockStoreCellValues){
                if(ParamType.GROUND.toString().equals(lockStoreCellValue.getStorageType())){
                    String loadId = Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                    Load load = commonSiteMemory.getLoadById(loadId);
                    if(load != null && lockStoreCellValue.getLocationId() != null){
                        LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                        if(loadSpecification == null || loadSpecification.getEmptyVehicleRun() == null || !loadSpecification.getEmptyVehicleRun() || vehicleModel == null || vehicleModel.getSupportLoadModels() == null || !vehicleModel.getSupportLoadModels().contains(loadSpecification.getCode())){
                            tempExcludeCells.add(lockStoreCellValue.getLocationId());
                        }
                    }
                }

            }
        }

        //获取急停区域影响的CellId
        if (isBlockTarget) {
            if (!commonSiteMemory.getVehicleEStopFlag(vehicleInfo.getId())) {
                Map<String, EStop> eStopMap = commonSiteMemory.getEStopMap();
                if (null != eStopMap) {
                    Iterator<Map.Entry<String, EStop>> iterator = eStopMap.entrySet().iterator();
                    while (iterator.hasNext()) {
                        Map.Entry<String, EStop> entry = iterator.next();
                        if (null != entry) {
                            EStop eStop = entry.getValue();
                            if (null != eStop && eStop.isActivated() && map.getId().equals(eStop.getMapId()) && EStopType.Area.equals(eStop.getEstopType())) {
                                if (!CollectionUtils.isEmpty(eStop.getEStopLocationIds())) {
                                    tempExcludeCells.addAll(eStop.getEStopLocationIds());
                                }
                            }
                        }
                    }
                }
            }
        }

        Map<String, String> blockPoints = new HashMap<>();
        List<String> blockLocations = new ArrayList<>();
        if (!CollectionUtils.isEmpty(tempExcludeCells)) {
            for (String locationId : tempExcludeCells) {
                if (locationId.equals(targetLocationId) || locationId.equals(startLocationId)) {
                    continue;
                }
                blockPoints.put(locationId, locationId);
                blockLocations.add(locationId);
            }
        }

        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        if (null != vehicleTask && (vehicleTask.getExecuteMaxTry() - vehicleTask.getTriedTimes() <= 10)) {
            blockPoints = null;
            blockLocations = null;
        }
        //TODO 不再使用电梯路径计算方法
        List<GraphEdgeDTO> graphEdgeS = new ArrayList<>(1);

//        log.info("空车graph参数准备,花费时间为：{}ms", System.currentTimeMillis() - startTime);

        Integer turnCoefficient = formTemplateService.getParamValue(siteId, "All", "turnCoefficient", 5000);

        Integer emptyHighwayCoefficient = formTemplateService.getParamValue(siteId, "All", "emptyHighwayCoefficient", 20);

        Double costBase = formTemplateService.getParamValue(siteId, "All", "costBase", 1.01);

        Integer maxStopCost = formTemplateService.getParamValue(siteId, "All", "maxStopCost", 100000000);

        Integer minStopCost = formTemplateService.getParamValue(siteId, "All", "minStopCost", 1500);

        Integer functionMultiplier = formTemplateService.getParamValue(siteId, "All", "functionMultiplier", 40000);

        Integer greenCost = formTemplateService.getParamValue(siteId, "All", "greenCost", 1);
        Integer blueCost = formTemplateService.getParamValue(siteId, "All", "blueCost", 3);
        Integer yellowCost = formTemplateService.getParamValue(siteId, "All", "yellowCost", 10);
        Integer redCost = formTemplateService.getParamValue(siteId, "All", "redCost", 100);
        Integer startCost = formTemplateService.getParamValue(siteId, "All", "startTurnCost", 100);

        Integer vehicleWidthOffset = formTemplateService.getParamValue(siteId, "All", "vehicleWidthOffset", 100);
        Boolean isDynamicPathAlgorithm = formTemplateService.getParamValue(siteId, "All", "isDynamicPathAlgorithm", false);
        Boolean dynamicallyAdjustCosts = formTemplateService.getParamValue(siteId, "All", "dynamicallyAdjustCosts", false);
        Boolean newDynamicPath = formTemplateService.getParamValue(siteId, "All", "isNewDynamicPathEffect", false);
        Double coefficientOfEmptyVehicleInStorage = formTemplateService.getParamValue(siteId, "All", "coefficientOfEmptyVehicleInStorage", 1.0);
        Double coefficientOfHeavyVehicleInStorage = formTemplateService.getParamValue(siteId, "All", "coefficientOfHeavyVehicleInStorage", 1.0);

        if (!isBlockTarget) {
            blockPoints = null;
            blockLocations = null;
        }
        //todo 去除电梯点
//        List<Cell> cells = cellMap.values().stream().filter(cell -> (cell.getLogicId() == null || cell.getLogicId() == -1) && !cell.getId().equals(startCellId) && !cell.getId().equals(targetCellId)).collect(Collectors.toList());
//        if(!CollectionUtils.isEmpty(cells)){
//            if(blockPoints == null){
//                blockPoints = new HashMap<>();
//            }
//            if(blockLocations == null){
//                blockLocations = new ArrayList<>();
//            }
//            for (Cell cell : cells) {
//                String id = String.valueOf(cell.getId());
//                blockPoints.put(id, id);
//                blockLocations.add(cell.getLocationId());
//            }
//        }
        Map<String, Double> vehiclesStopCellCosts = heatService.getVehiclesStopCellCosts(siteId, costBase, maxStopCost, functionMultiplier, minStopCost);
        Integer checkBestPathCells = formTemplateService.getParamValue(siteId, "All", "checkBestPathCells", 5);
        BlockPathDTO blockPathDTO = resourceLockService.getBlockPaths(layout, map, scopeCode, vehicle, vehicleInfo, vehicleWidthOffset * 2, checkBestPathCells);
        Map<String, String> blockLines = null;
        if(blockPathDTO != null){
            blockLines = blockPathDTO.getBlockLines();
            if(!CollectionUtils.isEmpty(blockPathDTO.getBlockLocations())){
                if(blockLocations == null){
                    blockLocations = new ArrayList<>();
                }
                blockLocations.addAll(blockPathDTO.getBlockLocations());
            }
        }
        AStarShortestPath starShortestPath = null;
        //rmsLogService.debug(siteId,"任务计算路径是否去除block点[{}],当前block点{}!",isBlockTarget,Util.GSON.toJson(blockCells));
        if (taskId.equals(commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel()))) {
            if (taskBuildParams != null) {
                TaskBuildParam taskBuildParam = new TaskBuildParam();
                taskBuildParam.setStartLocation(startLocationId);
                taskBuildParam.setTargetLocation(targetLocationId);
                taskBuildParam.setBlockLocations(blockLocations);
                taskBuildParam.setVehiclesStopCellCosts(vehiclesStopCellCosts);
                if (blockLines != null) {
                    taskBuildParam.setBlockRelations(blockLines);
                }
                taskBuildParams.add(taskBuildParam);
            }
        }
        try {
            starShortestPath = new AStarGraphBuilder(greenCost, blueCost, yellowCost, redCost).getGraphMap(map, scopeCode,
                    emptyHighwayCoefficient, turnCoefficient, currentDirection, blockLines, blockPoints, vehiclesStopCellCosts, vehicleNoChangeDTO);
        } catch (Exception e) {
            rmsLogService.apiError(null, e, "计算空车路径时发生异常:[{}]", Util.getExceptionInfo(e));
        }
        if (starShortestPath != null) {
//            String id = siteId + "_" + map.getId() + "_" + scopeCode;
//            starShortestPath.setTMap(CBSManager.tMapMap.getOrDefault(id, new TMap()));
            starShortestPath.setTMap(CBSManager.siteTimeInfluenceMap.computeIfAbsent(siteId, k -> new TMap()));
            starShortestPath.setDynamicPathCostModel(CBSManager.dynamicPathCostModelMap.computeIfAbsent(siteId, k -> new DynamicPathCostModel()));
            starShortestPath.setDynamicPathAlgorithm(isDynamicPathAlgorithm);
            starShortestPath.setDynamicallyAdjustCosts(dynamicallyAdjustCosts);
            starShortestPath.setNewDynamicPathEffect(newDynamicPath);
            starShortestPath.setStartTurnCost(startCost);
            starShortestPath.setCoefficientOfEmptyVehicleInStorage(coefficientOfEmptyVehicleInStorage);
            starShortestPath.setCoefficientOfHeavyVehicleInStorage(coefficientOfHeavyVehicleInStorage);
            starShortestPath.setMapStorageLocationIds(commonSiteMemory.getCellStorageMap().keySet());
        }
        return starShortestPath;
    }

    /**
     * 创建用于计算重车路径的JGraph地图对象
     *
     * @param matrixMap
     * @return
     */
    public AStarShortestPath getHeavyAStarShortestPath(MatrixMap matrixMap, String scopeCode, String startLocationId, String targetLocationId, VehicleInfo vehicleInfo, Integer currentDirection,
                                                       String taskId, VehicleNoChangeDTO vehicleNoChangeDTO, boolean isBlockTarget, List<TaskBuildParam> taskBuildParams) {
        long startTime = System.currentTimeMillis();
        //TODO @ALEX 建议先不处理，rcs或者小车硬件那边可以处理，待讨论 Map<Integer, String> podUsedCellIds = podService.podUsedCells(map.getSiteId(), pod.getPodId());
//        log.info("查询不在存储区的pod,花费时间为：{}ms", System.currentTimeMillis() - startTime);
//        startTime = System.currentTimeMillis();
        String areaCode = matrixMap.getAreaCode();

        Integer siteId = matrixMap.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (taskId.contains("-")) {
            taskId = taskId.split("-")[0];
        }
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        List<String> loadUniqueIds = new ArrayList<>();
        if (vehicleTask != null && !CollectionUtils.isEmpty(vehicleTask.getLoads())) {
            loadUniqueIds = vehicleTask.getLoads().stream().map(loadId -> Util.createId(siteId, vehicleTask.getLoadType(), loadId)).collect(Collectors.toList());
        }
        //起始点如果是存储区，需要将这些点加回来
        Set<String> tempExcludeCells = new HashSet<>();
        List<String> storeCells = commonSiteMemory.getStorageMap().values().stream().map(Storage::getLocationId).collect(Collectors.toList());
        List<String> taskLockedStoreCellIds = new ArrayList<>();
        List<String> preferHeavyStoreCells = storeCells;
        List<LockStoreCellValue> lockStoreCellValues = new ArrayList<>();
        lockStoreCellValues.addAll(commonSiteMemory.getLoadStorageLockMap().values());
        lockStoreCellValues.addAll(commonSiteMemory.getTaskStorageLockMap().values());
        Boolean canRemoveTaskLoad = formTemplateService.getParamValue(siteId, "All", "canRemoveTaskLoad", true);
        if(!CollectionUtils.isEmpty(lockStoreCellValues)){
            for(LockStoreCellValue lockStoreCellValue : lockStoreCellValues){
                String locationId = lockStoreCellValue.getLocationId();
                if(locationId == null){
                    continue;
                }
                String loadId = Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                if (taskId.equals(lockStoreCellValue.getTaskId())) {
                    taskLockedStoreCellIds.add(loadId);
                } else if (lockStoreCellValue.getTaskId() == null && !loadUniqueIds.contains(loadId)) {
                    boolean flag = true;
                    if (!canRemoveTaskLoad) {
                        String loadTaskId = commonSiteMemory.getLoadLockMap().get(loadId);
                        if (loadTaskId != null) {
                            VehicleTask loadTask = commonSiteMemory.getTaskFromPipelineByTaskId(loadTaskId);
                            if (loadTask == null) {
                                loadTask = commonSiteMemory.getTaskFromExecute(loadTaskId);
                            }
                            if (loadTask != null) {
                                String vehicleUniqueId = Util.createId(siteId, loadTask.getVehicleModel(), loadTask.getCurrentVehicleCode());
                                VehicleInfo loadVehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                                if (loadVehicleInfo != null && locationId.equals(loadVehicleInfo.getCurrentLocationId())) {
                                    flag = false;
                                }
                            }
                        }
                    }
                    if (flag) {
                        preferHeavyStoreCells.remove(locationId);
                        tempExcludeCells.add(locationId);
                    }
                }
            }
        }


        if (null != matrixMap.getCellMap()) {

            if (null != vehicleNoChangeDTO && !taskLockedStoreCellIds.contains(vehicleNoChangeDTO.getCurrentLocationId())
                    && null != vehicleNoChangeDTO.getCurrentLocationId()) {
                boolean isNeedVehicleCurrent = true;
                if (storeCells.contains(vehicleNoChangeDTO.getCurrentLocationId()) && !taskLockedStoreCellIds.contains(startLocationId)) {
                    isNeedVehicleCurrent = false;
                }

                if (isNeedVehicleCurrent) {
                    taskLockedStoreCellIds.add(startLocationId);
                }
            }

        }
        rmsLogService.debug(siteId, "任务[{}]统计preferHeavyStoreCells耗时:{}", taskId, System.currentTimeMillis() - startTime);

        //目标点无论什么情况都要加回来
        if (!taskLockedStoreCellIds.contains(targetLocationId) && null != targetLocationId) {
            taskLockedStoreCellIds.add(targetLocationId);
        }

        if (!taskLockedStoreCellIds.contains(startLocationId) && null != startLocationId) {
            taskLockedStoreCellIds.add(startLocationId);
        }


        //临时不可走点
        List<String> tempLockedCells = commonSiteMemory.getTemporaryLockCellsWhichNotLockedByVehicle(vehicleInfo);
        if (tempLockedCells != null) {
            tempExcludeCells.addAll(tempLockedCells);
        }
        //被其他小车锁定的目标点（不包含任务锁定）  理论上小车不会在过道上休息，暂时不加
        List<String> lockedTargetCells = targetLocationLockService.getTargetCellLockByVehicleExceptTheVehicle(siteId, vehicleInfo);
        if (lockedTargetCells != null && isBlockTarget) {
            tempExcludeCells.addAll(lockedTargetCells);
        }

        //获取急停区域影响的CellId
        startTime = System.currentTimeMillis();
        if (isBlockTarget) {
            if (null != commonSiteMemory && !commonSiteMemory.getVehicleEStopFlag(vehicleInfo.getId())) {
                Map<String, EStop> eStopMap = commonSiteMemory.getEStopMap();
                if (null != eStopMap) {
                    Iterator<Map.Entry<String, EStop>> iterator = eStopMap.entrySet().iterator();
                    while (iterator.hasNext()) {
                        Map.Entry<String, EStop> entry = iterator.next();
                        if (null != entry) {
                            EStop eStop = entry.getValue();
                            if (null != eStop && eStop.isActivated() && matrixMap.getId().equals(eStop.getMapId()) && EStopType.Area.equals(eStop.getEstopType())) {
                                if (!CollectionUtils.isEmpty(eStop.getEStopLocationIds())) {
                                    tempExcludeCells.addAll(eStop.getEStopLocationIds());
                                    preferHeavyStoreCells.removeAll(eStop.getEStopLocationIds());
                                }
                            }
                        }
                    }
                }
            }
        }
        rmsLogService.debug(siteId, "任务[{}]统计急停区耗时:{}", taskId, System.currentTimeMillis() - startTime);

        Map<String, String> blockPoints = new HashMap<>();
        if (!CollectionUtils.isEmpty(tempExcludeCells)) {
            //TODO 临时不可走点 和podLockedStoreCellIds 哪个优先级高？临时低的话，车可以在临时点周围等待
            for (String locationId : tempExcludeCells) {
                if(locationId.equals(startLocationId) || locationId.equals(targetLocationId)){
                    continue;
                }
                blockPoints.put(locationId, locationId);
            }
        }
        //List<WorkStation> workStationList = LatentMatrixMapUtil.getWorkStationByLogicId(startLogicId, endLogicId, matrixMap);
//        if (!CollectionUtils.isEmpty(workStationList)) {
//            //VehicleTask vehicleTask = vehicleTaskRepository.findByTaskId(taskId);
//            VehicleTask vehicleTask = latentSiteMemory.getTaskFromExecute(taskId);
////            Map<Integer, Cell> workStationCellMap = new HashMap<>();
//
////            if (null != vehicleNoChangeDTO && null != vehicleNoChangeDTO.getNextCellId()) {
////                Integer nextCellId = vehicleNoChangeDTO.getNextCellId();
//////                if (workStationCellMap.containsKey(nextCellId) && workStationCellMap.containsKey(vehicleRealTimeDTO.getCurrentCellId())) {
//////                } else {
//////
//////                }
////                latentSiteMemory.removeFormVehicleNextCellNoChange(vehicleCode);
////            }
//            //去除其它工作站的停止点和扫描点
//            for (WorkStation workStation : workStationList) {
//                if (workStation.getStopLocationId().equals(vehicleTask.getWorkStationStopCellId())) {
//                    continue;
//                }
//                Cell stopCell = cellMap.get(String.valueOf(workStation.getStopLocationId()));
//                Cell scanCell = cellMap.get(String.valueOf(workStation.getScanCellId()));
//                blockCells.add(stopCell);
//                blockCells.add(scanCell);
//            }
//        }

//        log.info("重车graph参数准备,花费时间为：{}ms", System.currentTimeMillis() - startTime);


//        RedisTaskDTO redisTaskDTO = taskManager.getExecuteTaskByTask(matrixMap.getSiteId(), taskId);
        if (null != vehicleTask && (vehicleTask.getExecuteMaxTry() - vehicleTask.getTriedTimes() <= 10)) {
            blockPoints = null;
            vehicleNoChangeDTO = null;
        }

        //TODO 不再使用电梯路径计算方法

        Integer turnCoefficient = formTemplateService.getParamValue(siteId, "All", "turnCoefficient", 5000);

        Double costBase = formTemplateService.getParamValue(siteId, "All", "costBase", 1.01);

        Integer maxStopCost = formTemplateService.getParamValue(siteId, "All", "maxStopCost", 10000000);

        Integer minStopCost = formTemplateService.getParamValue(siteId, "All", "minStopCost", 1500);

        Integer functionMultiplier = formTemplateService.getParamValue(siteId, "All", "functionMultiplier", 40000);

        Integer greenCost = formTemplateService.getParamValue(siteId, "All", "greenCost", 1);
        Integer blueCost = formTemplateService.getParamValue(siteId, "All", "blueCost", 3);
        Integer yellowCost = formTemplateService.getParamValue(siteId, "All", "yellowCost", 10);
        Integer redCost = formTemplateService.getParamValue(siteId, "All", "redCost", 100);
        Integer startCost = formTemplateService.getParamValue(siteId, "All", "startTurnCost", 100);

        Boolean isHeavyBlockStoreCell = formTemplateService.getParamValue(siteId, "All", "isHeavyBlockStoreCell", true);
        Integer heavyStoreCellCost = formTemplateService.getParamValue(siteId, "All", "heavyStoreCellCost", 100);
        Boolean isDynamicPathAlgorithm = formTemplateService.getParamValue(siteId, "All", "isDynamicPathAlgorithm", false);
        Boolean dynamicallyAdjustCosts = formTemplateService.getParamValue(siteId, "All", "dynamicallyAdjustCosts", false);
        Boolean newDynamicPath = formTemplateService.getParamValue(siteId, "All", "isNewDynamicPathEffect", false);
        Double coefficientOfEmptyVehicleInStorage = formTemplateService.getParamValue(siteId, "All", "coefficientOfEmptyVehicleInStorage", 1.0);
        Double coefficientOfHeavyVehicleInStorage = formTemplateService.getParamValue(siteId, "All", "coefficientOfHeavyVehicleInStorage", 1.0);

        rmsLogService.debug(siteId, "任务[{}]准备地图数据耗时:{}", taskId, System.currentTimeMillis() - startTime);
        /*if (!isHeavyBlockStoreCell) {
            startTime = System.currentTimeMillis();
            addStoreGroupBlock(blockCells, startCellId, targetId, siteId, cellMap);
            wcsLogService.debug(siteId,"任务[{}]准备去除禁止行走点耗时:{}",taskId,System.currentTimeMillis()-startTime);
        }*/


        if (!isBlockTarget) {
            blockPoints = null;
        }

        if(isHeavyBlockStoreCell){
            for(Storage storage : commonSiteMemory.getStorageMap().values()){
                if(ParamType.GROUND.toString().equals(storage.getStorageType())){
                    LockStoreCellValue lockStoreCellValue = commonSiteMemory.getTaskStorageLockMap().get(storage.getId());
                    if(lockStoreCellValue == null || !lockStoreCellValue.getTaskId().equals(taskId)){
                        String locationId = storage.getLocationId();
                        if(!startLocationId.equals(locationId) && !targetLocationId.equals(locationId)){
                            if(blockPoints == null){
                                blockPoints = new HashMap<>();
                            }
                            blockPoints.put(storage.getLocationId(),storage.getLocationId());
                        }
                    }
                }
            }
        }
        //去除电梯点
//        List<Cell> cells = cellMap.values().stream().filter(cell -> (cell.getLogicId() == null || cell.getLogicId() == -1) && !cell.getId().equals(startCellId) && !cell.getId().equals(targetId)).collect(Collectors.toList());
//        if(!CollectionUtils.isEmpty(cells)){
//            if(blockPoints == null){
//                blockPoints = new HashMap<>();
//            }
//            for (Cell cell : cells) {
//                String id = String.valueOf(cell.getId());
//                blockPoints.put(id, id);
//            }
//        }
        startTime = System.currentTimeMillis();
        Map<String, Double> vehiclesStopCellCosts = heatService.getVehiclesStopCellCosts(siteId, costBase, maxStopCost, functionMultiplier, minStopCost);
        rmsLogService.debug(siteId, "任务[{}]热度统计耗时:{}", taskId, System.currentTimeMillis() - startTime);
        startTime = System.currentTimeMillis();
        if (taskId.equals(commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel())) && !CollectionUtils.isEmpty(blockPoints)) {
            if (taskBuildParams != null) {
                TaskBuildParam taskBuildParam = new TaskBuildParam();
                taskBuildParam.setStartLocation(startLocationId);
                taskBuildParam.setBlockLocations(new ArrayList<>(blockPoints.values()));
                taskBuildParam.setVehiclesStopCellCosts(vehiclesStopCellCosts);
                taskBuildParams.add(taskBuildParam);
            }
        }
        List<GraphEdgeDTO> graphEdgeDTOS = new ArrayList<>(1);
        //rmsLogService.debug(siteId,"任务计算路径是否去除block点[{}],当前block点{}!",isBlockTarget,Util.GSON.toJson(blockCells));
        AStarShortestPath aStarShortestPath = new AStarGraphBuilder(greenCost, blueCost, yellowCost, redCost, isHeavyBlockStoreCell, heavyStoreCellCost, preferHeavyStoreCells).getGraphMap(matrixMap, scopeCode, 1, turnCoefficient, currentDirection, null, blockPoints, vehiclesStopCellCosts, vehicleNoChangeDTO);
        rmsLogService.debug(siteId, "任务[{}]获取graph耗时:{}", taskId, System.currentTimeMillis() - startTime);
        if (aStarShortestPath != null) {
//            String id = siteId + "_" + matrixMap.getId() + "_" + scopeCode;
//            aStarShortestPath.setTMap(CBSManager.tMapMap.getOrDefault(id, new TMap()));
            aStarShortestPath.setTMap(CBSManager.siteTimeInfluenceMap.computeIfAbsent(siteId, k -> new TMap()));
            aStarShortestPath.setDynamicPathCostModel(CBSManager.dynamicPathCostModelMap.computeIfAbsent(siteId, k -> new DynamicPathCostModel()));
            aStarShortestPath.setDynamicPathAlgorithm(isDynamicPathAlgorithm);
            aStarShortestPath.setDynamicallyAdjustCosts(dynamicallyAdjustCosts);
            aStarShortestPath.setNewDynamicPathEffect(newDynamicPath);
            aStarShortestPath.setStartTurnCost(startCost);
            aStarShortestPath.setCoefficientOfEmptyVehicleInStorage(coefficientOfEmptyVehicleInStorage);
            aStarShortestPath.setCoefficientOfHeavyVehicleInStorage(coefficientOfHeavyVehicleInStorage);
            aStarShortestPath.setMapStorageLocationIds(commonSiteMemory.getCellStorageMap().keySet());
        }
        return aStarShortestPath;

    }


    public PathActionTask buildPathWithActions(PathActionTask pathActionTask, OrderNode lastNode, OrderEdge lastEdge, Map<String, Object> params, MatrixMap matrixMap, MatrixMap targetMatrixMap, AStarPathDTO aStarPathDTO, Boolean isTurnWith, Boolean isForward, Integer targetAngle, Integer vehicleSpeed, Integer vehicleCurrentDirection, Integer vehicleNDirection, String vehicleCode, String vehicleType, String mapScope, String targetScopeCode, TargetAction targetAction, Elevator elevator) {

        if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
            rmsLogService.debug(matrixMap.getSiteId(), "路径计算结果为空，需尝试重新计算");
            return pathActionTask;
        }
        pathActionTask.setStartAreaCode(matrixMap.getAreaCode());
        pathActionTask.setTargetAreaCode(targetMatrixMap.getAreaCode());
        List<String> pathLocationIds = aStarPathDTO.getPathLocationIds();
        List<Relation> relations = aStarPathDTO.getRelations();
        int pathSize = pathLocationIds.size();
        if (pathSize > 1) {
            if (null != relations && relations.size() != pathSize - 1) {
                rmsLogService.debug(matrixMap.getSiteId(), "路径计算结果点位和线路关系不匹配，需尝试重新计算.");
                return pathActionTask;
            }
        } else {
            if (null != relations && relations.size() > 0) {
                rmsLogService.debug(matrixMap.getSiteId(), "路径计算结果点位和线路关系不匹配，需尝试重新计算.");
                return pathActionTask;
            }
        }

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(matrixMap.getSiteId());
        VehicleType type = commonSiteMemory.getVehicleType(vehicleType);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode, pathActionTask.getVehicleModel());
        if (vehicleInfo == null) {
            return pathActionTask;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
        //获取当前的实际尺寸
        String podId = null;
        String podAngle = null;


        //小车当前车头方向
        Integer vehicleCurrentAngle = vehicleCurrentDirection;

        Integer vehicleCurrentNAngle = vehicleNDirection;

        //速度查询


        //地图信息处理
        String pathStartAreaCode = matrixMap.getAreaCode();
        String pathEndAreaCode = null;
        if (targetMatrixMap != null) {
            pathEndAreaCode = targetMatrixMap.getAreaCode();
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());

        List<MapCharger> mapChargerList = MatrixMapUtil.getChargerListByLogicId(pathStartAreaCode, pathEndAreaCode, layout);
        Map<String, Station> commonFunctionLocations = MatrixMapUtil.getAllStations(layout);
        List<Tunnel> tunnels = MatrixMapUtil.getTunnelByStartAndEnd(matrixMap,targetMatrixMap,mapScope,targetScopeCode);
        List<String> stopLocationIds = new ArrayList<>();
        List<String> bufferLocationIds = new ArrayList<>();

        List<String> waitLocationIds = MatrixMapUtil.getWaitCellByLogicId(matrixMap, targetMatrixMap, mapScope, targetScopeCode);
        List<String> followLocationIds = MatrixMapUtil.getFollowCellByLogicId(matrixMap, targetMatrixMap, mapScope, targetScopeCode);

        //处理工作站点位
        Station outStation = null;
        Station arriveStation = null;
        if (!CollectionUtils.isEmpty(commonFunctionLocations)) {
            for (Map.Entry<String, Station> stationEntry : commonFunctionLocations.entrySet()) {
                Station workStation = stationEntry.getValue();
                String stopLocationId = workStation.getStopLocationId();
                stopLocationIds.add(stopLocationId);
                waitLocationIds.add(stopLocationId);
                if (stopLocationId.equals(pathLocationIds.get(pathLocationIds.size() - 1))) {
                    arriveStation = workStation;
                }
                if (pathLocationIds.size() > 1 && stopLocationId.equals(pathLocationIds.get(0))) {
                    outStation = workStation;
                }
            }
        }

        //不纠偏直行点
        List<String> directGoCellList = new ArrayList<>(waitLocationIds);

        //充电桩点位处理,将所有充电点添加到等待点
        waitLocationIds.addAll(MatrixMapUtil.getChargerCellId(mapChargerList));

        // 是否需要拼接电梯路径协议,路径点中包含电梯点,及表示使用该电梯
        List<OrderNode> orderNodes = new ArrayList<>();
        List<OrderEdge> orderEdges = new ArrayList<>();


        pathActionTask.setOrderNodes(orderNodes);
        pathActionTask.setOrderEdges(orderEdges);

        Cell cell = null;
        String locationId = null;
        if (isForward == null) {
            isForward = true;
        }
        if (isTurnWith == null) {
            isTurnWith = false;
        }
        SysCell lastSysCell = null;
        SysCell sysCell = null;
        SysCell nextSysCell = null;

        //多格时对路径上的所有点位进行循环处理
        String tunnelLockCell = null;
        String tunnelCode = null;
        Integer tunnelMaxSize = null;

        String lastLocationId = null;
        Cell lastCell = null;
        Relation lastRelation = null;

        String nextLocationId;
        Cell nextCell = null;
        Integer cellRelationAngle = null;
        Relation cellRelation = null;
        Integer cellDistance = null;
        String currentAreaCode = null;
        ScopeInfo scope = null;
        Programming programming = null;
        NoStopCell noStopCell = null;
        String mapId = null;
        OrderNode lastOrderNode = lastNode;
        OrderEdge lastOrderEdge = lastEdge;
        for (int index = 0; index < pathSize; index++) {
            locationId = pathLocationIds.get(index);
            sysCell = layout.getSysCellMap().get(locationId);

            cell = sysCell.getCellMap().get(targetMatrixMap.getId());
            mapId = targetMatrixMap.getId();
            if (cell == null) {
                cell = sysCell.getCellMap().get(matrixMap.getId());
                mapId = matrixMap.getId();
            }

            if (index > 0) {
                lastLocationId = pathLocationIds.get(index - 1);
                lastSysCell = layout.getSysCellMap().get(lastLocationId);

                lastCell = lastSysCell.getCellMap().get(targetMatrixMap.getId());
                if (lastCell == null) {
                    lastCell = lastSysCell.getCellMap().get(matrixMap.getId());
                }
                lastRelation = relations.get(index - 1);
                vehicleCurrentAngle = lastRelation.getAngle();
                lastOrderNode = orderNodes.get(index - 1);
                lastOrderEdge = orderEdges.get(index - 1);
            }
            if (index < pathSize - 1) {
                nextLocationId = pathLocationIds.get(index + 1);
                nextSysCell = layout.getSysCellMap().get(nextLocationId);
                nextCell = nextSysCell.getCellMap().get(targetMatrixMap.getId());
                if (nextCell == null) {
                    nextCell = nextSysCell.getCellMap().get(matrixMap.getId());
                }

                cellRelation = relations.get(index);
                cellRelationAngle = cellRelation.getSourceAngle();
                cellDistance = cellRelation.getDistance();
            } else {
                cellRelationAngle = vehicleCurrentAngle;
                cellDistance = null;
                nextLocationId = null;
                nextCell = null;
                cellRelation = null;
            }



            if (cell.getAreaCode() != null && !cell.getAreaCode().equals(currentAreaCode)) {
                if (!cell.getAreaCode().equals(ParamType.ELEVATOR.toString())) {
                    currentAreaCode = cell.getAreaCode();
                } else if (nextCell != null) {
                    currentAreaCode = nextCell.getAreaCode();
                } else if (lastCell != null) {
                    currentAreaCode = lastCell.getAreaCode();
                }
                if (currentAreaCode != null && !currentAreaCode.equals(ParamType.ELEVATOR.toString())) {
                    if (currentAreaCode.equals(pathStartAreaCode)) {
                        scope = matrixMap.getRouteMap().get(mapScope);
                    } else {
                        scope = targetMatrixMap.getRouteMap().get(targetScopeCode);
                    }
                    programming = null;
                    if (scope.getPrograming() != null) {
                        programming = Util.GSON.fromJson(Util.GSON.toJson(scope.getPrograming()), Programming.class);
                    }
                    noStopCell = scope.getNonStopCell();
                }
            }

            if (currentAreaCode == null) {
                if (lastNode != null) {
                    currentAreaCode = lastNode.getAreaCode();
                }
                if (currentAreaCode == null && vehicleInfo != null) {
                    currentAreaCode = vehicleInfo.getAreaCode();
                }
            }

            //scope = matrixMap.getLogicAreaList().get(cell.getLogicId()).getRouteMap().get(mapScope)

            if (pathLocationIds.indexOf(tunnelLockCell) > index) {
                tunnelLockCell = null;
            }

            OrderNode orderNode = new OrderNode();
            NodePosition nodePosition = new NodePosition();
            nodePosition.setLocationId(cell.getLocationId());
            nodePosition.setNaviId(cell.getNaviId());
            nodePosition.setMapId(matrixMap.getId());
            nodePosition.setX(Float.valueOf(cell.getX()));
            nodePosition.setY(Float.valueOf(cell.getY()));
            nodePosition.setNX(Float.valueOf(cell.getNx()));
            nodePosition.setNY(Float.valueOf(cell.getNy()));
            nodePosition.setTheta(Float.valueOf(vehicleCurrentAngle));
            orderNode.setNodePosition(nodePosition);
            orderNodes.add(orderNode);
            orderNode.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
            orderNode.setNodeId(cell.getNaviId());
            orderNode.setSequenceId(index);
            orderNode.setAreaCode(currentAreaCode);
            orderNode.setMapId(mapId);
            orderNode.setScopeCode(scope.getCode());
            if(lastRelation != null){
                boolean isBackUp = !lastOrderEdge.getIsForward();
                int angle = (int)CoordinateTransformUtil.getLineAngle(lastRelation,lastOrderNode.getNodePosition(),orderNode.getNodePosition(),true,isBackUp);
                orderNode.setAngle(angle);
            }else{
                orderNode.setAngle(vehicleCurrentAngle);
            }
            if(cellRelation != null){
                NodePosition nextNodePosition = new NodePosition();
                nextNodePosition.setLocationId(nextCell.getLocationId());
                nextNodePosition.setNaviId(nextCell.getNaviId());
                nextNodePosition.setMapId(matrixMap.getId());
                nextNodePosition.setX(Float.valueOf(nextCell.getX()));
                nextNodePosition.setY(Float.valueOf(nextCell.getY()));
                nextNodePosition.setNX(Float.valueOf(nextCell.getNx()));
                nextNodePosition.setNY(Float.valueOf(nextCell.getNy()));
                boolean isBackUp = Util.getMapAdditional(cellRelation.getAdditional(),"isBackUp",false);
                int angle = (int)CoordinateTransformUtil.getLineAngle(cellRelation,orderNode.getNodePosition(),nextNodePosition,false,isBackUp);
                orderNode.setTargetAngle(angle);
            }else{
                orderNode.setTargetAngle(orderNode.getAngle());
            }
            orderNode.setNAngle(vehicleCurrentNAngle);
            orderNode.setTargetNAngle(cellRelationAngle);
            orderNode.setTaskId(pathActionTask.getTaskId());
            orderNode.setTaskActionCode(pathActionTask.getCustomCode());
            orderNode.setFinalAngle(targetAngle);
            if (isTurnWith != null) {
                orderNode.setIsTurnWith(isTurnWith);
            }

            if(!CollectionUtils.isEmpty(tunnels)){
                for(Tunnel tunnel : tunnels){
                    List<String> locationIds = tunnel.getLocationIds();
                    if(lastCell != null && locationIds.contains(lastCell.getLocationId()) && !locationIds.contains(cell.getLocationId())){
                        //出通道的点上加不可重算
                        if(VehicleTaskType.RUN_TO_REST.toString().equals(pathActionTask.getTaskType())){
                            orderNode.addEventAction(ActionType.NoReExecute.toString(),Arrays.asList());
                            orderNode.addEventAction(ActionType.NoParking.toString(), new ArrayList<>(1));
                        }
                    }
                    if(locationIds.contains(cell.getLocationId())){
                        orderNode.addEventAction(ActionType.NoReExecute.toString(),Arrays.asList());
                        if(nextCell != null && locationIds.contains(nextCell.getLocationId())){
                            Map<String, Relation> giveWayRelationMap = tunnel.getGiveWayRelationMap();
                            if(giveWayRelationMap != null){
                                List<String> giveWayCells = pathLocationIds.stream().filter(giveWayRelationMap::containsKey).collect(Collectors.toList());
                                for(String giveWayLocation : giveWayCells){
                                    int giveWayCellIndex = pathLocationIds.indexOf(giveWayLocation);

                                    if(giveWayCellIndex >= index){
                                        if(giveWayCellIndex + 1 < pathSize){
                                            Relation relation = giveWayRelationMap.get(giveWayLocation);
                                            if(relation != null && cellRelation.getSource().equals(relation.getSource()) && cellRelation.getTarget().equals(relation.getTarget())){
                                                //当前方向是需要避让的
                                                //todo 暂不判定避让方向
                                                //if(tunnelCode == null || tunnelCode.equals(tunnel.getCode())){
                                                    tunnelLockCell = giveWayLocation;
                                                    tunnelCode = tunnel.getCode();
                                                    tunnelMaxSize = tunnel.getMaxSize();
                                                    break;
                                                //}
                                            }
                                        }
                                    }
                                }
                            }else{
                                if(tunnelCode == null || !tunnelCode.equals(tunnel.getCode())){
                                    tunnelCode = tunnel.getCode();
                                    tunnelMaxSize = tunnel.getMaxSize();
                                }
                            }
                            //if()
                        }
                        if(tunnelCode != null){
                            VehicleAction vehicleAction = new VehicleAction();
                            vehicleAction.setActionType(ActionType.Tunnel.toString());
                            vehicleAction.setActionId(tunnelCode);
                            orderNode.getCellEventAction().put(ActionType.Tunnel.toString(),vehicleAction);
                            if(tunnelMaxSize != null){
                                VehicleAction maxSize = new VehicleAction();
                                maxSize.setActionType(ActionType.TunnelMaxSize.toString());
                                maxSize.setActionId(String.valueOf(tunnelMaxSize));
                                orderNode.getCellEventAction().put(ActionType.TunnelMaxSize.toString(),maxSize);
                            }
                            if(tunnelLockCell != null && tunnelLockCell.equals(locationId)){
                                Map<String,String> giveWayCellMap = tunnel.getGiveWayLocationMap();
                                if(!CollectionUtils.isEmpty(giveWayCellMap)) {

                                    String branchLocationId = giveWayCellMap.get(tunnelLockCell);
                                    if(layout.getSysCellMap().containsKey(branchLocationId)){
                                        VehicleAction giveWay = new VehicleAction();
                                        giveWay.setActionType(ActionType.GiveWay.toString());
                                        giveWay.setActionId(branchLocationId);
                                        orderNode.getCellEventAction().put(ActionType.GiveWay.toString(),giveWay);
                                    }
                                }
                            }else if(tunnel.getGiveWayRelationMap() == null){
                                Map<String,String> giveWayCellMap = tunnel.getGiveWayLocationMap();
                                if(!CollectionUtils.isEmpty(giveWayCellMap) && giveWayCellMap.containsKey(cell.getLocationId())) {
                                    String branchLocationId = giveWayCellMap.get(cell.getLocationId());
                                    if(layout.getSysCellMap().containsKey(branchLocationId)){
                                        VehicleAction giveWay = new VehicleAction();
                                        giveWay.setActionType(ActionType.GiveWay.toString());
                                        giveWay.setActionId(branchLocationId);
                                        orderNode.getCellEventAction().put(ActionType.GiveWay.toString(),giveWay);
                                    }
                                }
                            }
                        }
                    }

                }


            }


            //判断等待点事件
            if (waitLocationIds.contains(locationId)) {
                orderNode.addEventAction(ActionType.NoReExecute.toString(), Arrays.asList());
            }

            //处理直行事件,默认为直行,可为跟车直行或不纠偏直行
            OrderEdge orderEdge = null;
            if (cellDistance != null) {
                orderEdge = new OrderEdge();
                orderEdge.setRelation(cellRelation);
                orderEdge.setTaskId(pathActionTask.getTaskId());
                orderEdge.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
                orderEdge.setEdgeId(cell.getNaviId());
                orderEdge.setSequenceId(index);
                orderEdge.setDirection(String.valueOf(cellRelationAngle));
                orderEdge.setStartNodeId(cell.getNaviId());
                orderEdge.setEndNodeId(nextCell.getNaviId());
                if (vehicleSpeed != null) {
                    orderEdge.setMaxSpeed(Float.valueOf(vehicleSpeed));
                }
                orderEdge.setDistance(cellDistance);
                if (followLocationIds.contains(locationId)) {
                    orderEdge.setIsFollow(true);
                }
                if (directGoCellList.contains(locationId)) {
                    orderEdge.setIsGoDirect(true);
                }
                if (isForward != null) {
                    orderEdge.setIsForward(isForward);
                }
                //orderEdge.addAction(ActionType.Go.toString(),goModel.getActionCode(),getActionParams(goModel,paramValue,paramType),Arrays.asList(LockLevel.BODY),goModel.getVehicleAction().getBlockingType());
                orderEdges.add(orderEdge);
            }

            //查看是否是不可逗留
            boolean noStop = false;
            if (noStopCell != null) {
                if (!CollectionUtils.isEmpty(noStopCell.getNonStopLocations()) && noStopCell.getNonStopLocations().contains(cell.getLocationId())) {
                    noStop = true;
                }
                if (!CollectionUtils.isEmpty(noStopCell.getNonStopRelations()) && nextLocationId != null && noStopCell.getNonStopRelations().contains(cellRelation.getRelationId())) {
                    noStop = true;
                }
            }
            if (noStop) {
                orderNode.addEventAction(ActionType.NoParking.toString(), new ArrayList<>(1));
            }
            Integer noParkingCount = null;

            if (cell.getAdditional() != null && cell.getAdditional().get(Constant.dao) != null) {
                Map<String, Object> dao = Util.GSON.fromJson(Util.GSON.toJson(cell.getAdditional().get(Constant.dao)), new TypeToken<Map<String, Object>>() {
                }.getType());
                Object o = dao.get(Constant.noParking);
                if (o != null) {
                    noParkingCount = Integer.parseInt(String.valueOf(o));
                }
            }
            if (noParkingCount == null && cellRelation != null && cellRelation.getAdditional() != null && cellRelation.getAdditional().get(Constant.dao) != null) {
                Map<String, Object> dao = Util.GSON.fromJson(Util.GSON.toJson(cellRelation.getAdditional().get(Constant.dao)), new TypeToken<Map<String, Object>>() {
                }.getType());
                Object o = dao.get(Constant.noParking);
                if (o != null) {
                    noParkingCount = Integer.parseInt(String.valueOf(o));
                }
            }
            if (noParkingCount != null && noParkingCount > 0 && index > 0) {
                for (int j = 1; j <= noParkingCount; j++) {
                    if (orderNodes.size() - 1 >= j) {
                        OrderNode noParkingNode = orderNodes.get(orderNodes.size() - 1 - j);
                        if (noParkingNode.getCellEventAction() == null || !noParkingNode.getCellEventAction().containsKey(ActionType.NoParking.toString())) {
                            noParkingNode.addEventAction(ActionType.NoParking.toString(), new ArrayList<>(1));
                        }
                    }
                }
            }
            /*if (nonStopCellIds.containsKey(locationId) && nextCellId != null && nonStopCellIds.get(locationId).getCellIds().contains(nextCellId)) {
                orderNode.addEventAction(ActionType.NoParking.toString(), new ArrayList<>(1));
            }*/

            //下一个点是通用工作站的点，当前点不可逗留
            /*if (commonFunctionLocations.containsKey(nextCellId)) {
                orderNode.addEventAction(ActionType.NoParking.toString(), new ArrayList<>(1));
            }*/

            // 支持工厂版锁格功能,支持地图编程功能
            //结束路径
            if (index == pathSize - 1) {
                //判断是不是只有通道的入口点

//                if (stopLocationIds.contains(locationId) && index == pathSize - 1) {
//                    orderNode.addEventAction(ActionType.Event.toString(), Arrays.asList(EventType.STOP.getCode(), podId, podAngle));
//                }
//                if (bufferLocationIds.contains(locationId)) {
//                    orderNode.addEventAction(ActionType.Event.toString(), Arrays.asList(EventType.BUFFER.getCode(), podId, podAngle));
//                }
                /*if (targetDirection != null){
                    orderNode.setTargetAngle(targetDirection);
                    //物理角度转导航角度
                    Integer targetNDirection = adapterTaskHandlerInter.convertToNodeSpace(targetDirection);
                    orderNode.setTargetNAngle(targetNDirection);
                }*/
            }

            orderNode = taskBuildService.buildOrderNodeLock(orderNode, lastOrderNode, commonSiteMemory, vehicleModel, vehicleInfo, params);

            //build站点动作
            if (arriveStation != null) {
                String arriveStationLocation = null;
                if(arriveStation.getArriveStationLocation() != null){
                    arriveStationLocation = arriveStation.getArriveStationLocation();
                }else{
                    if(arriveStation.getAdditionInfo() != null && arriveStation.getAdditionInfo().get("arriveStationLocation") != null){
                        arriveStationLocation = String.valueOf(arriveStation.getAdditionInfo().get("arriveStationLocation"));
                    }
                }
                if (cell.getLocationId().equals(arriveStationLocation) || (arriveStationLocation == null && index == pathSize - 2)) {
                    VehicleAction vehicleAction = new VehicleAction();
                    vehicleAction.setActionType(ActionType.ArriveStation.toString());
                    List<ActionParameter> actionParameters = getStationActions(cell.getLocationId(), arriveStation.getCode(), pathActionTask.getTaskId());
                    vehicleAction.setActionParameters(actionParameters);
                    orderNode.getCellEventAction().put(ActionType.ArriveStation.toString(), vehicleAction);
                }
                if (!CollectionUtils.isEmpty(arriveStation.getWaitLocations())) {
                    List<String> waitLocations = arriveStation.getWaitLocations();
                    if (lastLocationId != null) {
                        if (waitLocations.contains(lastCell.getLocationId())) {
                            if (!waitLocations.contains(cell.getLocationId())) {
                                //下一个点不在排队区内了
                                List<ActionParameter> actionParameters = getStationActions(cell.getLocationId(), arriveStation.getCode(), pathActionTask.getTaskId());
                                VehicleAction vehicleAction = new VehicleAction();
                                vehicleAction.setActionType(ActionType.CanArriveStation.toString());
                                vehicleAction.setActionParameters(actionParameters);
                                orderNode.getCellEventAction().put(ActionType.CanArriveStation.toString(), vehicleAction);
                            }
                        }
                    }
                }
            }

            if (outStation != null && index == 0) {
                List<ActionParameter> actionParameters = getStationActions(cell.getLocationId(), outStation.getCode(), pathActionTask.getTaskId());
                VehicleAction vehicleAction = new VehicleAction();
                vehicleAction.setActionType(ActionType.OutStation.toString());
                vehicleAction.setActionParameters(actionParameters);
                orderNode.getCellEventAction().put(ActionType.OutStation.toString(), vehicleAction);
            }
            //先地图编程
            //this.processMapProgramme(pathActionTask,params,type,programming,locationId,nextCellId,lastCellId,orderNode,orderEdge,adapterTaskHandlerInter);
            List<VehicleAction> addActions = new ArrayList<>();
            List<VehicleAction> otherActions = new ArrayList<>();
            if (programming != null) {
                Map<String, List<VehicleAction>> cellActions = programming.getLocations();
                if (cellActions != null && cellActions.containsKey(cell.getLocationId())) {
                    List<VehicleAction> vehicleActions = cellActions.get(cell.getLocationId());
                    if (!CollectionUtils.isEmpty(vehicleActions)) {
                        for (VehicleAction vehicleAction : vehicleActions) {
                            if (OperateType.add.toString().equals(vehicleAction.getOperateType())) {
                                addActions.add(vehicleAction);
                            } else {
                                otherActions.add(vehicleAction);
                            }
                        }
                    }
                    //buildOrderNode(orderNode,type,vehicleActions,adapterTaskHandlerInter,commonSiteMemory,params,pathActionTask);
                }

                Map<String, List<VehicleAction>> relationActions = programming.getRelations();

                //到点动作
                if (lastLocationId != null) {
                    String startAndEndKey = relations.get(index - 1).getRelationId();
                    if (relationActions != null && relationActions.containsKey(startAndEndKey)) {
                        List<VehicleAction> programmingActions = relationActions.get(startAndEndKey);
                        if (!CollectionUtils.isEmpty(programmingActions)) {
                            for (VehicleAction vehicleAction : programmingActions) {
                                if (ArriveStatus.END.equals(vehicleAction.getTiming())) {
                                    if (OperateType.add.toString().equals(vehicleAction.getOperateType()) || vehicleAction.getOperateType() == null) {
                                        addActions.add(vehicleAction);
                                    } else {
                                        otherActions.add(vehicleAction);
                                    }
                                }
                            }
                        }
                        //programmingActions = programmingActions.stream().filter(programmingAction -> programmingAction.getOperateType().equals(OperateType.add.toString()) && ArriveStatus.END.equals(programmingAction.getTiming())).collect(Collectors.toList());

                        //buildOrderNode(orderNode,type,programmingActions,adapterTaskHandlerInter,commonSiteMemory,params,pathActionTask);

                    }
                }

                if (nextLocationId != null) {
                    //线起始动作和线上动作
                    String startAndEndKey = cellRelation.getRelationId();
                    if (relationActions != null && relationActions.containsKey(startAndEndKey)) {
                        List<VehicleAction> programmingActions = relationActions.get(startAndEndKey);
                        if(!CollectionUtils.isEmpty(programmingActions)){
                            for(VehicleAction vehicleAction : programmingActions){
                                if (ArriveStatus.BEGIN.equals(vehicleAction.getTiming())) {
                                    if(ActionType.PlaceHolder.toString().equals(vehicleAction.getActionType()) && ActionType.Turn.toString().equals(vehicleAction.getActionId())){
                                        break;
                                    }
                                    if (OperateType.add.toString().equals(vehicleAction.getOperateType()) || vehicleAction.getOperateType() == null) {
                                        addActions.add(vehicleAction);
                                    } else {
                                        otherActions.add(vehicleAction);
                                    }
                                }
                            }
                        }
                    }
                }

            }


            //自定义任务点上动作
            if (targetAction != null) {
                List<VehicleAction> customAction = new ArrayList<>();
                if (index == 0) {
                    List<VehicleAction> actions = targetAction.getFirstActions();
                    if (!CollectionUtils.isEmpty(actions)) {
                        for (VehicleAction vehicleAction : actions) {
                            Boolean flag = false;
                            Map<Integer, Map<String, Boolean>> firstActionFinish = vehicleTask.getFirstActionFinish();
                            String key = pathActionTask.getCustomCode() + "-" + vehicleAction.getActionType();
                            if (vehicleAction.getActionType().contains("NotifyAction")) {
                                for (ActionParameter actionParameter : vehicleAction.getActionParameters()) {
                                    if (ParamType.CODE.toString().equals(actionParameter.getCode())) {
                                        key = pathActionTask.getCustomCode() + "-" + vehicleAction.getActionType() + "-" + actionParameter.getValue();
                                        break;
                                    }
                                }
                            }
                            if (!CollectionUtils.isEmpty(firstActionFinish) && !CollectionUtils.isEmpty(firstActionFinish.get(pathActionTask.getStep()))) {
                                Map<String, Boolean> actionFinish = firstActionFinish.get(pathActionTask.getStep());
                                flag = actionFinish.get(key);
                            }
                            if (flag == null || !flag) {
                                Map<String, String> otherInfo = vehicleAction.getOtherInfo();
                                if (otherInfo == null) {
                                    otherInfo = new HashMap<>();
                                }
                                otherInfo.put("actionCode", key);
                                otherInfo.put("first", "first");
                                vehicleAction.setOtherInfo(otherInfo);
                                customAction.add(vehicleAction);
                            }
                        }
                    }
                }
                if (index == 1) {
                    List<VehicleAction> actions = targetAction.getAfterFirstActions();
                    if (!CollectionUtils.isEmpty(actions)) {
                        for (VehicleAction vehicleAction : actions) {
                            Boolean flag = false;
                            Map<Integer, Map<String, Boolean>> secondActionFinish = vehicleTask.getSecondActionFinish();
                            String key = pathActionTask.getCustomCode() + "-" + vehicleAction.getActionType();
                            if (vehicleAction.getActionType().contains("NotifyAction")) {
                                for (ActionParameter actionParameter : vehicleAction.getActionParameters()) {
                                    if (ParamType.CODE.toString().equals(actionParameter.getCode())) {
                                        key = pathActionTask.getCustomCode() + "-" + vehicleAction.getActionType() + "-" + actionParameter.getValue();
                                        break;
                                    }
                                }
                            }
                            if (!CollectionUtils.isEmpty(secondActionFinish) && !CollectionUtils.isEmpty(secondActionFinish.get(pathActionTask.getStep()))) {
                                Map<String, Boolean> actionFinish = secondActionFinish.get(pathActionTask.getStep());
                                flag = actionFinish.get(key);
                            }
                            if (flag == null || !flag) {
                                Map<String, String> otherInfo = vehicleAction.getOtherInfo();
                                if (otherInfo == null) {
                                    otherInfo = new HashMap<>();
                                }
                                otherInfo.put("actionCode", key);
                                otherInfo.put("second", "second");
                                vehicleAction.setOtherInfo(otherInfo);
                                customAction.add(vehicleAction);
                            }
                        }
                    }
                }
                if (index == pathSize - 2) {
                    if (customAction == null) {
                        customAction = targetAction.getBeforeLastActions();
                    } else if (targetAction.getBeforeLastActions() != null) {
                        customAction.addAll(targetAction.getBeforeLastActions());
                    }
                }
                if (index == pathSize - 1) {
                    if (customAction == null) {
                        customAction = targetAction.getLastActions();
                    } else if (targetAction.getLastActions() != null) {
                        customAction.addAll(targetAction.getLastActions());
                    }
                }
                if (!CollectionUtils.isEmpty(customAction)) {
                    for (VehicleAction vehicleAction : customAction) {
                        if (OperateType.add.toString().equals(vehicleAction.getOperateType()) || vehicleAction.getOperateType() == null) {
                            addActions.add(vehicleAction);
                        } else {
                            otherActions.add(vehicleAction);
                        }
                    }
                    //buildOrderNode(orderNode,type,customAction,adapterTaskHandlerInter,commonSiteMemory,params,pathActionTask);
                }
            }

            if (!CollectionUtils.isEmpty(addActions)) {
                buildOrderNode(lastOrderNode, orderNode, nextLocationId == null, vehicleModel, addActions, commonSiteMemory, params, pathActionTask);
            }

            //默认动作
            taskBuildService.buildPathAction(pathActionTask, lastOrderNode, lastOrderEdge, orderNode, orderEdge, vehicleModel, vehicleInfo.getId(), commonSiteMemory);

            if (!CollectionUtils.isEmpty(otherActions)) {
                buildOrderNode(lastOrderNode, orderNode, nextLocationId == null, vehicleModel, otherActions, commonSiteMemory, params, pathActionTask);
            }

            if (programming != null && nextLocationId != null) {
                //String program = Util.GSON.toJson(programming);
                //Programming gramming = Util.GSON.fromJson(program,Programming.class);

                Map<String, List<VehicleAction>> relationActions = programming.getRelations();
                Map<String, List<VehicleAction>> cellActions = programming.getLocations();
                if (nextLocationId != null) {
                    //线起始动作和线上动作
                    String startAndEndKey = cellRelation.getRelationId();
                    if (relationActions != null && relationActions.containsKey(startAndEndKey)) {
                        List<VehicleAction> programmingActions = relationActions.get(startAndEndKey);
                        List<VehicleAction> cellProgrammingActions = new ArrayList<>();
                        if(!CollectionUtils.isEmpty(programmingActions)){
                            boolean flag = false;
                            for(VehicleAction vehicleAction : programmingActions){
                                if(ArriveStatus.BEGIN.equals(vehicleAction.getTiming())){
                                    if(ActionType.PlaceHolder.toString().equals(vehicleAction.getActionType()) && ActionType.Turn.toString().equals(vehicleAction.getActionId())){
                                        flag = true;
                                        continue;
                                    }
                                    if(flag){
                                        cellProgrammingActions.add(vehicleAction);
                                    }
                                }
                            }
                        }
                        buildOrderNode(lastOrderNode, orderNode, nextLocationId == null, vehicleModel, cellProgrammingActions, commonSiteMemory, params, pathActionTask);

                        //todo 处理线过程中动作
                        List<VehicleAction> lineProgrammingActions = programmingActions.stream().filter(programmingAction -> ArriveStatus.ONROAD.equals(programmingAction.getTiming())).collect(Collectors.toList());
                        List<VehicleAction> lineActions = new ArrayList<>();
                        if (cellActions != null && cellActions.containsKey(cell.getLocationId())) {
                            lineActions.addAll(cellActions.get(cell.getLocationId()));
                        }
                        if (!CollectionUtils.isEmpty(cellProgrammingActions)) {
                            lineActions.addAll(cellProgrammingActions);
                        }
                        //buildOrderNodeAndSort(orderNode,type,lineProgrammingActions,adapterTaskHandlerInter,commonSiteMemory,params,pathActionTask,false);
                        buildOrderEdge(lastOrderNode, lastOrderEdge, orderNode, orderEdge, vehicleModel, lineProgrammingActions, lineActions, commonSiteMemory, pathActionTask, params);
                    }
                }

            }
            List<VehicleAction> vehicleActions = deviceAdapterDispatcher.buildDeviceActions(orderNode, orderEdge, lastOrderNode, lastOrderEdge, nextCell, layout, vehicleInfo, pathActionTask, commonSiteMemory, params);
            if(!CollectionUtils.isEmpty(vehicleActions)){
                buildOrderNode(lastOrderNode,orderNode,nextLocationId == null,vehicleModel,vehicleActions,commonSiteMemory,params,pathActionTask);
            }
            if (null != lastRelation) {
                lastOrderEdge.setRelation(BezierLockUtil.getSplitPointsOfBezierRelation(pathActionTask, lastRelation, lastOrderNode, orderNode, 10));
            }

        }


        pathActionTask.setOrderNodes(orderNodes);
        pathActionTask.setOrderEdges(orderEdges);
        return pathActionTask;
    }

    //动作函数添加替换删除并排序
    public OrderNode buildOrderNode(OrderNode lastOrderNode, OrderNode orderNode, boolean isEndLocation, VehicleModel vehicleModel, List<VehicleAction> programmingActions, CommonSiteMemory commonSiteMemory, Map<String, Object> params, PathActionTask pathActionTask) {
        return buildOrderNodeAndSort(lastOrderNode, orderNode, isEndLocation, vehicleModel, programmingActions, commonSiteMemory, params, pathActionTask, true);
    }

    //动作函数替换并检测是否排序
    public OrderNode buildOrderNodeAndSort(OrderNode lastOrderNode, OrderNode orderNode, boolean isEndLocation, VehicleModel vehicleModel, List<VehicleAction> programmingActions, CommonSiteMemory commonSiteMemory, Map<String, Object> params, PathActionTask pathActionTask, boolean needSort) {
        if (!CollectionUtils.isEmpty(programmingActions)) {
            for (VehicleAction vehicleAction : programmingActions) {

                String clone = Util.GSON.toJson(vehicleAction);
                VehicleAction buildAction = Util.GSON.fromJson(clone, VehicleAction.class);
                buildAction.setVehicleUniqueId(orderNode.getVehicleUniqueId());
                if (buildAction.getActionId() == null && buildAction.getActionType() == null) {
                    continue;
                }
                if (ActionType.Go.toString().equals(buildAction.getActionType())) {
                    continue;
                }
                ExecuteParam executeParam = vehicleAction.getExecuteParams();
                if (executeParam != null) {
                    if (executeParam.getIsEndLocation() != null) {
                        if (executeParam.getIsEndLocation() && !isEndLocation) {
                            continue;
                        }
                        if (!executeParam.getIsEndLocation() && isEndLocation) {
                            continue;
                        }
                    }
                    if (!StringUtils.isEmpty(executeParam.getLocationId())) {
                        String code = executeParam.getLocationId();
                        if (code.startsWith("@")) {
                            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(pathActionTask.getTaskId());
                            List<String> results = ReplaceUtil.getActionCodes(null, vehicleTask.getRequestParams(), params, code);
                            if (!CollectionUtils.isEmpty(results) && !results.contains(orderNode.getNodePosition().getLocationId())) {
                                continue;
                            }
                        } else if (!code.equals(orderNode.getNodePosition().getLocationId())) {
                            continue;
                        }
                    }
                    if (!StringUtils.isEmpty(executeParam.getParser())){
                        boolean flag = taskService.checkParser(executeParam.getParser(),commonSiteMemory,pathActionTask.getTaskId(),params);
                        if(!flag){
                            continue;
                        }
                    }
                }
                if (vehicleAction.getOperateType() == null || OperateType.add.toString().equals(vehicleAction.getOperateType())) {
                    if (AdapterType.VEHICLE.equals(vehicleAction.getAdapterType())) {
                        if(buildAction.getVehicleModel() == null){
                            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(pathActionTask.getVehicleCode(),pathActionTask.getVehicleModel());
                            buildAction = taskBuildService.getVehicleAction(vehicleAction,vehicleInfo);
                        }
                        if (buildAction.getVehicleType() == null) {
                            buildAction.setVehicleType(vehicleModel.getVehicleType());
                        }
                        if (buildAction.getVehicleModel() == null) {
                            buildAction.setVehicleModel(vehicleModel.getCode());
                        }
                        if (vehicleAction.getVehicleType() != null && !vehicleModel.getVehicleType().equals(vehicleAction.getVehicleType())) {
                            continue;
                        }
                        if (vehicleAction.getVehicleModel() != null && !vehicleModel.getCode().equals(vehicleAction.getVehicleModel())) {
                            continue;
                        }
                        List<VehicleAction> actions = taskBuildService.buildOrderNode(pathActionTask, lastOrderNode, orderNode, vehicleModel, buildAction, params, commonSiteMemory);
                        if (!CollectionUtils.isEmpty(actions)) {
                            for (VehicleAction action : actions) {
                                if (action != null) {
                                    orderNode.addAction(action);
                                }
                            }
                        }

                    } else if (AdapterType.DEVICE.equals(vehicleAction.getAdapterType())) {
                        //设备动作
                        buildAction = deviceAdapterDispatcher.buildNodeAction(orderNode, buildAction, commonSiteMemory, pathActionTask, params, deviceService);
                        if (buildAction != null) {
                            buildAction.addLockLevel(LockLevel.BODY);
                            buildAction.setLockLevelMap(orderNode.getOtherLevelTargetLock());
                            orderNode.addAction(buildAction);
                        }
                    } else if (AdapterType.SYSTEM.equals(vehicleAction.getAdapterType())) {
                        //系统动作添加
                        buildAction = systemActionDispatcher.buildNodeAction(orderNode, buildAction, commonSiteMemory, params, pathActionTask);
                        if (buildAction != null) {
                            buildAction.addLockLevel(LockLevel.BODY);
                            buildAction.setLockLevelMap(orderNode.getOtherLevelTargetLock());
                            orderNode.addAction(buildAction);
                        }
                    }
                } else if (!CollectionUtils.isEmpty(orderNode.getActions())) {
                    List<VehicleAction> actions = orderNode.getActions();
                    Iterator<VehicleAction> vehicleActionIterator = actions.iterator();
                    int sequenceId = 0;
                    while (vehicleActionIterator.hasNext()) {
                        VehicleAction action = vehicleActionIterator.next();
                        if (buildAction.getActionType().equals(action.getActionType())) {
                            if (OperateType.update.toString().equals(vehicleAction.getOperateType())) {
                                action.setActionId(buildAction.getActionId());
                                action.setSequenceId(action.getSequenceId() + sequenceId);
                            } else if (OperateType.delete.toString().equals(vehicleAction.getOperateType())) {
                                vehicleActionIterator.remove();
                                sequenceId = sequenceId - 1;
                            } else if (OperateType.param.toString().equals(vehicleAction.getOperateType())) {
                                if (!CollectionUtils.isEmpty(buildAction.getActionParameters())) {
                                    List<ActionParameter> actionParameters = buildAction.getActionParameters();
                                    for (int i = 0; i < actionParameters.size(); i++) {
                                        ActionParameter replaceParameter = actionParameters.get(i);
                                        ActionParameter actionParameter = null;
                                        if (i < action.getActionParameters().size()) {
                                            actionParameter = action.getActionParameters().get(i);
                                        }
                                        if (StringUtils.isEmpty(replaceParameter.getValue()) && actionParameter != null && !StringUtils.isEmpty(actionParameter.getValue())) {
                                            replaceParameter.setValue(actionParameter.getValue());
                                        }
                                    }
                                    action.setActionParameters(actionParameters);
                                }
                                action.setSequenceId(action.getSequenceId() + sequenceId);
                            }
                        }
                    }
                }
            }
            if (needSort) {
                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(orderNode.getVehicleUniqueId());
                taskBuildService.orderNodeActionSort(orderNode, vehicleModel.getAdapterType(vehicle), commonSiteMemory.getSiteId());
            }
        }
        return orderNode;
    }

    //build线上动作
    public OrderEdge buildOrderEdge(OrderNode lastOrderNode, OrderEdge lastOrderEdge, OrderNode orderNode, OrderEdge orderEdge, VehicleModel vehicleModel, List<VehicleAction> lineActions, List<VehicleAction> cellActions, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask, Map<String, Object> params) {
        if (!CollectionUtils.isEmpty(lineActions)) {
            for (VehicleAction vehicleAction : lineActions) {

                String clone = Util.GSON.toJson(vehicleAction);
                VehicleAction buildAction = Util.GSON.fromJson(clone, VehicleAction.class);
                buildAction.setVehicleUniqueId(orderNode.getVehicleUniqueId());
                if (buildAction.getActionId() == null && buildAction.getActionType() == null) {
                    continue;
                }
                if (AdapterType.VEHICLE.equals(vehicleAction.getAdapterType())) {
                    if (buildAction.getVehicleType() == null) {
                        buildAction.setVehicleType(vehicleModel.getVehicleType());
                    }
                    if (buildAction.getVehicleModel() == null) {
                        buildAction.setVehicleModel(vehicleModel.getCode());
                    }
                    if (vehicleAction.getVehicleType() != null && !vehicleModel.getVehicleType().equals(vehicleAction.getVehicleType())) {
                        continue;
                    }
                    if (vehicleAction.getVehicleModel() != null && !vehicleModel.getCode().equals(vehicleAction.getVehicleModel())) {
                        continue;
                    }
                    if (!ActionType.Go.toString().equals(vehicleAction.getActionType())) {
                        continue;
                    }
                    taskBuildService.buildOrderEdge(pathActionTask, lastOrderNode, lastOrderEdge, orderNode, orderEdge, vehicleModel, buildAction, cellActions, params, commonSiteMemory);
                } else if (AdapterType.DEVICE.equals(vehicleAction.getAdapterType())) {
                    //设备动作
                    deviceAdapterDispatcher.buildEdgeAction(orderEdge, buildAction, commonSiteMemory, pathActionTask, deviceService);
                } else if (AdapterType.SYSTEM.equals(vehicleAction.getAdapterType())) {
                    //系统动作添加
                    systemActionDispatcher.buildEdgeAction(orderEdge, buildAction, commonSiteMemory, pathActionTask);
                }
            }
        }
        return orderEdge;
    }

    public List<ActionParameter> getStationActions(String locationId, String stationCode, String taskId) {
        List<ActionParameter> actionParameters = new ArrayList<>();
        ActionParameter arriveCell = new ActionParameter();
        arriveCell.setCode("小车即将到达站点");
        arriveCell.setDescription("锁格即将到达站点");
        arriveCell.setValue(locationId);
        actionParameters.add(arriveCell);
        ActionParameter stationParam = new ActionParameter();
        stationParam.setCode(ParamType.STATION.toString());
        stationParam.setDescription("到达站点code");
        stationParam.setValue(stationCode);
        actionParameters.add(stationParam);
        ActionParameter taskParam = new ActionParameter();
        taskParam.setCode(ParamType.TASK.toString());
        taskParam.setDescription("任务id");
        taskParam.setValue(taskId);
        actionParameters.add(taskParam);
        return actionParameters;
    }

    /**
     * getPathBetweenTwoLocation
     *
     * @param matrixMap
     * @param fromLocationId
     * @param toLocationId
     * @return
     */
    public List<String> getPathBetweenTwoLocation(MatrixMap matrixMap, String fromLocationId, String toLocationId) {

        AStarShortestPath starShortestPath = getAStarShortest(matrixMap, null, 0, Constant.DEFAULT);
        AStarPathDTO aStarPathDTO = getDrivePath(matrixMap, null, fromLocationId, toLocationId, starShortestPath, null, null, null, null, null, false, 0, null);
        if (null != aStarPathDTO) {
            return aStarPathDTO.getPathLocationIds();
        }
        return null;
    }

    /**
     * getPathBetweenTwoLocation
     *
     * @param siteId
     * @param fromLocationId
     * @param toLocationId
     * @return
     */
    public PathSearchResultDTO getPathBetweenTwoPoints(Integer siteId, String vehicleModelStr, String fromLocationId, String toLocationId) {

        PathSearchResultDTO pathSearchResultDTO = new PathSearchResultDTO();

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleModelStr);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        SysCell currentCell = layout.getSysCellMap().get(fromLocationId);
        MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel, currentCell);

        AStarShortestPath starShortestPath = getAStarShortest(matrixMap, null, 0, Constant.DEFAULT);
        AStarPathDTO aStarPathDTO = getDrivePath(matrixMap, null, fromLocationId, toLocationId, starShortestPath, null, null, null, null, null, false, 0, null);
        if (null != aStarPathDTO) {
            pathSearchResultDTO.setSuccess(true);
            pathSearchResultDTO.setLocationIds(aStarPathDTO.getPathLocationIds());
            return pathSearchResultDTO;
        }
        return null;
    }

    /**
     * 获取任务地图路线
     *
     * @param json
     * @return
     */
    public String getMapScopeCode(Object json) {
        MapScopeParam mapScopeParam = Util.GSON.fromJson(Util.GSON.toJson(json), MapScopeParam.class);
        return getMapScopeCode(mapScopeParam.getVehicle(), mapScopeParam.getAreaCode(), null);
    }

    public String getMapScopeCode(VehicleInfo vehicleInfo, String areaCode, String mapScopeCode) {
        if (vehicleInfo != null) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
            if (vehicleModel != null && !CollectionUtils.isEmpty(vehicleModel.getSupportMapIds()) && areaCode != null) {
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(vehicleInfo.getSiteId());
                if (layout != null && layout.getAreaList() != null) {
                    LogicMap logicMap = layout.getAreaList().get(areaCode);
                    if (logicMap != null && logicMap.getMapList() != null) {
                        String mapId = null;
                        for (String id : logicMap.getMapList().keySet()) {
                            if (vehicleModel.getSupportMapIds().contains(id)) {
                                mapId = id;
                                break;
                            }
                        }
                        if (mapId != null) {
                            return matrixMapService.getScopeCode(vehicleInfo.getSiteId(), mapScopeCode, vehicleInfo, mapId);
                        }
                    }
                }
            }
        }
        return Constant.DEFAULT;
    }

    /**
     * astar计算
     *
     * @return
     */
    public AStarPathDTO getPaths(Object json) {
        BuildPathParam buildPathParam = Util.GSON.fromJson(Util.GSON.toJson(json), BuildPathParam.class);
        if (buildPathParam == null || buildPathParam.getTaskId() == null || buildPathParam.getStartLocationId() == null || buildPathParam.getTargetLocationId() == null || buildPathParam.getVehicle() == null) {
            return null;
        }
        AStarPathDTO aStarPathDTO = null;
        VehicleInfo vehicleInfo = buildPathParam.getVehicle();
        Integer agvCurrentDirection = buildPathParam.getVehicleCurrentDirection();
        if (agvCurrentDirection == null) {
            agvCurrentDirection = vehicleInfo.getDirection();
        }
        String taskId = buildPathParam.getTaskId();
        Integer siteId = vehicleInfo.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        if (vehicleModel != null && vehicle != null && vehicleModel.getSupportMapIds() != null) {
            SysCell startCell = layout.getSysCellMap().get(buildPathParam.getStartLocationId());
            SysCell targetCell = layout.getSysCellMap().get(buildPathParam.getTargetLocationId());
            MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel, targetCell);

            if (startCell != null && targetCell != null && matrixMap != null) {
                String mapScopeCode = buildPathParam.getMapScopeCode();
                if (mapScopeCode == null) {
                    Cell endCell = targetCell.getCellMap().get(matrixMap.getId());
                    mapScopeCode = getMapScopeCode(vehicleInfo, endCell.getAreaCode(), buildPathParam.getMapScopeCode());
                }
                VehicleNoChangeDTO vehicleNoChangeDTO = buildPathParam.getNochange();
                String vehicleCode = vehicleInfo.getVehicleCode();
                List<String> pathPass = buildPathParam.getPassPoints();
                Boolean isEmpty = buildPathParam.getIsEmpty();
                if (isEmpty == null) {
                    long count = vehicleInfo.getContainers().stream().filter(container -> container.getLoadUniqueId() != null).count();
                    if (count > 0) {
                        isEmpty = false;
                    }
                }
                if (isEmpty) {
                    AStarShortestPath starShortestPath = getEmptyAStarShortestPath(matrixMap, vehicleInfo, agvCurrentDirection, taskId, startCell.getLocationId(), targetCell.getLocationId(), mapScopeCode, vehicleNoChangeDTO, true, null);
                    aStarPathDTO = getDrivePath(matrixMap, mapScopeCode, startCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleCode, pathPass, vehicleInfo, vehicleNoChangeDTO, true, agvCurrentDirection, null);
                    if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
                        starShortestPath = getEmptyAStarShortestPath(matrixMap, vehicleInfo, agvCurrentDirection, taskId, startCell.getLocationId(), targetCell.getLocationId(), mapScopeCode, null, false, null);
                        aStarPathDTO = getDrivePath(matrixMap, mapScopeCode, startCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleCode, pathPass, vehicleInfo, null, false, agvCurrentDirection, null);
                    }
                } else {
                    AStarShortestPath starShortestPath = getHeavyAStarShortestPath(matrixMap, mapScopeCode, startCell.getLocationId(), targetCell.getLocationId(), vehicleInfo, agvCurrentDirection, taskId, vehicleNoChangeDTO, true, null);
                    aStarPathDTO = getDrivePath(matrixMap, mapScopeCode, startCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleCode, pathPass, vehicleInfo, vehicleNoChangeDTO, true, agvCurrentDirection, null);
                    if (null == aStarPathDTO || CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
                        starShortestPath = getHeavyAStarShortestPath(matrixMap, mapScopeCode, startCell.getLocationId(), targetCell.getLocationId(), vehicleInfo, agvCurrentDirection, taskId, null, false, null);
                        aStarPathDTO = getDrivePath(matrixMap, mapScopeCode, startCell.getLocationId(), targetCell.getLocationId(), starShortestPath, taskId, vehicleCode, pathPass, vehicleInfo, null, false, agvCurrentDirection, null);
                    }
                }
            }
        }
        return aStarPathDTO;
    }

    public PathActionTask buildPathAction(ScriptObjectMirror json) {
        PathActionTask pathActionTask = Util.GSON.fromJson(Util.GSON.toJson(json.get(CustomTaskParserParam.pathAction)),PathActionTask.class) ;
        BuildPathActionParam buildPathActionParam = Util.GSON.fromJson(Util.GSON.toJson(json), BuildPathActionParam.class);
        if (buildPathActionParam.getPathAction() == null || buildPathActionParam.getAStarPathDTO() == null || buildPathActionParam.getVehicle() == null || buildPathActionParam.getTaskParams() == null) {
            return null;
        }
        AStarPathDTO aStarPathDTO = buildPathActionParam.getAStarPathDTO();
        if (CollectionUtils.isEmpty(aStarPathDTO.getPathLocationIds())) {
            return null;
        }
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(pathActionTask.getSiteId());
        String startLocationId = aStarPathDTO.getPathLocationIds().get(0);
        String targetLocationId = aStarPathDTO.getPathLocationIds().get(aStarPathDTO.getPathLocationIds().size()-1);
        SysCell startCell = layout.getSysCellMap().get(startLocationId);
        SysCell targetCell = layout.getSysCellMap().get(targetLocationId);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pathActionTask.getSiteId());
        VehicleInfo vehicleInfo = buildPathActionParam.getVehicle();
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        MatrixMap matrixMap = matrixMapService.getVehicleLocationMap(vehicleModel, startCell);
        MatrixMap targetMatrixMap = matrixMapService.getVehicleLocationMap(vehicleModel, targetCell);
        String sourceMapScopeCode = buildPathActionParam.getSourceMapScopeCode();
        if (sourceMapScopeCode == null) {
            Cell cell = MatrixMapUtil.getCellByMap(layout, matrixMap, targetMatrixMap, startLocationId);
            if (cell == null) {
                return null;
            }
            sourceMapScopeCode = matrixMapService.getScopeCode(vehicleInfo.getSiteId(), null, vehicleInfo, matrixMap.getId());
        }
        String targetMapScopeCode = buildPathActionParam.getTargetMapScopeCode();
        if (targetMapScopeCode == null) {
            Cell cell = MatrixMapUtil.getCellByMap(layout, matrixMap, targetMatrixMap, targetLocationId);
            if (cell == null) {
                return null;
            }
            targetMapScopeCode = matrixMapService.getScopeCode(vehicleInfo.getSiteId(), null, vehicleInfo, targetMatrixMap.getId());
        }
        TargetAction targetAction = new TargetAction();
        Map<String,Object> map = buildPathActionParam.getTargetAction();
        if(map != null){
            if(map.get("lastActions") != null){
                Map<Integer,VehicleAction> vehicleActionMap = Util.GSON.fromJson(Util.GSON.toJson(map.get("lastActions")),new TypeToken<Map<Integer,VehicleAction>>(){}.getType());
                List<VehicleAction> vehicleActions = vehicleActionMap.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(Map.Entry::getValue).collect(Collectors.toList());
                targetAction.setLastActions(vehicleActions);
            }
        }
        Map<String,Object> taskParams = (Map<String,Object>)json.get(CustomTaskParserParam.taskParams);

        return buildPathWithActions(pathActionTask,null, null, taskParams, matrixMap, targetMatrixMap, aStarPathDTO, false, true, buildPathActionParam.getTargetAngle(), buildPathActionParam.getVehicleSpeed(), vehicleInfo.getDirection(), vehicleInfo.getNaviDirection(), vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleType(), sourceMapScopeCode, targetMapScopeCode, targetAction, buildPathActionParam.getElevator());
    }

    /**
     *
     * @param json
     * @return
     */
    public PathActionTask buildPathJoint(ScriptObjectMirror json) {
        PathActionTask lastPath = (PathActionTask) json.get("lastPath");
        PathActionTask nextPath = (PathActionTask) json.get("nextPath");
        PathActionTask pathActionTask = (PathActionTask) json.get(CustomTaskParserParam.pathAction);
        PathActionTask build = taskBuildService.buildPathJoint(lastPath,nextPath);
        pathActionTask.setOrderNodes(build.getOrderNodes());
        pathActionTask.setOrderEdges(build.getOrderEdges());
        return pathActionTask;
    }

    public VehicleAction getVehicleAction(ScriptObjectMirror json){
        String actionType = null;
        if(json.get("actionType") != null){
            actionType = String.valueOf(json.get("actionType"));
        }
        String actionId = null;
        if(json.get("actionId") != null){
            actionId = String.valueOf(json.get("actionId"));
        }
        if(actionId == null && actionType == null){
            return null;
        }
        VehicleInfo vehicleInfo = null;
        if(json.get("vehicle") != null){
            vehicleInfo = (VehicleInfo)json.get("vehicle");
        }
        VehicleAction vehicleAction = new VehicleAction();
        vehicleAction.setActionId(actionId);
        vehicleAction.setActionType(actionType);
        return taskBuildService.getVehicleAction(vehicleAction,vehicleInfo);
    }

    /**
     * 获取所有被小车锁定的目标点，指定的小车除外，任务锁定的也除外
     *
     * @param vehicleInfo
     * @return
     */
    public List<String> getTargetCellLockByVehicleExceptTheVehicle(VehicleInfo vehicleInfo) {
        if (vehicleInfo == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleInfo.getSiteId());
        Collection<LockCell> temporaryLockTargetCellValues = commonSiteMemory.getVehicleTargetCellMap().values();
        if (CollectionUtils.isEmpty(temporaryLockTargetCellValues)) {
            return null;
        }

        List<String> locations = new ArrayList<>();
        for (LockCell temporaryLockTargetCellValue : temporaryLockTargetCellValues) {
            if (StringUtils.isEmpty(temporaryLockTargetCellValue.getVehicleUniqueId()) || (temporaryLockTargetCellValue.getVehicleUniqueId().equals(vehicleInfo.getId()))) {
                //不是小车锁的，或者是指定小车锁的，都排除
                continue;
            }
            locations.add(temporaryLockTargetCellValue.getLocationId());
        }
        return locations;

    }

    public List<String> getHeavyVehicleBlockLocations(CommonSiteMemory commonSiteMemory,String taskId,String vehicleId,MatrixMap matrixMap){
        Integer siteId = commonSiteMemory.getSiteId();
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
        List<String> loadUniqueIds = new ArrayList<>();
        if (vehicleTask != null && !CollectionUtils.isEmpty(vehicleTask.getLoads())) {
            loadUniqueIds = vehicleTask.getLoads().stream().map(loadId -> Util.createId(siteId, vehicleTask.getLoadType(), loadId)).collect(Collectors.toList());
        }
        Set<String> tempExcludeCells = new HashSet<>();
        List<String> storeCells = commonSiteMemory.getStorageMap().values().stream().map(Storage::getLocationId).collect(Collectors.toList());
        List<String> taskLockedStoreCellIds = new ArrayList<>();
        List<String> preferHeavyStoreCells = storeCells;
        List<LockStoreCellValue> lockStoreCellValues = new ArrayList<>();
        lockStoreCellValues.addAll(commonSiteMemory.getLoadStorageLockMap().values());
        lockStoreCellValues.addAll(commonSiteMemory.getTaskStorageLockMap().values());
        Boolean canRemoveTaskLoad = formTemplateService.getParamValue(siteId, "All", "canRemoveTaskLoad", true);
        if(!CollectionUtils.isEmpty(lockStoreCellValues)){
            for(LockStoreCellValue lockStoreCellValue : lockStoreCellValues){
                String locationId = lockStoreCellValue.getLocationId();
                if(locationId == null){
                    continue;
                }
                String loadId = Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                if (taskId.equals(lockStoreCellValue.getTaskId())) {
                    taskLockedStoreCellIds.add(loadId);
                } else if (lockStoreCellValue.getTaskId() == null && !loadUniqueIds.contains(loadId)) {
                    boolean flag = true;
                    if (!canRemoveTaskLoad) {
                        String loadTaskId = commonSiteMemory.getLoadLockMap().get(loadId);
                        if (loadTaskId != null) {
                            VehicleTask loadTask = commonSiteMemory.getTaskFromPipelineByTaskId(loadTaskId);
                            if (loadTask == null) {
                                loadTask = commonSiteMemory.getTaskFromExecute(loadTaskId);
                            }
                            if (loadTask != null) {
                                String vehicleUniqueId = Util.createId(siteId, loadTask.getVehicleModel(), loadTask.getCurrentVehicleCode());
                                VehicleInfo loadVehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                                if (loadVehicleInfo != null && locationId.equals(loadVehicleInfo.getCurrentLocationId())) {
                                    flag = false;
                                }
                            }
                        }
                    }
                    if (flag) {
                        preferHeavyStoreCells.remove(locationId);
                        tempExcludeCells.add(locationId);
                    }
                }
            }
        }




        //临时不可走点
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleId);
        List<String> tempLockedCells = commonSiteMemory.getTemporaryLockCellsWhichNotLockedByVehicle(vehicleInfo);
        if (tempLockedCells != null) {
            tempExcludeCells.addAll(tempLockedCells);
        }

        //获取急停区域影响的CellId
        if (null != commonSiteMemory && !commonSiteMemory.getVehicleEStopFlag(vehicleInfo.getId())) {
            Map<String, EStop> eStopMap = commonSiteMemory.getEStopMap();
            if (null != eStopMap) {
                Iterator<Map.Entry<String, EStop>> iterator = eStopMap.entrySet().iterator();
                while (iterator.hasNext()) {
                    Map.Entry<String, EStop> entry = iterator.next();
                    if (null != entry) {
                        EStop eStop = entry.getValue();
                        if (null != eStop && eStop.isActivated() && matrixMap.getId().equals(eStop.getMapId()) && EStopType.Area.equals(eStop.getEstopType())) {
                            if (!CollectionUtils.isEmpty(eStop.getEStopLocationIds())) {
                                tempExcludeCells.addAll(eStop.getEStopLocationIds());
                                preferHeavyStoreCells.removeAll(eStop.getEStopLocationIds());
                            }
                        }
                    }
                }
            }
        }

        List<String> blockPoints = new ArrayList<>();
        if (!CollectionUtils.isEmpty(tempExcludeCells)) {
            blockPoints.addAll(tempExcludeCells);
        }


        Boolean isHeavyBlockStoreCell = formTemplateService.getParamValue(siteId, "All", "isHeavyBlockStoreCell", true);


        if(isHeavyBlockStoreCell){
            for(Storage storage : commonSiteMemory.getStorageMap().values()){
                if(ParamType.GROUND.toString().equals(storage.getStorageType())){
                    LockStoreCellValue lockStoreCellValue = commonSiteMemory.getTaskStorageLockMap().get(storage.getId());
                    if(lockStoreCellValue == null || !lockStoreCellValue.getTaskId().equals(taskId)){
                        String locationId = storage.getLocationId();
                        if(!blockPoints.contains(locationId)){
                            blockPoints.add(locationId);
                        }
                    }
                }
            }
        }
        return blockPoints;
    }
}
