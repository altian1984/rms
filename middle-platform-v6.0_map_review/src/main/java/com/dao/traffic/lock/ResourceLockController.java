package com.dao.traffic.lock;



import com.dao.charger.service.ChargerService;
import com.dao.common.ChargerStatusEnum;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.dto.*;
import com.dao.common.lock.*;
import com.dao.common.log.RMSLogService;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LockCell;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.resource.service.StorageLockService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.traffic.TrafficGeometricService;
import com.dao.translate.I18nService;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 资源锁管理
 *
 * @author：altian
 * @date: 2022/5/19
 */
@RestController
@Slf4j
@RequestMapping("/dao/resource/lock")
public class ResourceLockController {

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
    private TemporaryCellRepository temporaryCellRepository;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private ChargerService chargerService;

    private static String TEMP_VEHICLE_ID = "-1";

    @Autowired
    private I18nService i18nService;

    @Autowired
    private LoadService loadService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @Autowired
    private StorageLockService storageLockService;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    /**
     * 获取临时不可走点锁
     * @return
     */
    @GetMapping("/getTemporaryLockedCells")
    public ResponseEntity<Collection<TemporaryLockCellValue>> getTemporaryLockedCells(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            Map<String, TemporaryLockCellValue> temporaryLockCellValueMap = commonSiteMemory.getTemporaryLockCellValueMap();
            if (null != temporaryLockCellValueMap) {
                return new ResponseEntity<>(temporaryLockCellValueMap.values(), HttpStatus.OK);
            }
        }
        return new ResponseEntity<>(null, HttpStatus.OK);
    }

    /**
     * 删除临时不可走点
     *
     * @param temporaryLockCellValues
     * @return
     */
    @PostMapping("/deleteTemporaryCell")
    public ResponseEntity deleteTemporaryCell(@RequestBody List<TemporaryLockCellValue> temporaryLockCellValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(temporaryLockCellValues, "temporaryLockCellValues");
        String vehicleUniqueId;
        for (TemporaryLockCellValue temporaryLockCellValue : temporaryLockCellValues){
            vehicleUniqueId = temporaryLockCellValue.getVehicleUniqueId();
            if (null == vehicleUniqueId){
                vehicleUniqueId = TEMP_VEHICLE_ID;
            }
            temporaryCellRepository.deleteTemporaryCellBySiteIdAndAndVehicleUniqueIdAndLocationId(siteId, vehicleUniqueId, temporaryLockCellValue.getLocationId());
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if (null != commonSiteMemory) {
                commonSiteMemory.unlockTemporaryLockCell(temporaryLockCellValue.getLocationId());
            }
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 添加临时不可走点锁
     * @return
     */
    @RequestMapping(value = "/saveTemporaryCell", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveTemporaryCell(@RequestBody List<TemporaryLockCellValue> temporaryLockCellValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(temporaryLockCellValues, "temporaryLockCellValues");
        String vehicleUniqueId;
        for (TemporaryLockCellValue temporaryLockCellValue : temporaryLockCellValues){
            vehicleUniqueId = temporaryLockCellValue.getVehicleUniqueId();
            if (vehicleUniqueId==null){
                vehicleUniqueId = TEMP_VEHICLE_ID;
            }
            temporaryCellRepository.save(new TemporaryCell(siteId, vehicleUniqueId, temporaryLockCellValue.getLocationId()));
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if (null != commonSiteMemory) {
                commonSiteMemory.lockTemporaryLockCell(null, temporaryLockCellValue.getLocationId());
            }
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取充电桩锁
     * @return
     */
    @GetMapping("/getChargerLockedCell")
    public ResponseEntity<Collection<LockChargerValue>> getChargerLockedCell(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && null != commonSiteMemory.getChargerLockMap()) {
            return new ResponseEntity(commonSiteMemory.getChargerLockMap().values(), HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 充电桩解锁
     *
     * @param lockChargerValue
     * @return
     */
    @PostMapping(value = "/unlockCharger")
    public ResponseEntity unlockCharger(@RequestBody LockChargerValue lockChargerValue) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && null != lockChargerValue) {
            commonSiteMemoryService.unlockCharger(lockChargerValue.getChargerCode(),lockChargerValue.getVehicleCode(),lockChargerValue.getVehicleModel(),commonSiteMemory);
            chargerService.updateChargerStatus(lockChargerValue.getChargerCode(), ChargerStatusEnum.AVAILABLE);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询site的目标点锁
     *
     * @return
     */
    @RequestMapping(value = "/getTargetCellLockList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LockTargetCellValueDTO>> getTargetCellLockList(@RequestParam(required = false) String areaCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            Collection<LockCell> lockTargetCellValues = commonSiteMemory.getAllTargetCellValue().values();
            List<LockTargetCellValueDTO> lockTargetCellValueDTOS = new ArrayList<>();
            if (!CollectionUtils.isEmpty(lockTargetCellValues)){
                LockTargetCellValueDTO lockTargetCellValueDTO;
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                for (LockCell lockTargetCellValue : lockTargetCellValues){
                    SysCell cell = layout.getSysCellMap().get(lockTargetCellValue.getLocationId());
                    if(areaCode == null || (cell != null && areaCode.equals(cell.getAreaCode()))){
                        lockTargetCellValueDTO = new LockTargetCellValueDTO();
                        lockTargetCellValueDTO.setLockedTimestamp(lockTargetCellValue.getUpdateTs());
                        lockTargetCellValueDTO.setTaskId(lockTargetCellValue.getTaskId());
                        lockTargetCellValueDTO.setLocationId(lockTargetCellValue.getLocationId());
                        lockTargetCellValueDTO.setVehicleUniqueId(lockTargetCellValue.getVehicleUniqueId());
                        lockTargetCellValueDTOS.add(lockTargetCellValueDTO);
                    }
                }
            }
            return new ResponseEntity(lockTargetCellValueDTOS, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询site的目标点锁
     *
     * @return
     */
    @RequestMapping(value = "/getAllTargetLockCellList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Collection<LockCell>> getAllTargetLockCellList(@RequestParam(required = false) String areaCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            Collection<LockCell> lockTargetCellValues = commonSiteMemory.getAllTargetCellValue().values();
            if(areaCode != null){
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                return new ResponseEntity<>(lockTargetCellValues.stream().filter(lockCell -> {
                    SysCell cell = layout.getSysCellMap().get(lockCell.getLocationId());
                    if(cell != null && areaCode.equals(cell.getAreaCode())){
                        return true;
                    }
                    return false;
                }).collect(Collectors.toList()), HttpStatus.OK);
            }
            return new ResponseEntity(lockTargetCellValues, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询site的小车目标点锁
     *
     * @return
     */
    @RequestMapping(value = "/getVehicleTargetLockCellList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Collection<LockCell>> getVehicleTargetLockCellList(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            Collection<LockCell> lockTargetCellValues = commonSiteMemory.getAllVehicleCellValue().values();
            return new ResponseEntity(lockTargetCellValues, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    @RequestMapping(value = "/getVehicleTargetCellLockList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LockTargetCellDTO>> getVehicleTargetCellLockList(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            Collection<LockCell> lockTargetCellValues = commonSiteMemory.getAllVehicleCellValue().values();
            List<LockTargetCellDTO> lockTargetCellDTOS = new ArrayList<>();
            LockTargetCellDTO lockTargetCellDTO;
            if (!CollectionUtils.isEmpty(lockTargetCellValues)){
                for(LockCell lockTargetCellValue : lockTargetCellValues){
                    lockTargetCellDTO = new LockTargetCellDTO();
                    lockTargetCellDTO.setLocationId(lockTargetCellValue.getLocationId());
                    lockTargetCellDTO.setVehicleUniqueId(lockTargetCellValue.getVehicleUniqueId());
                    lockTargetCellDTO.setLockedTimestamp(lockTargetCellValue.getUpdateTs());
                    lockTargetCellDTO.setTaskId(lockTargetCellValue.getTaskId());
                    VehicleInfo vehicleInfoByCellId = commonSiteMemory.getVehicleInfoByLocationId(lockTargetCellValue.getLocationId());
                    if (vehicleInfoByCellId != null){
                        lockTargetCellDTO.setVehicleType(vehicleInfoByCellId.getVehicleType());
                        lockTargetCellDTO.setVehicleModel(vehicleInfoByCellId.getVehicleModel());
                        String translate = vehicleService.getVehicleTypeTranslate(vehicleInfoByCellId.getSiteId(), vehicleInfoByCellId.getVehicleType());
                        lockTargetCellDTO.setVehicleTypeName(translate);
                        lockTargetCellDTO.setVehicleCode(vehicleInfoByCellId.getVehicleCode());
                    }
                    lockTargetCellDTOS.add(lockTargetCellDTO);
                }
            }

            return new ResponseEntity(lockTargetCellDTOS, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 批量删除目标点锁
     *
     * @param lockTargetCellValues
     * @return
     */
    @RequestMapping(value = "/batchDeleteTargetCellLock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchDeleteTargetCellLock(@RequestBody List<LockTargetCellValue> lockTargetCellValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && null != lockTargetCellValues) {
            for (LockTargetCellValue lockTargetCellValue : lockTargetCellValues){
                if (!StringUtils.isEmpty(lockTargetCellValue.getTaskId())){
                    targetLocationLockService.unlockTargetLocationLockedByTask(siteId,lockTargetCellValue.getTaskId(),null);
                }else{
                    commonSiteMemory.getTargetCellValueMap().remove(lockTargetCellValue.getLocationId());
                }
                taskLogService.formatTaskLog(LogType.SYSTEM,lockTargetCellValue.getTaskId(),lockTargetCellValue.getVehicleCode(),lockTargetCellValue.getVehicleType(),null,null,null,
                        siteId, TaskLogConstant.LOCK_TASK_TARGET_DELETE_LOG_ID,TaskLogConstant.LOCK_TASK_TARGET_DELETE_LOG_NAME,null, UserThreadLocalManager.getUserName(),null,null,lockTargetCellValue.getLocationId(), LogLevel.WARN);
            }
        }
    }

    /**
     * 批量删除小车目标点锁
     *
     * @param lockTargetCellValues
     * @return
     */
    @RequestMapping(value = "/batchDeleteVehicleTargetCellLock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchDeleteVehicleTargetCellLock(@RequestBody List<LockTargetCellValue> lockTargetCellValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && null != lockTargetCellValues) {
            for (LockTargetCellValue lockTargetCellValue : lockTargetCellValues){
                if (!StringUtils.isEmpty(lockTargetCellValue.getVehicleUniqueId())) {
                    targetLocationLockService.unlockTargetCellByVehicleUniqueId(siteId,lockTargetCellValue.getVehicleUniqueId());
                } else if (StringUtils.isEmpty(lockTargetCellValue.getLocationId())) {
                    commonSiteMemory.getVehicleTargetCellMap().remove(lockTargetCellValue.getLocationId());
                }
            }
        }
    }

    /**
     * 查询存储点锁
     *
     * @return
     */
    @RequestMapping(value = "/getTaskStoreCellLockList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getTaskStoreCellLockList(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            return new ResponseEntity(commonSiteMemory.getTaskStorageLockMap().values(), HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询载具存储点锁
     *
     * @return
     */
    @RequestMapping(value = "/getLoadStoreCellLockList", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getLoadStoreCellLockList(@RequestBody(required = false) List<String> locationIds){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            return new ResponseEntity(commonSiteMemory.getLoadStorageLockMap().values().stream().filter(lockStoreCellValue -> lockStoreCellValue != null && (CollectionUtils.isEmpty(locationIds) || locationIds.contains(lockStoreCellValue.getLocationId()))).collect(Collectors.toList()), HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询载具任务锁
     *
     * @return
     */
    @RequestMapping(value = "/getLoadTaskLockList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LockLoadValue>> getLoadTaskLockList(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            List<LockLoadValue> lockLoadValues = new ArrayList<>();
            Iterator<Map.Entry<String, String>> entryIterator = commonSiteMemory.getLoadLockMap().entrySet().iterator();
            while (entryIterator.hasNext()) {
                Map.Entry<String, String> entry = entryIterator.next();
                LockLoadValue lockLoadValue = new LockLoadValue(entry.getKey(),null, null, entry.getValue());
                Load load = commonSiteMemory.getLoadById(entry.getKey());
                if(load != null){
                    lockLoadValue.setLoadCode(load.getLoadCode());
                    lockLoadValue.setLoadType(load.getType());
                }
                lockLoadValues.add(lockLoadValue);
            }
            return new ResponseEntity(lockLoadValues, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 批量删除pod任务锁
     * @param
     * @return
     */
    @RequestMapping(value = "/batchDeleteLoadTaskLock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchDeleteLoadTaskLock(@RequestBody List<LockLoadValue> lockLoadValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && null != lockLoadValues) {
            for (LockLoadValue lockLoadValue : lockLoadValues){
                commonSiteMemoryService.unLockLoadsByTaskId(lockLoadValue.getTaskId(),commonSiteMemory);
                taskLogService.formatTaskLog(LogType.SYSTEM,lockLoadValue.getTaskId(),null,null,null,null,null,
                        siteId, TaskLogConstant.LOCK_TASK_LOAD_DELETE_LOG_ID,TaskLogConstant.LOCK_TASK_LOAD_DELETE_LOG_NAME,null, UserThreadLocalManager.getUserName(),null,lockLoadValue.getLoadCode(),null,LogLevel.WARN);
            }
        }
    }

    /**
     * 查询小车任务锁
     * @return
     */
    @RequestMapping(value = "/getVehicleTaskLockList", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LockVehicleValueDTO>> getVehicleTaskLockList(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && null != commonSiteMemory.getVehicleLockerKeyMap()) {
            List<LockVehicleValueDTO> lockVehicleValueDTOS = new ArrayList<>();
            Iterator<Map.Entry<String, String>> entryIterator = commonSiteMemory.getVehicleLockerKeyMap().entrySet().iterator();
            LockVehicleValueDTO lockVehicleValueDTO;
            while (entryIterator.hasNext()) {
                Map.Entry<String, String> entry = entryIterator.next();
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(entry.getKey());
                if (null != vehicleInfo) {
                    lockVehicleValueDTO = new LockVehicleValueDTO();
                    lockVehicleValueDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                    lockVehicleValueDTO.setVehicleType(vehicleInfo.getVehicleType());
                    lockVehicleValueDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                    lockVehicleValueDTO.setVehicleUniqueId(entry.getKey());
                    lockVehicleValueDTO.setTaskId(entry.getValue());
                    String typeName = vehicleService.getVehicleTypeTranslate(vehicleInfo.getSiteId(), vehicleInfo.getVehicleType());
                    lockVehicleValueDTO.setVehicleTypeName(typeName);
                    lockVehicleValueDTOS.add(lockVehicleValueDTO);
                }
            }
            return new ResponseEntity(lockVehicleValueDTOS, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 批量删除小车任务锁
     * @param
     * @return
     */
    @RequestMapping(value = "/batchDeleteVehicleTaskLock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchDeleteVehicleTaskLock(@RequestBody List<LockVehicleValue> lockVehicleValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        if (null != commonSiteMemory && null != lockVehicleValues) {
            for (LockVehicleValue lockVehicleValue : lockVehicleValues){
                boolean flag = commonSiteMemory.unLockVehicleByTaskId(lockVehicleValue.getVehicleCode(),lockVehicleValue.getVehicleUniqueId(), lockVehicleValue.getTaskId());
                rmsLogService.trace(siteId, "任务[{}]解除小车[{}]锁[{}]", lockVehicleValue.getTaskId(), lockVehicleValue.getVehicleUniqueId(), flag);
                taskLogService.formatTaskLog(LogType.SYSTEM,lockVehicleValue.getTaskId(),lockVehicleValue.getVehicleCode(),lockVehicleValue.getVehicleType(),null,null,null,
                        siteId, TaskLogConstant.LOCK_TASK_VEHICLE_DELETE_LOG_ID,TaskLogConstant.LOCK_TASK_VEHICLE_DELETE_LOG_NAME,null, UserThreadLocalManager.getUserName(),null,null,null,LogLevel.WARN);
            }
        }
    }

    /**
     * 批量删除任务储位锁
     * @param
     * @return
     */
    @RequestMapping(value = "/batchDeleteStorageTaskLock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchDeleteStorageTaskLock(@RequestBody List<LockStoreCellValue> lockStoreCellValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        if (null != commonSiteMemory && null != lockStoreCellValues) {
            for (LockStoreCellValue lockStoreCellValue : lockStoreCellValues){
                if(lockStoreCellValue.getTaskId() != null){
                    storageLockService.unlockStoreCellsByTaskId(siteId,lockStoreCellValue.getTaskId(),Util.createId(siteId,lockStoreCellValue.getStorageType(),lockStoreCellValue.getStorageCode()));
                    taskLogService.formatTaskLog(LogType.SYSTEM,lockStoreCellValue.getTaskId(),null,null,null,null,null,
                            siteId, TaskLogConstant.LOCK_TASK_STORAGE_DELETE_LOG_ID,TaskLogConstant.LOCK_TASK_STORAGE_DELETE_LOG_NAME,null, UserThreadLocalManager.getUserName(),null,lockStoreCellValue.getLoadCode(),lockStoreCellValue.getStorageCode(),LogLevel.WARN);
                }else{
                    storageLockService.unlockStoreCellsByLoad(siteId,Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode()),Util.createId(siteId,lockStoreCellValue.getStorageType(),lockStoreCellValue.getStorageCode()));
                }
            }
        }
    }


    /**
     * 查询小车任务锁
     * @return
     */
    @RequestMapping(value = "/getAreaLock", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LockAreaDTO>> getAreaLock(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory && null != commonSiteMemory.getAreaLockMap()) {
            List<LockAreaDTO> lockAreaDTOS = new ArrayList<>();
            Iterator<LockAreaValue> entryIterator = commonSiteMemory.getAreaLockMap().values().iterator();
            LockAreaDTO lockAreaDTO;
            while (entryIterator.hasNext()) {
                LockAreaValue entry = entryIterator.next();
                lockAreaDTO = new LockAreaDTO();
                List<LockVehicleValueDTO> lockVehicleValueDTOs = entry.getVehicleUniqueIds().stream().map(vehicleUniqueId->{
                    LockVehicleValueDTO lockVehicleValueDTO = new LockVehicleValueDTO();
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                    if (null != vehicleInfo) {
                        lockVehicleValueDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                        lockVehicleValueDTO.setVehicleType(vehicleInfo.getVehicleType());
                        lockVehicleValueDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                        lockVehicleValueDTO.setVehicleUniqueId(vehicleUniqueId);
                        String typeName = vehicleService.getVehicleTypeTranslate(vehicleInfo.getSiteId(), vehicleInfo.getVehicleType());
                        lockVehicleValueDTO.setVehicleTypeName(typeName);
                    }
                    return lockVehicleValueDTO;
                }).collect(Collectors.toList());
                lockAreaDTO.setVehicles(lockVehicleValueDTOs);

                List<LockVehicleValueDTO> taskVehicleValueDTOs = entry.getTaskVehicleUniqueIds().keySet().stream().map(vehicleUniqueId->{
                    LockVehicleValueDTO lockVehicleValueDTO = new LockVehicleValueDTO();
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
                    if (null != vehicleInfo) {
                        lockVehicleValueDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                        lockVehicleValueDTO.setVehicleType(vehicleInfo.getVehicleType());
                        lockVehicleValueDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                        lockVehicleValueDTO.setVehicleUniqueId(vehicleUniqueId);
                        String typeName = vehicleService.getVehicleTypeTranslate(vehicleInfo.getSiteId(), vehicleInfo.getVehicleType());
                        lockVehicleValueDTO.setVehicleTypeName(typeName);
                        lockVehicleValueDTO.setTaskId(entry.getTaskVehicleUniqueIds().get(vehicleUniqueId));
                    }
                    return lockVehicleValueDTO;
                }).collect(Collectors.toList());
                lockAreaDTO.setVehicles(lockVehicleValueDTOs);
                lockAreaDTO.setTaskIds(taskVehicleValueDTOs);
                lockAreaDTO.setAreaCode(entry.getAreaCode());
            }
            return new ResponseEntity(lockAreaDTOS, HttpStatus.OK);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 批量删除小车任务锁
     * @param
     * @return
     */
    @RequestMapping(value = "/batchDeleteAreaLock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void batchDeleteAreaLock(@RequestBody List<LockAreaValue> lockAreaValues){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        if (null != commonSiteMemory && null != lockAreaValues) {
            for (LockAreaValue lockAreaValue : lockAreaValues){
                String areaCode = lockAreaValue.getAreaCode();
                if(areaCode != null){
                    if(!CollectionUtils.isEmpty(lockAreaValue.getTaskVehicleUniqueIds())){
                        for(String key : lockAreaValue.getTaskVehicleUniqueIds().keySet()){
                            commonSiteMemory.getAreaLockMap().get(areaCode).getTaskVehicleUniqueIds().remove(key);
                        }
                    }
                    if(!CollectionUtils.isEmpty(lockAreaValue.getVehicleUniqueIds())){
                        commonSiteMemory.getAreaLockMap().get(areaCode).getVehicleUniqueIds().removeAll(lockAreaValue.getVehicleUniqueIds());
                    }
                }
            }
        }
    }
}
