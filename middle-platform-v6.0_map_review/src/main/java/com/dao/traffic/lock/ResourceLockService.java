package com.dao.traffic.lock;


import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.*;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.task.dto.BlockPathDTO;
import com.dao.util.MatrixMapUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;

/**
 * 资源锁管理
 *
 * @author：altian
 * @date: 2022/5/19
 */
@Service
@Slf4j
public class ResourceLockService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    /**
     * 查询潜伏顶升载具地面载具存储点锁物理模型
     *
     * @return
     */
    public List<LockStoreCellValue> getGroundStoreLockGeoModels(Integer siteId, VehicleInfo vehicleInfo){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            List<LockStoreCellValue> lockStoreCellValues = new ArrayList<>();
            lockStoreCellValues.addAll(commonSiteMemory.getLoadStorageLockMap().values());
            lockStoreCellValues.addAll(commonSiteMemory.getTaskStorageLockMap().values());
            if(!CollectionUtils.isEmpty(lockStoreCellValues)){
                String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
                List<LockStoreCellValue> results = new ArrayList<>();
                for(LockStoreCellValue lockStoreCellValue : lockStoreCellValues){
                    if(ParamType.GROUND.toString().equals(lockStoreCellValue.getStorageType())){
                        if (null != lockStoreCellValue.getTaskId() && lockStoreCellValue.getTaskId().equals(taskId)) {
                            continue;
                        }
                        results.add(lockStoreCellValue);
                    }
                }
                return results;
            }
        }
        return null;
    }

    /**
     * 获取潜伏车因为货架尺寸导致不能行走的所有线路Relation
     *
     * @param matrixMap
     * @param scopeCode
     * @param vehicleInfo
     * @return
     */
    public BlockPathDTO getBlockPaths(Layout layout, MatrixMap matrixMap, String scopeCode, Vehicle vehicle, VehicleInfo vehicleInfo, Integer vehicleWidthOffset, int checkBestPathCells) {
        if (null == matrixMap || null == scopeCode) {
            return null;
        }
        // TODO
        BlockPathDTO blockPathDTO = new BlockPathDTO();
        Map<String, String> blockRelations = new HashMap<>();
        List<String> blockLocations = new ArrayList<>();
        Map<String, ScopeInfo> routeMap = matrixMap.getRouteMap();
        ScopeInfo scope = null;
        if (null != routeMap) {
            scope = routeMap.get(scopeCode);
        }
        if (null != scope && null != scope.getRelationMap()) {
            Map<String,Relation> relations = scope.getRelationMap();
            if (null != relations) {
                for (Relation relation : relations.values()) {
                    if (null != relation && null != relation.getAdditional()) {
                        if (null != relation.getAdditional().get("synall_block_empty") && "true".equalsIgnoreCase(relation.getAdditional().get("synall_block_empty").toString())) {
                            blockRelations.put(relation.getRelationId(), relation.getRelationId());
                        }
                        if (null != relation.getAdditional().get("block_empty") && "true".equalsIgnoreCase(relation.getAdditional().get("block_empty").toString())) {
                            blockRelations.put(relation.getRelationId(), relation.getRelationId());
                        }
                    }
                }
            }
        }

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(matrixMap.getSiteId());
        if (null != commonSiteMemory && null != vehicleInfo && null != vehicleWidthOffset && vehicleWidthOffset > 0) {
            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
            if (null != vehicleModel && null != vehicleModel.getGeoModel()
                    && null != vehicleModel.getGeoModel().getDimension()) {
                int vehicleWidth = vehicleModel.getGeoModel().getDimension().getLeft() + vehicleModel.getGeoModel().getDimension().getRight();
                // 载具边长是否足够潜伏小车穿行
                List<LockStoreCellValue> lockStoreCellValues = getGroundStoreLockGeoModels(matrixMap.getSiteId(), vehicleInfo);
                if (CollectionUtils.isNotEmpty(lockStoreCellValues)) {
                    Map<String, Map<String, List<Relation>>> relationMap = new HashMap<>();
                    if (null != scope && null != scope.getCellRelationMap()) {
                        relationMap.putAll(scope.getCellRelationMap());

                    }
                    for (LockStoreCellValue lockStoreCellValue : lockStoreCellValues) {
                        if (null != lockStoreCellValue && null != layout.getSysCellMap() && null != lockStoreCellValue.getLocationId()) {
                            // 宽度超过小车宽度四向可通行
                            if(!Util.checkVehicleAndLoadHeight(vehicleModel,lockStoreCellValue,commonSiteMemory)){
                                blockLocations.add(lockStoreCellValue.getLocationId());
                                continue;
                            }
                            String loadId = Util.createId(commonSiteMemory.getSiteId(),lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                            Load load = commonSiteMemory.getLoadById(loadId);
                            if(load == null){
                                continue;
                            }
                            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                            if(loadSpecification == null){
                                continue;
                            }
                            if (loadSpecification.getWidth() > vehicleWidth + vehicleWidthOffset && loadSpecification.getLength() > vehicleWidth + vehicleWidthOffset) {

                            } else {
                                String locationId = lockStoreCellValue.getLocationId();
                                Cell locationCell = MatrixMapUtil.getCellByMap(layout,matrixMap,null,locationId);
                                if (null != locationCell) {
                                    String loadCellId = locationCell.getId();
                                    //cellId出发的所有Relation
                                    Map<String, List<Relation>> cellIdRelations = relationMap.get(loadCellId);
                                    if (null != cellIdRelations) {
                                        Iterator<Map.Entry<String, List<Relation>>> iterator = cellIdRelations.entrySet().iterator();
                                        while (iterator.hasNext()) {
                                            Map.Entry<String, List<Relation>> targetRelation = iterator.next();
                                            if (null != targetRelation) {
                                                List<Relation> relations = targetRelation.getValue();
                                                if (null != relations) {
                                                    // 如果Relation的方向是小于小车宽度的  那么要禁用改Relation
                                                    for(Relation relation : relations){
                                                        if (Math.abs(lockStoreCellValue.getLoadAngle() - relation.getAngle()) < checkBestPathCells
                                                                || Math.abs(Math.abs(lockStoreCellValue.getLoadAngle() - relation.getAngle()) - 180) < checkBestPathCells) {
                                                            if (loadSpecification.getWidth() <= vehicleWidth + vehicleWidthOffset) {
                                                                blockRelations.put(relation.getRelationId(), relation.getRelationId());
                                                                if (null != relationMap.get(relation.getTarget())) {
                                                                    List<Relation> reverseRelations = relationMap.get(relation.getTarget()).get(relation.getSource());
                                                                    if (null != reverseRelations) {
                                                                        for(Relation reverseRelation : reverseRelations){
                                                                            blockRelations.put(reverseRelation.getRelationId(), reverseRelation.getRelationId());
                                                                        }
                                                                    }
                                                                }

                                                            }
                                                        } else if (Math.abs(Math.abs(lockStoreCellValue.getLoadAngle() - relation.getAngle()) - 90) < checkBestPathCells
                                                                || Math.abs(Math.abs(lockStoreCellValue.getLoadAngle() - relation.getAngle()) - 270) < checkBestPathCells) {
                                                            if (loadSpecification.getLength() <= vehicleWidth + vehicleWidthOffset) {
                                                                blockRelations.put(relation.getRelationId(), relation.getRelationId());
                                                                if (null != relationMap.get(relation.getTarget())) {
                                                                    List<Relation> reverseRelations = relationMap.get(relation.getTarget()).get(relation.getSource());
                                                                    if (null != reverseRelations) {
                                                                        for(Relation reverseRelation : reverseRelations){
                                                                            blockRelations.put(reverseRelation.getRelationId(), reverseRelation.getRelationId());
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        } else {
                                                            continue;
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        blockPathDTO.setBlockLines(blockRelations);
        blockPathDTO.setBlockLocations(blockLocations);
        return blockPathDTO;
    }
}
