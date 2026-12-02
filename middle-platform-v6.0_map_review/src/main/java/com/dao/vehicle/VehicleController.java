package com.dao.vehicle;

import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertType;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.common.BasicConstant;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.lock.LockCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleHistory;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.ErrorStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.*;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.task.TaskService;
import com.dao.task.dto.VehicleTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.template.service.FormTemplateService;
import com.dao.util.AssertUtils;
import com.dao.util.Constant;
import com.dao.util.MatrixMapUtil;
import com.dao.util.Util;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.dto.*;
import com.dao.vehicle.service.AbstractServiceImpl;
import com.dao.vehicle.service.VehicleService;
import com.dao.vehicle.service.VehicleStatusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 小车接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/vehicle")
public class VehicleController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private AbstractServiceImpl abstractService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @Autowired
    private AlertCenterService alertCenterService;

    /**
     * 保存小车规格（add/edit）
     *
     * @param model
     * @return
     */
    @PostMapping("/saveVehicleModel")
    public ResponseEntity addVehicleModel(@RequestBody VehicleModelDTO model){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleService.saveVehicleModel(siteId,model);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询小车规格
     *
     * @param vehicleModelCodes
     * @return
     */
    @GetMapping("/findVehicleModel")
    public ResponseEntity<List<VehicleModel>> findVehicleModel(@RequestParam(required = false) List<String> vehicleModelCodes){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(vehicleService.findAllVehicleModel(siteId, vehicleModelCodes),HttpStatus.OK);
    }

    /**
     * 查询小车规格
     *
     * @param adapterType
     * @return
     */
    @GetMapping("/findVehicleModelByAdapterType")
    public ResponseEntity<List<VehicleModel>> findVehicleModelByAdapterType(@RequestParam(required = false) String adapterType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(vehicleService.findAllVehicleModelByAdapterType(siteId, adapterType),HttpStatus.OK);
    }

    /**
     * 删除小车规格
     * @param vehicleModelCodes
     * @return
     */
    @PostMapping("/deleteVehicleModels")
    public ResponseEntity deleteVehicleModels(@RequestBody List<String> vehicleModelCodes){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleService.deleteVehicleModel(siteId,vehicleModelCodes);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 小车发现
     * @param vehicleFindDTO
     * @return
     */
    @PostMapping("/findVehicle")
    public ResponseEntity findVehicle(@RequestBody VehicleFindDTO vehicleFindDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleFindDTO.setSiteId(siteId);
        vehicleService.findVehicle(vehicleFindDTO);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 小车发现
     * @param vehicleFindDTOs
     * @return
     */
    @PostMapping("/findVehicles")
    public ResponseEntity findVehicles(@RequestBody VehicleFindDTOs vehicleFindDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleFindDTOs.setSiteId(siteId);
        if(vehicleFindDTOs.getSize() == null || vehicleFindDTOs.getMapId() == null
                || vehicleFindDTOs.getVehicleModel() == null || "simulated_latent_amr".equals(vehicleFindDTOs.getVehicleModel())){
            throw new RMSException(ResultCode.FAILED.getCode(), "批量添加小车失败,参数异常!");
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(vehicleFindDTOs.getMapId());
        if(matrixMap == null || layout == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "批量添加小车失败,当前未有激活地图!");
        }
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleFindDTOs.getVehicleModel());
        if(vehicleModel == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "当前未有车型[{}]!",vehicleFindDTOs.getVehicleModel());
        }

        VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleModel.getVehicleType());
        if(vehicleType == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "当前未有车辆类型[{}]!",vehicleModel.getVehicleType());
        }
        //Boolean isLatent = vehicleType.getIsLatent();
        List<String> restCells = new ArrayList<>();
        List<RestCell> rests = MatrixMapUtil.getRestCellIdsByLogicId(matrixMap.getAreaCode(),null,layout,vehicleModel.getCode(),vehicleType.getCode());
        if(vehicleModel.getCanRestStorage() != null && vehicleModel.getCanRestStorage()){
            Iterator<LockStoreCellValue> lockStoreCellValueIterator = commonSiteMemory.getLoadStorageLockMap().values().iterator();
            while (lockStoreCellValueIterator.hasNext()){
                LockStoreCellValue lockStoreCellValue = lockStoreCellValueIterator.next();
                if(lockStoreCellValue != null && lockStoreCellValue.getLocationId() != null && ParamType.GROUND.toString().equals(lockStoreCellValue.getStorageType())){
                    String loadId = Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                    Load load = commonSiteMemory.getLoadById(loadId);
                    if(load != null){
                        LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
                        if(loadSpecification != null && loadSpecification.getEmptyVehicleRun() != null && loadSpecification.getEmptyVehicleRun() && vehicleModel.getSupportLoadModels() != null && vehicleModel.getSupportLoadModels().contains(loadSpecification.getCode())){
                            restCells.add(lockStoreCellValue.getLocationId());
                        }
                    }
                }
            }
        }

        if(CollectionUtils.isEmpty(restCells) && CollectionUtils.isEmpty(rests)){
            throw new RMSException(ResultCode.FAILED.getCode(), "当前地图未配置休息区!");
        }
        Integer angle = vehicleFindDTOs.getAngle();
        if(angle == null){
            angle = 0;
        }


        //全量添加时先注销小车防止小车内存出现问题
        if(vehicleFindDTOs.getIncrementStatus() == null || !vehicleFindDTOs.getIncrementStatus()){
            List<Vehicle> vehicles = vehicleService.findVehicleBySiteIdAndVehicleModel(siteId,vehicleModel.getCode());
            List<String> logoutVehicles = vehicles.stream().map(Vehicle::getId).collect(Collectors.toList());
            vehicleService.vehicleLogout(siteId,vehicleModel.getCode(),logoutVehicles);
        }

        int count = 0;
        int vehicleCode = 1;
        String vehicleUniqueId = Util.createId(siteId,vehicleModel.getCode(),vehicleCode);
        while (commonSiteMemory.getVehicleInfoMap().containsKey(vehicleUniqueId)){
            vehicleCode+=1;
            vehicleUniqueId = Util.createId(siteId,vehicleModel.getCode(),vehicleCode);
        }

        Boolean vehicleAngleStatus = vehicleFindDTOs.getVehicleAngleStatus();

        for(RestCell restCell : rests){
            if(count >= vehicleFindDTOs.getSize()){
                break;
            }
            if(!CollectionUtils.isEmpty(restCell.getRestLocations())){
                for(CellAngle cellAngle : restCell.getRestLocations()){
                    String locationId = cellAngle.getLocationId();
                    Integer vehicleAngle = cellAngle.getVehicleAngle();
                    Integer restAngle = angle;
                    if(vehicleAngle != null && vehicleAngleStatus != null && vehicleAngleStatus){
                        restAngle = vehicleAngle;
                    }
                    boolean flag = findVehicles(locationId,layout,matrixMap,siteId,vehicleUniqueId,String.valueOf(vehicleCode),vehicleAngleStatus,restAngle,vehicleModel);
                    if(flag){
                        count+=1;
                        if(count >= vehicleFindDTOs.getSize()){
                            break;
                        }
                        vehicleCode+=1;
                        vehicleUniqueId = Util.createId(siteId,vehicleModel.getCode(),vehicleCode);
                        while (commonSiteMemory.getVehicleInfoMap().containsKey(vehicleUniqueId)){
                            vehicleCode+=1;
                            vehicleUniqueId = Util.createId(siteId,vehicleModel.getCode(),vehicleCode);
                        }
                    }
                }
            }
        }

        if(count < vehicleFindDTOs.getSize()){
            for(String locationId : restCells){
                if(count >= vehicleFindDTOs.getSize()){
                    break;
                }
                boolean flag = findVehicles(locationId,layout,matrixMap,siteId,vehicleUniqueId,String.valueOf(vehicleCode),vehicleAngleStatus,angle,vehicleModel);
                if(flag){
                    count+=1;
                    vehicleCode+=1;
                    vehicleUniqueId = Util.createId(siteId,vehicleModel.getCode(),vehicleCode);
                    while (commonSiteMemory.getVehicleInfoMap().containsKey(vehicleUniqueId)){
                        vehicleCode+=1;
                        vehicleUniqueId = Util.createId(siteId,vehicleModel.getCode(),vehicleCode);
                    }
                }
            }
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    public boolean findVehicles(String locationId,Layout layout,MatrixMap matrixMap,Integer siteId,String vehicleUniqueId,String vehicleCode,Boolean vehicleAngleStatus,Integer angle,VehicleModel vehicleModel){
        Cell cell = MatrixMapUtil.getCellByMap(layout,matrixMap,null,locationId);
        if(cell == null){
            return false;
        }
        LockCell lockTargetCellValue = targetLocationLockService.getVehicleCellValue(siteId,locationId);
        if(lockTargetCellValue != null && !vehicleUniqueId.equals(lockTargetCellValue.getVehicleUniqueId())){
            return false;
        }
        try {
            if (vehicleAngleStatus != null && vehicleAngleStatus){
                Map<String, Object> additional = cell.getAdditional();
                if (!additional.isEmpty() && additional.containsKey(Constant.dao)){
                    Object dao = additional.get(Constant.dao);
                    Map<String, Object> synallCustomPropMap = (Map<String, Object>) dao;
                    Object vehicleAngle = synallCustomPropMap.get("vehicleAngle");
                    if (vehicleAngle != null) {
                        angle = Double.valueOf(String.valueOf(vehicleAngle)).intValue();
                    }
                }
            }
            VehicleStatusDTO vehicleStatusDTO = new VehicleStatusDTO();
            vehicleStatusDTO.setSiteId(siteId);
            vehicleStatusDTO.setCurrentNaviId(cell.getNaviId());
            vehicleStatusDTO.setLocationId(cell.getLocationId());
            vehicleStatusDTO.setAngle(angle);
            vehicleStatusDTO.setIsSimulator(true);
            vehicleStatusDTO.setX(cell.getX());
            vehicleStatusDTO.setY(cell.getY());
            vehicleStatusDTO.setVehicleType(vehicleModel.getVehicleType());
            vehicleStatusDTO.setVehicleModel(vehicleModel.getCode());
            vehicleStatusDTO.setVehicleCode(String.valueOf(vehicleCode));
            vehicleStatusDTO.setAreaCode(matrixMap.getAreaCode());
            vehicleStatusDTO.setMapId(matrixMap.getId());
            VehicleFindDTO vehicleFindDTO = new VehicleFindDTO();
            vehicleFindDTO.setSiteId(siteId);
            if(vehicleModel.getAdapterType() == null){
                vehicleFindDTO.setVehicleAdapter(BasicConstant.SIMULATOR);
            }else{
                vehicleFindDTO.setVehicleAdapter(vehicleModel.getAdapterType());
            }
            vehicleFindDTO.setIsSimulator(true);
            vehicleFindDTO.setVehicleStatusDTO(vehicleStatusDTO);
            vehicleService.findVehicle(vehicleFindDTO);
            return true;
        }catch (Exception e){
            rmsLogService.error(siteId, e, e.getMessage());
        }
        return false;
    }

    /**
     * 小车注册
     * @param vehicleRegisterDTOList
     * @return
     */
    @PostMapping("/vehicleRegister")
    public ResponseEntity<List<VehicleRegisterDTO>> vehicleRegister(@RequestBody List<VehicleRegisterDTO> vehicleRegisterDTOList){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<VehicleRegisterResultDTO> vehicleRegisterResultDTOList = vehicleService.vehicleRegister(siteId, vehicleRegisterDTOList);
        return new ResponseEntity(vehicleRegisterResultDTOList,HttpStatus.OK);
    }

    /**
     * 小车注销
     * @param vehicleRegisterDTOs
     * @return
     */
    @PostMapping("/vehicleLogout")
    public ResponseEntity<List<VehicleRegisterDTO>> vehicleLogout(@RequestBody List<VehicleRegisterDTO> vehicleRegisterDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<VehicleRegisterDTO> vehicleRegisterDTOList = new ArrayList<>();
        if(!CollectionUtils.isEmpty(vehicleRegisterDTOs)){
            for(VehicleRegisterDTO vehicleRegisterDTO : vehicleRegisterDTOs){
                if(!CollectionUtils.isEmpty(vehicleRegisterDTO.getVehicleUniqueIds())){
                    if(vehicleRegisterDTO.isForce()){
                        //有任务的也能注销
                        vehicleService.vehicleLogout(siteId,vehicleRegisterDTO.getVehicleModel(), vehicleRegisterDTO.getVehicleUniqueIds());
                    }else{
                        List<String> vehicleUniqueIds = new ArrayList<>();
                        List<String> taskVehicleUniqueIds = new ArrayList<>();
                        for (String vehicleUniqueId : vehicleRegisterDTO.getVehicleUniqueIds()) {
                            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                            String taskId = commonSiteMemory.getVehicleLockerKeyMap().get(vehicleUniqueId);
                            if (null != taskId) {
                                taskVehicleUniqueIds.add(vehicleUniqueId);
                            } else {
                                vehicleUniqueIds.add(vehicleUniqueId);
                            }
                        }
                        if (!CollectionUtils.isEmpty(vehicleUniqueIds)) {
                            vehicleService.vehicleLogout(siteId,vehicleRegisterDTO.getVehicleModel(), vehicleUniqueIds);
                        }
                        if (null != taskVehicleUniqueIds) {
                            vehicleRegisterDTO.setVehicleUniqueIds(taskVehicleUniqueIds);
                            vehicleRegisterDTOList.add(vehicleRegisterDTO);
                        }
                    }
                }
            }
        }
        if (CollectionUtils.isEmpty(vehicleRegisterDTOList)) {
            return new ResponseEntity(HttpStatus.OK);
        } else {
            return new ResponseEntity(vehicleRegisterDTOList, HttpStatus.OK);
        }
    }

    @GetMapping("/getVehicleInfo/{vehicleCode}/{vehicleModel}")
    public ResponseEntity getVehicleInfo(@PathVariable String vehicleCode,@PathVariable String vehicleModel){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
        return new ResponseEntity(vehicleInfo,HttpStatus.OK);
    }

    /**
     * 获取site的指定小车当前信息
     *
     * @return
     */
    @GetMapping("/getVehicle/{vehicleCode}/{vehicleModel}")
    public ResponseEntity<VehicleDetailDTO> getVehicle(@PathVariable("vehicleCode") String vehicleCode, @PathVariable("vehicleModel") String vehicleModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(abstractService.getVehicleDetailByVehicleCode(siteId, vehicleCode , vehicleModel), HttpStatus.OK);
    }

    /**
     * 获取site的小车当前信息
     *
     * @return
     */
    @GetMapping("/getAllVehicles")
    public ResponseEntity<List<VehicleDetailDTO>> getAllVehicles() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(abstractService.getVehicleDetail(siteId), HttpStatus.OK);
    }

    /**
     * 获取site已经注销小车的历史信息
     *
     * @return
     */
    @GetMapping("/getAllHistoryVehicles")
    public ResponseEntity<List<VehicleHistory>> getAllHistoryVehicles() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(vehicleService.getAllHistoryVehicles(siteId), HttpStatus.OK);
    }

    /**
     * 获取site的小车当前信息
     *
     * @return
     */
    @GetMapping("/getConnectingVehicles")
    public ResponseEntity<List<VehicleDetailDTO>> getConnectingVehicles() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(abstractService.getConnectingVehicles(siteId), HttpStatus.OK);
    }

    /**
     * 查询小车类型
     * @return
     */
    @GetMapping("/findAllVehicleType")
    public ResponseEntity findAllVehicleType(@RequestParam(required = false) String vehicleType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(vehicleService.getAllVehicleType(siteId,vehicleType),HttpStatus.OK);
    }

    /**
     * 查询适配器信息
     */
    @GetMapping("/findAllAdapter")
    public ResponseEntity findAllAdapter(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(vehicleService.findAllAdapter(),HttpStatus.OK);
    }

    /**
     * 保存小车模型
     * @return
     */
    @PostMapping("/saveVehicleType")
    public ResponseEntity saveVehicleType(@RequestBody VehicleType vehicleType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleType.setSiteId(siteId);
        VehicleType result = vehicleService.saveVehicleType(vehicleType);
        return new ResponseEntity(result,HttpStatus.OK);
    }

    /**
     * 批量保存小车模型
     * @return
     */
    @PostMapping("/batchSaveVehicleType")
    public ResponseEntity batchSaveVehicleType(@RequestBody List<VehicleType> vehicleTypes){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<VehicleType> results = new ArrayList<>();
        if(!CollectionUtils.isEmpty(vehicleTypes)){
            for(VehicleType vehicleType : vehicleTypes){
                VehicleType result = vehicleService.saveVehicleType(vehicleType);
                results.add(result);
            }
        }
        return new ResponseEntity(results,HttpStatus.OK);
    }

    /**
     * 删除小车模型
     *
     * @param id
     * @return
     */
    @PostMapping("/deleteVehicleType")
    public ResponseEntity deleteVehicleType(@RequestBody String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleService.deleteVehicleType(siteId,id);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 批量 进入/取消维护状态
     *
     * @return
     */
    @RequestMapping(value = "/maintain", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void maintain(@RequestBody VehicleMaintainDTO vehicleMaintainDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            if(vehicleMaintainDTO !=null && !CollectionUtils.isEmpty(vehicleMaintainDTO.getVehicleInfos())){
                vehicleMaintainDTO.getVehicleInfos().forEach(item->{
                    if(!StringUtils.isEmpty(item.getVehicleCode()) && !StringUtils.isEmpty(item.getVehicleModel())){
                        vehicleService.maintain(siteId,item.getVehicleCode(),item.getVehicleModel(),vehicleMaintainDTO.getDisable());
                        taskLogService.formatTaskLog(LogType.SYSTEM,"",item.getVehicleCode(),item.getVehicleType(),item.getVehicleModel(),null,null,
                                siteId, TaskLogConstant.MAINTAIN_LOG_ID,TaskLogConstant.MAINTAIN_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,null,null, LogLevel.INFO);
                    }
                });
            }
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "进入/取消维护状态失败:[{}]",e.getMessage());
        }
//        AGVTaskLogService.saveAGVTaskLog(null,siteId,agvId,null, LogType.SYSTEM,"latent.template.group.agvMainTain.name",null,"接口执行进入/取消维护状态操作", AlertItemLevel.INFO,null,null);
    }



    /**
     * 获取小车状态统计
     * @return
     */
    @RequestMapping(value = "/getVehicleStatusStatistics", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VehicleStatusStatisticsDTO> getVehicleStatusStatistics(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        VehicleStatusStatisticsDTO vehicleStatusStatisticsDTO = vehicleService.getVehicleStatusStatistics(siteId);
        return new ResponseEntity<>(vehicleStatusStatisticsDTO,HttpStatus.OK);
    }

    /**
     * 发送小车命令
     * @param vehicleCommandDTO
     */
    @RequestMapping(value = "/sendVehicleCommand", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void sendVehicleCommand(@RequestBody VehicleCommandDTO vehicleCommandDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleCommandDTO.setSiteId(siteId);
        vehicleService.sendVehicleCommand(vehicleCommandDTO);
    }

    /**
     * 发送小车即时动作
     * @param vehicleInstantActionDTO
     */
    @RequestMapping(value = "/sendVehicleInstantAction", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void sendVehicleInstantAction(@RequestBody VehicleInstantActionDTO vehicleInstantActionDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleInstantActionDTO.setSiteId(siteId);
        vehicleService.sendVehicleInstantAction(vehicleInstantActionDTO);
    }

    /**
     * 小车暂停
     * @param
     */
    @RequestMapping(value = "/vehiclePause", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void vehiclePause(@RequestBody VehicleInstantActionDTO vehicleInstantActionDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleInstantActionDTO.setSiteId(siteId);
        vehicleInstantActionDTO.setAction("suspend");
        vehicleService.sendVehicleInstantAction(vehicleInstantActionDTO);
    }

    /**
     * 小车恢复
     * @param
     */
    @RequestMapping(value = "/vehicleContinue", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void vehicleContinue(@RequestBody VehicleInstantActionDTO vehicleInstantActionDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleInstantActionDTO.setSiteId(siteId);
        vehicleInstantActionDTO.setAction("continue");
        vehicleService.sendVehicleInstantAction(vehicleInstantActionDTO);
    }

    /**
     * 退出错误状态
     * @return
     */
    @RequestMapping(value = "/exitErrorStatus",method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity exitErrorStatus(@RequestBody VehicleBaseDTO vehicleBaseDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(vehicleBaseDTO, "vehicleBaseDTO");
        AssertUtils.checkMandatoryFailed(vehicleBaseDTO.getVehicleCode(), "vehicleCode");
        if(vehicleBaseDTO.getVehicleModel() == null){
            throw new RMSException(ResultCode.PARAMETER_ERROR.getCode(),ResultCode.PARAMETER_ERROR.getDesc()
                    + String.format(", %s is null", "vehicleModel"));
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = null;
        if(vehicleBaseDTO.getVehicleModel() != null) {
            vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleBaseDTO.getVehicleCode(), vehicleBaseDTO.getVehicleModel());
        }
        if(vehicleWorkStatusDTO != null){
            vehicleWorkStatusDTO.setErrorStatus(ErrorStatus.NORMAL);
            commonSiteMemory.saveVehicleWorkStatus(vehicleWorkStatusDTO);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 退出错误状态 强制进入空闲状态
     * @return
     */
    @RequestMapping(value = "/forceStandBy",method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity forceStandBy(@RequestBody VehicleForceIdleDTO vehicleForceIdleDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(vehicleForceIdleDTO, "vehicleForceIdleDTO");
        rmsLogService.info(siteId, "接口调用小车[{}]强制进入Idle状态", vehicleForceIdleDTO.getVehicleType() + "-" + vehicleForceIdleDTO.getVehicleCode());
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleForceIdleDTO.getVehicleCode(),vehicleForceIdleDTO.getVehicleModel());
        if(vehicleInfo == null){
            throw new RMSException(ResultCode.PARAMETER_ERROR.getCode(),"操作失败,当前小车无内存信息!");
        }
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
        VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
        VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleForceIdleDTO.getVehicleCode(),vehicleForceIdleDTO.getVehicleModel());
        Integer vehicleErrorTimeout = formTemplateService.getParamValue(siteId, "All", "vehicleErrorTimeout", 120000);
        long timeInterval = System.currentTimeMillis() - vehicleInfo.getTimeStamp();
        String taskId = "";
        //如果超过了 离线告警时间 则不能置为空闲状态
        if (timeInterval < vehicleErrorTimeout || Boolean.TRUE.equals(vehicle.getIsSimulator())) {
            if(vehicleForceIdleDTO.getMaintainStatus()!=null && vehicleForceIdleDTO.getMaintainStatus()){
                vehicleService.maintain(siteId,vehicleForceIdleDTO.getVehicleCode(),vehicleForceIdleDTO.getVehicleModel(),true);
            }
            if (vehicleTask != null) {
                VehicleTaskDTO vehicleTaskDTO = new VehicleTaskDTO();
                List<String> list = new ArrayList<>();
                taskId = vehicleTask.getTaskId();
                list.add(taskId);
                vehicleTaskDTO.setTaskIdList(list);
                vehicleTaskDTO.setSiteId(siteId);
                vehicleTaskDTO.setIsForce(true);
                taskService.cancelTask(vehicleTaskDTO);
            }
            vehicleStatusService.goIntoVehicleStatusIdle(siteId, vehicleForceIdleDTO.getVehicleCode(), vehicleForceIdleDTO.getVehicleModel());
        }else{
            rmsLogService.debug(siteId,"当前小车[{}]退出不可用状态,小车实时消息更新时间[{}],当前时间[{}],已超过[{}],不进入空闲状态",vehicleForceIdleDTO.getVehicleCode(),vehicleInfo.getTimeStamp(),System.currentTimeMillis(),vehicleErrorTimeout);
        }
        taskLogService.formatTaskLog(LogType.SYSTEM,taskId,vehicleForceIdleDTO.getVehicleCode(),vehicleForceIdleDTO.getVehicleType(),vehicleForceIdleDTO.getVehicleModel(),null,null,
                siteId, TaskLogConstant.FORCE_STANDBY_LOG_ID,TaskLogConstant.FORCE_STANDBY_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,null,null,LogLevel.INFO);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 小车退出高温状态
     * @return
     */
    @RequestMapping(value = "/exitHighTemperature",method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity exitHighTemperature(@RequestBody VehicleForceIdleDTO vehicleForceIdleDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(vehicleForceIdleDTO, "vehicleForceIdleDTO");
        rmsLogService.info(siteId, "接口调用小车[{}]退出高温状态", vehicleForceIdleDTO.getVehicleType() + "-" + vehicleForceIdleDTO.getVehicleCode());

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleForceIdleDTO.getVehicleCode(),vehicleForceIdleDTO.getVehicleModel());
        if(vehicle!=null){
            vehicle.setIsHighTemperature(false);
            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleForceIdleDTO.getVehicleCode(),vehicleForceIdleDTO.getVehicleModel());
            if(vehicleWorkStatusDTO!=null){
                vehicleWorkStatusDTO.setIsHighTemperature(false);
            }
            //todo 不同小车对应不同的高温code
            AlertCenter alertCenter = alertCenterService.deleteAlertCenterItem(AlertType.VEHICLE_ALERT,vehicle.getVehicleCode(),null,"",vehicle.getVehicleType(),"7005",commonSiteMemory);
            if(alertCenter!=null){
                alertCenterRepository.save(alertCenter);
            }
            vehicleService.saveVehicle(vehicle);
            taskLogService.formatTaskLog(LogType.SYSTEM,"",vehicleForceIdleDTO.getVehicleCode(),vehicleForceIdleDTO.getVehicleType(),vehicleForceIdleDTO.getVehicleModel(),null,null,
                    siteId, TaskLogConstant.EXIT_HIGH_TEMPERATURE_LOG_ID,TaskLogConstant.EXIT_HIGH_TEMPERATURE_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,null,null,LogLevel.INFO);
            return new ResponseEntity(HttpStatus.OK);
        }else{
            throw new RMSException(ResultCode.FAILED.getCode(), "退出高温告警失败!");
        }
    }

    /**
     * 小车设置/取消自动充电
     * @return
     */
    @RequestMapping(value = "/autoCharge",method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity autoCharge(@RequestBody VehicleMaintainDTO vehicleMaintainDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            if(vehicleMaintainDTO !=null && !CollectionUtils.isEmpty(vehicleMaintainDTO.getVehicleInfos())){
                vehicleMaintainDTO.getVehicleInfos().forEach(item->{
                    if(!StringUtils.isEmpty(item.getVehicleCode()) && !StringUtils.isEmpty(item.getVehicleModel())){
                        vehicleService.autoCharge(siteId,item.getVehicleCode(),item.getVehicleModel(),vehicleMaintainDTO.getDisable());
                    }
                });
            }
            return new ResponseEntity(HttpStatus.OK);
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), "进入/取消自动充电失败:[{}]",e.getMessage());
        }
    }

//    /**
//     * 更新小车信号
//     * @param vehicleModelDTO
//     * @return
//     */
//    @PostMapping(value = "/updateVehicleModel", produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity updateVehicleModel(@RequestBody VehicleModelDTO vehicleModelDTO){
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        vehicleService.updateVehicleModel(siteId,vehicleModelDTO);
//        return new ResponseEntity<>(HttpStatus.OK);
//    }
//
//
//    /**
//     * 更新小车支持的载具规格
//     * @param vehicleRegisterDTO
//     * @return
//     */
//    @PostMapping(value = "/updateVehicleSupportLoad", produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity updateVehicleSupportLoad(@RequestBody VehicleRegisterDTO vehicleRegisterDTO){
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        vehicleService.updateVehicleSupportLoad(vehicleRegisterDTO);
//        return new ResponseEntity<>(HttpStatus.OK);
//    }

    /**
     * 修改小车工装模型
     *
     * @param toolingModelBinding
     * @return
     */
    @PostMapping("/updateToolingModel")
    public ResponseEntity<ResultDTO> updateToolingModel(@RequestBody VehicleToolingModelBindingDTO toolingModelBinding) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            vehicleService.updateToolingModel(siteId, toolingModelBinding);
            return new ResponseEntity<>(ResultDTO.success(), HttpStatus.OK);
        } catch (Exception e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "新增工装模型接口出错:[{}]", e.getMessage());
        }
    }

    /**
     * 查询小车适配器信息
     *
     * @return
     */
    @GetMapping("/findAllVehicleAdapter")
    public ResponseEntity<Map<String, String>> findAllVehicleAdapter(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(vehicleService.findAllVehicleAdapter(siteId),HttpStatus.OK);
    }
}
