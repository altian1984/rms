package com.dao.traffic;

import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.entity.lock.LockCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.MatrixMapService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.dto.MarkedRelation;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 路径锁格管理
 *
 * @author：altian
 * @date: 2022/5/12
 */
@RestController
@Component
@Slf4j
@RequestMapping("/dao/lock")
public class TrafficLockController {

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
    private MatrixMapService mapService;

    @Autowired
    private AutoResolveConflictService autoResolveConflictService;

    /**
     * 获取小车的路径锁格信息
     *
     * @param areaCode
     * @param vehicleCode
     * @param vehicleModel
     * @return
     */
    @GetMapping("/getLockedCellsByVehicleCode/{areaCode}/{vehicleCode}/{vehicleModel}")
    public ResponseEntity<List<LockCell>> getLockedCellsByVehicleCode(@PathVariable("areaCode") String areaCode,
                                                                  @PathVariable("vehicleCode") String vehicleCode,
                                                                  @PathVariable("vehicleModel") String vehicleModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<LockCell> lockedCells = null;
        try {
            GeometricSys3 geometricSys3 = trafficGeometricService.getGeometricSys(siteId, areaCode);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if (null != commonSiteMemory) {
                VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
                String id = Util.createId(siteId,model.getCode(), vehicleCode);
                lockedCells = geometricSys3.getLockCellsByVehicleUniqueId(id);
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询锁格出现异常[]!", Util.getExceptionInfo(e));
        }
        return new ResponseEntity<>(lockedCells, HttpStatus.OK);
    }


    /**
     * 批量获取小车的路径锁格信息
     *
     * @param uniqueIds 小车唯一ID列表 T_MUSHINY_SORTER_ADAPTER_A_1,T_MUSHINY_SORTER_ADAPTER_A_2
     *
     * @return
     */
    @GetMapping("/getLockCellsByUniqueIds")
    public ResponseEntity<List<LockCell>> getLockCellsByUniqueIds(@RequestParam("areaCode") String areaCode,
            @RequestParam("uniqueIds") List<String> uniqueIds) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<LockCell> lockedCells = new ArrayList<>();
        try {
            if (uniqueIds != null) {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                for (String uniqueId : uniqueIds) {
                    if (null == areaCode) {
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(uniqueId);
                        areaCode = vehicleInfo.getAreaCode();
                    }
                    GeometricSys3 geometricSys3 = trafficGeometricService.getGeometricSys(siteId, areaCode);
                    List<LockCell> vehicleLockedCells = geometricSys3.getLockCellsByVehicleUniqueId(uniqueId);
                    if (CollectionUtils.isNotEmpty(vehicleLockedCells)) {
                        lockedCells.addAll(vehicleLockedCells);
                    }
                    if(null != commonSiteMemory.nextLockCell){
                        Iterator<Map.Entry<String, Map<String,List<LockCell>>>> entryIterator = commonSiteMemory.nextLockCell.entrySet().iterator();
                        while (entryIterator.hasNext()) {
                            Map.Entry<String, Map<String,List<LockCell>>> entry = entryIterator.next();
                            if (entry.getValue() != null && entry.getValue().containsKey(areaCode)) {
                                Iterator<LockCell> lockCellIterator = entry.getValue().get(areaCode).iterator();
                                while (lockCellIterator.hasNext()) {
                                    LockCell lockCell = lockCellIterator.next();
                                    lockCell.setNextLock(true);
                                    lockedCells.add(lockCell);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询锁格出现异常[]!", Util.getExceptionInfo(e));
        }
        return new ResponseEntity<>(lockedCells, HttpStatus.OK);
    }


    /**
     * 获取逻辑区的路径锁格信息
     *
     * @param areaCode
     * @return
     */
    @GetMapping("/getAllLockedCells/{areaCode}")
    public ResponseEntity<List<LockCell>> getAllLockedCells(@PathVariable("areaCode") String areaCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        GeometricSys3 geometricSys3 = trafficGeometricService.getGeometricSys(siteId, areaCode);

        return new ResponseEntity<>(geometricSys3.getAllLockedCells(), HttpStatus.OK);
    }

    /**
     * 根据点位获取路径锁格的小车
     *
     * @param areaCode
     * @param locationId
     * @return
     */
    @GetMapping("/getVehicleByLockedCell/{areaCode}/{locationId}")
    public ResponseEntity<LockCell> getVehicleByLockedCell(@PathVariable("areaCode") String areaCode, @PathVariable("locationId") String locationId) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        GeometricSys3 geometricSys = trafficGeometricService.getGeometricSys(siteId, areaCode);
        if (null != geometricSys) {
            List<LockCell> lockCells = geometricSys.getAllLockedCells();
            if (CollectionUtils.isNotEmpty(lockCells) && null != locationId) {
                for (LockCell lockCell : lockCells) {
                    if (locationId.equals(lockCell.getLocationId())) {
                        return new ResponseEntity<>(lockCell, HttpStatus.OK);
                    }
                }
            }
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 重置小车的路径锁格
     *
     * 保留自身所在格子的锁，其他的锁格都删除
     *
     * @param areaCode
     * @param vehicleCode
     * @param vehicleModel
     */
    @GetMapping("/resetLockedCellByVehicleCode/{areaCode}/{vehicleCode}/{vehicleModel}")
    public void resetLockedCellByVehicleCode(@PathVariable("areaCode") String areaCode, @PathVariable("vehicleCode") String vehicleCode,
                                         @PathVariable("vehicleModel") String vehicleModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            String uniqueId = Util.createId(siteId,vehicleModel, vehicleCode);
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
            if (null != vehicleInfo) {
                GeometricSys3 geometricSys = trafficGeometricService.getGeometricSys(siteId, areaCode);
                geometricSys.resetLockedCellByVehicleUniqueId(uniqueId, vehicleInfo.getCurrentNaviId());
            }
        }
    }

    /**
     * 删除小车锁格
     *
     * 小车的锁格都删除
     *
     * @param areaCode
     * @param vehicleUniqueId
     */
    @GetMapping("/removeLockByVehicleUniqueId/{areaCode}/{vehicleUniqueId}")
    public void removeLockByVehicleUniqueId(@PathVariable("areaCode") String areaCode, @PathVariable("vehicleUniqueId") String vehicleUniqueId) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if (null != areaCode && null != vehicleUniqueId) {
            trafficGeometricService.removeVehicle(siteId, areaCode, vehicleUniqueId);
        }
    }

    /**
     * 删除点位锁格
     *
     * 点位的锁格都删除
     *
     * @param locationId
     */
//    @GetMapping("/removeLockByLocationId/{locationId}")
//    public void removeLockByVehicleUniqueId(@PathVariable("locationId") String locationId) {
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        if (null != locationId) {
//            MatrixMap matrixMap = mapService.getActiveMapBySite(siteId);
//            if (null != matrixMap && null != matrixMap.getSysCellMap()) {
//                Map<String, Cell> cellMap = matrixMap.getSysCellMap().get(locationId);
//                if (null != cellMap && !cellMap.isEmpty()) {
//                    Iterator<Map.Entry<String, Cell>> iterator = cellMap.entrySet().iterator();
//                    while (iterator.hasNext()) {
//                        Map.Entry<String, Cell> cCell = iterator.next();
//                        if (null != cCell) {
//                            Cell cell = cCell.getValue();
//                            if (null != cell) {
//                                trafficGeometricService.removeVehicle(siteId, cell.getLogicId(), locationId);
//                                return;
//                            }
//                        }
//                    }
//                }
//            }
//
//        }
//    }

    /**
     * 通道标记的小车的路径
     *
     *
     * @param vehicleCode
     * @param vehicleModel
     */
    @GetMapping("/getVehiclePreLockedPath/{vehicleCode}/{vehicleModel}")
    public ResponseEntity<Map<String, MarkedRelation>> resetLockedCellByVehicleCode(@PathVariable("vehicleCode") String vehicleCode,
                                                                                  @PathVariable("vehicleModel") String vehicleModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            String uniqueId = Util.createId(siteId, vehicleModel, vehicleCode);
            if (null != commonSiteMemory.vehiclePreLockedMap) {
                new ResponseEntity<>(commonSiteMemory.vehiclePreLockedMap.get(uniqueId), HttpStatus.OK);
            }
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 通道标记的小车的路径
     *
     */
    @GetMapping("/getAllPreLockedPath")
    public ResponseEntity<Map<String, Map<String, MarkedRelation>>> resetLockedCellByVehicleCode() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            return new ResponseEntity<>(commonSiteMemory.vehiclePreLockedMap, HttpStatus.OK);
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 获取电梯锁
     *
     */
    @GetMapping("/getElevatorLock")
    public ResponseEntity<Map<String, String>> getElevatorLocks() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(trafficGeometricService.elevatorLockMap, HttpStatus.OK);
    }

    /**
     * 解除电梯锁
     *
     */
    @PostMapping("/unlockElevator")
    public ResponseEntity<String> unlockElevator(@RequestBody String elevatorCode) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        trafficGeometricService.unlockElevator(siteId, elevatorCode);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}