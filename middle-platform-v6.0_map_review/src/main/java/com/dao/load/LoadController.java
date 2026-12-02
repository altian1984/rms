package com.dao.load;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.dao.util.Constant;
import com.google.gson.reflect.TypeToken;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.entity.storage.Storage;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.message.MessagePub;
import com.dao.resource.service.StorageLockService;
import com.dao.storage.StorageService;
import com.dao.task.entity.VehicleTask;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 载具管理接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/load")
public class LoadController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private LoadService loadService;

    @Autowired
    private MessagePub messagePub;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private StorageService storageService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private StorageLockService storageLockService;

    @Autowired
    private MatrixMapService matrixMapService;

    /**
     * 查询载具类型
     * @return
     */
    @RequestMapping(value = "/getAllLoadType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadType> getAllLoadType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            Collection<LoadType> result = loadService.getAllLoadType(siteId);
            Collection<LoadType> newLoadTypeJson = Util.GSON.fromJson(Util.GSON.toJson(result), new TypeToken<Collection<LoadType>>() {
            }.getType());
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<LoadType> loadTypes = new ArrayList<>();
            for (LoadType loadType : newLoadTypeJson){
                loadType.setNameTranslation(loadService.getLoadTypeNameTranslation(loadType.getCode(),commonSiteMemory));
                loadType.setDescTranslation(loadService.getLoadTypeDescTranslation(loadType.getCode(),commonSiteMemory));
                loadTypes.add(loadType);
            }
            return new ResponseEntity(loadTypes, HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存载具类型
     * @param loadType
     * @return
     */
    @RequestMapping(value = "/saveLoadType", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadType> saveLoadType(@RequestBody LoadType loadType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        AssertUtils.checkMandatoryFailed(loadType, "loadType");
        AssertUtils.checkMandatoryFailed(loadType.getCode(), "code");
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            loadType.setSiteId(siteId);
            LoadType result = loadService.saveLoadType(loadType);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除载具类型
     * @return
     */
    @RequestMapping(value = "/deleteLoadType", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteLoadType(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            loadService.deleteLoadType(ids);
            return new ResponseEntity(ids,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存载具规格
     * @param loadSpecification
     * @return
     */
    @RequestMapping(value = "/saveLoadSpecification", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadSpecification> saveLoadSpecification(@RequestBody Object loadSpecification){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        AssertUtils.checkMandatoryFailed(loadSpecification, "loadSpecification");
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            LoadSpecification result = loadService.saveLoadSpecification(siteId,loadSpecification);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有载具规格
     * @return
     */
    @RequestMapping(value = "/getAllLoadSpecification", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadSpecification> getAllLoadSpecification(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            Map<String,LoadSpecification> result = loadService.getAllLoadSpecification(siteId);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for (LoadSpecification specification : result.values()){
                if (null != specification.getLoadTypeCode()) {
                    specification.setLoadTypeName(loadService.getLoadTypeNameTranslation(specification.getLoadTypeCode(),commonSiteMemory));
                }
                specification.setName(i18nService.getValueFromI18n(specification.getName()));
            }
            return new ResponseEntity(result.values(),HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除载具规格
     * @return
     */
    @RequestMapping(value = "/deleteLoadSpecification", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteLoadSpecification(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            loadService.deleteLoadSpecification(ids);
            return new ResponseEntity(ids,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }



    /**
     * 保存载具
     * @param load
     * @return
     */
    @RequestMapping(value = "/saveLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Load> saveLoad(@RequestBody Load load){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        AssertUtils.checkMandatoryFailed(load.getLoadSpecificationCode(), "loadSpecificationCode");
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            //现获取系统中载具数据
            load.setSiteId(siteId);
            List<Load> loadList = new ArrayList<>();
            loadList.add(load);
            List<Load> loads = loadService.saveLoad(loadList,true,true,false,siteId);
            saveLoadTaskRecord(siteId,load);
            return new ResponseEntity(loads,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有载具流转位置类型
     * @return
     */
    @RequestMapping(value = "/saveLoads", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveLoads(@RequestBody List<Load> loads){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<Load> results = new ArrayList<>();
            if(!CollectionUtils.isEmpty(loads)){
                results = loadService.saveLoad(loads,true,true,false,siteId);
                for(Load load : results){
                    saveLoadTaskRecord(siteId,load);
                }
            }
            return new ResponseEntity(results,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 模拟生成载具
     * @param simulationLoadParams
     * @return
     */
    @RequestMapping(value = "/addSimulationLoads", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Load> addSimulationLoads(@RequestBody SimulationLoadParams simulationLoadParams){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(simulationLoadParams.getLoadNum(), "loadNum");
        AssertUtils.checkMandatoryFailed(simulationLoadParams.getLoadSpecificationCode(), "loadSpecificationCode");
        try {
            simulationLoadParams.setSiteId(siteId);
            loadService.generateSimulationLoads(simulationLoadParams);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 模拟生成载具
     * @param simulationLoadParams
     * @return
     */
    @RequestMapping(value = "/generateSimulationLoads", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Load> generateSimulationLoads(@RequestBody SimulationLoadParams simulationLoadParams){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(simulationLoadParams.getLoadNum(), "loadNum");
        AssertUtils.checkMandatoryFailed(simulationLoadParams.getLoadSpecificationCode(), "loadSpecificationCode");
        try {
            simulationLoadParams.setSiteId(siteId);
            loadService.generateSimulationLoads(simulationLoadParams);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 获取所有载具 分页
     * @return
     */
    @RequestMapping(value = "/getAllLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadDTO> getAllLoad(@RequestBody LoadSearchParam loadSearchParam){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        loadSearchParam.setSiteId(siteId);
        try {
            PageResponseData<Load> result = loadService.getAllLoad(loadSearchParam);
            List<LoadDTO> loadDTOS = loadService.checkLoadIsNormal(siteId,result.getList());
            PageResponseData<LoadDTO> pageResponseData = new PageResponseData<>();
            pageResponseData.setContent(loadDTOS, result.getCurrentPage(), result.getSize(), result.getTotalElements(), result.getTotalPages());
            pageResponseData.setList(loadDTOS);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有载具 不分页
     * @return
     */
    @RequestMapping(value = "/getAllLoadWithoutPaging", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LoadDTO>> getAllLoadWithoutPaging(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<Load> result = loadService.getAllLoadWithoutPaging(siteId);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(!CollectionUtils.isEmpty(result)){
                for (Load load : result){
                    load.setTypeName(loadService.getLoadTypeNameTranslation(load.getType(),commonSiteMemory));
                    load.setLoadSpecificationName(loadService.getLoadModelNameTranslation(load.getLoadCode(),commonSiteMemory));
                }
            }
            List<LoadDTO> loadDTOS = loadService.checkLoadIsNormal(siteId,result);
            return new ResponseEntity(loadDTOS,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有载具 地图加载用 不分页
     * @return
     */
    @RequestMapping(value = "/getAllLoadForMap", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MonitorLoadDTO> getAllLoadForMap(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<MonitorLoadDTO> result = loadService.getAllLoadForMap(siteId);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 按查询条件查载具
     * @param loadSearchParam
     * @return
     */
    @RequestMapping(value = "/getLoadForMap", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LoadDTO>> getLoadForMap(@RequestBody LoadSearchParam loadSearchParam){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        loadSearchParam.setSiteId(siteId);
        List<Load> result = loadService.getLoadForMap(loadSearchParam);
        List<LoadDTO> loadDTOS = loadService.checkLoadIsNormal(siteId,result);
        return new ResponseEntity(loadDTOS,HttpStatus.OK);
    }

    /**
     * 批量删除载具
     * @return
     */
    @RequestMapping(value = "/deleteLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Load> deleteLoad(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<Load> loads = loadService.deleteLoad(ids,siteId);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<VehicleTask> tasks = commonSiteMemory.getAllExecuteTaskList();
            if(!CollectionUtils.isEmpty(loads)){
                loads.forEach(load -> {
                    String taskId = null;
                    String vehicleCode = null;
                    String vehicleType = null;
                    if(!CollectionUtils.isEmpty(tasks)){
                        List<VehicleTask> loadTasks = tasks.stream().filter(item->!CollectionUtils.isEmpty(item.getLoads()) && item.getLoads().contains(load.getLoadCode())).collect(Collectors.toList());
                        if(!CollectionUtils.isEmpty(loadTasks)){
                            taskId = loadTasks.get(0).getTaskId();
                            vehicleCode = loadTasks.get(0).getCurrentVehicleCode();
                            vehicleType = loadTasks.get(0).getVehicleType();
                        }
                    }
                    taskLogService.formatTaskLog(LogType.SYSTEM,taskId,vehicleCode,vehicleType,null,null,null,
                            siteId, TaskLogConstant.LOAD_CHANGE_LOG_ID,TaskLogConstant.LOAD_CHANGE_LOG_NAME,null,UserThreadLocalManager.getUserName(),null,load.getLoadCode(),null, LogLevel.INFO);
                });
            }
            return new ResponseEntity(ids,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 获取载具流转记录
     * @return
     */
    @RequestMapping(value = "/getLoadCirculationRecords", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadCirculationRecord> getLoadCirculationRecords(@RequestBody LoadCirculationSearchParam searchParam){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        searchParam.setSiteId(siteId);
        try {
            PageResponseData<LoadCirculationRecord> result = loadService.getLoadCirculation(searchParam);
            return new ResponseEntity(result,HttpStatus.OK);
        }catch (Exception e){
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 批量修改载具规格
     *
     */
    @RequestMapping(value = "/batchUpdateLoadSpecification", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchUpdateLoadSpecification(@RequestBody LoadSpecificationChangeDTO loadSpecificationChangeDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(loadSpecificationChangeDTO.getLoadIds(), "loadIds");
        AssertUtils.checkMandatoryFailed(loadSpecificationChangeDTO.getSpecificationCode(), "specificationCode");
        try {
            loadService.batchUpdateLoadSpecification(siteId,loadSpecificationChangeDTO);
            return new ResponseEntity(HttpStatus.OK);
        }catch (Exception e){
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 设置车载储位载具情况
     * @return
     */
    @RequestMapping(value = "/setVehicleContainers", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity setVehicleContainers(@RequestBody VehicleContainerDTO vehicleContainerDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleContainerDTO.setSiteId(siteId);
        loadService.setVehicleContainers(vehicleContainerDTO);
        return new ResponseEntity(HttpStatus.OK);
    }


    /**
     * 获取所有载具流转位置类型
     * @return
     */
    @RequestMapping(value = "/getAllLoadLocationType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllLoadLocationType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<LoadLocationType> list = Arrays.asList(LoadLocationType.values());
            Map<LoadLocationType,String> resultMap = new HashMap<>();
            list.forEach(item->{
                String key = MessageConstant.PLATFORM_RESOURCE_LOADLOCATIONTYPE + item.toString();
                String value = i18nService.getValueFromI18nByLanguage(key, UserThreadLocalManager.getUserLanguage());
                resultMap.put(item,value);
            });
            return new ResponseEntity(resultMap,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据载具ID获取载具详情
     *
     * @return
     */
    @RequestMapping(value = "/getLoadById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadDTO> getLoadById(@RequestParam("id") String loadUniqueId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Load load = commonSiteMemory.getLoadById(loadUniqueId);
            if(load != null){
                List<LoadDTO> loadDTOS = loadService.checkLoadIsNormal(siteId,Arrays.asList(load));
                if(!CollectionUtils.isEmpty(loadDTOS)){
                    return new ResponseEntity(loadDTOS.get(0), HttpStatus.OK);
                }
            }
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    public void saveLoadTaskRecord(Integer siteId,Load load){
        //现获取系统中载具数据
        String originalCellId = null;
        String originalSpecCode = null;
        Integer originalAngle = null;
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(load.getId()!=null){
            Load oldLoad = commonSiteMemory.getLoadById(load.getId());
            if(oldLoad!=null){
                originalCellId = oldLoad.getLocationId();
                originalSpecCode = oldLoad.getLoadSpecificationCode();
                originalAngle = oldLoad.getAngle();
            }
        }

        List<VehicleTask> tasks = commonSiteMemory.getAllExecuteTaskList();
        String taskId = null;
        String vehicleCode = null;
        String vehicleType = null;
        String vehicleModel = null;
        if(!CollectionUtils.isEmpty(tasks)){
            List<VehicleTask> loadTasks = tasks.stream().filter(item->!CollectionUtils.isEmpty(item.getLoads()) && item.getLoads().contains(load.getLoadCode())).collect(Collectors.toList());
            if(!CollectionUtils.isEmpty(loadTasks)){
                taskId = loadTasks.get(0).getTaskId();
                vehicleCode = loadTasks.get(0).getCurrentVehicleCode();
                vehicleType = loadTasks.get(0).getVehicleType();
                vehicleModel = loadTasks.get(0).getVehicleModel();
            }
        }
        if (null != taskId && !taskId.isEmpty()) {
            taskLogService.formatTaskLog(LogType.SYSTEM, taskId, vehicleCode, vehicleType, vehicleModel, null, null,
                    siteId, TaskLogConstant.LOAD_CHANGE_LOG_ID, TaskLogConstant.LOAD_CHANGE_LOG_NAME, null, UserThreadLocalManager.getUserName(),
                    TaskLogConstant.LOAD_CHANGE_LOG_DESCRIPTION, load.getLoadCode(), null, LogLevel.INFO,
                    originalCellId, load.getLocationId(), originalSpecCode, load.getLoadSpecificationCode(), originalAngle, load.getAngle());
        }
    }

    /**
     * 根据载具id获取在哪个储位的信息
     * @param loadCode
     * @param loadType
     * @return
     */
    @RequestMapping(value = "/getLoadByLoadCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoadOnStorageInfo> getLoadByLoadCode(@RequestParam String loadCode, @RequestParam String loadType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        LoadOnStorageInfo loadByLoadCode = loadService.getLoadByLoadCode(loadCode, loadType, siteId);
        return new ResponseEntity(loadByLoadCode, HttpStatus.OK);
    }


    /**
     * pda设置载具
     * @param pdaLoadDTO
     * @return
     */
    @RequestMapping(value = "/pdaSaveLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Load> pdaSaveLoad(@RequestBody PDALoadDTO pdaLoadDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(pdaLoadDTO.getLoadCode(),"loadCode");
        AssertUtils.checkMandatoryFailed(pdaLoadDTO.getLoadSpecificationCode(),"loadSpecificationCode");
        AssertUtils.checkMandatoryFailed(pdaLoadDTO.getStorageCode(),"storageCode");
        AssertUtils.checkMandatoryFailed(pdaLoadDTO.getStorageType(),"storageType");
        String loadCode = pdaLoadDTO.getLoadCode();
        LoadSpecification loadSpecification = loadService.getLoadSpecificationByCode(siteId,pdaLoadDTO.getLoadSpecificationCode());
        if(loadSpecification == null){
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RESOURCE_LOADSPECIFICATIONCODENOTEXIST,pdaLoadDTO.getLoadSpecificationCode());
        }
        String storageUniqueId = Util.createId(siteId,pdaLoadDTO.getStorageType(),pdaLoadDTO.getStorageCode());
        Storage storage = storageService.findStorageById(storageUniqueId);
        if(storage == null && !ParamType.GROUND.toString().equals(pdaLoadDTO.getStorageType())){
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RESOURCE_storageNotExist,pdaLoadDTO.getStorageCode(),pdaLoadDTO.getStorageType());
        }

        String locationId = null;
        if(storage != null){
            locationId = storage.getLocationId();
        }else if(ParamType.GROUND.toString().equals(pdaLoadDTO.getStorageType())){
            locationId = pdaLoadDTO.getStorageCode();
        }

        if(locationId == null){
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RESOURCE_storageNotExist,pdaLoadDTO.getStorageCode(),pdaLoadDTO.getStorageType());
        }

        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);

        if(layout == null){
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RESOURCE_storageNotExist,pdaLoadDTO.getStorageCode(),pdaLoadDTO.getStorageType());
        }

        SysCell sysCell = layout.getSysCellMap().get(locationId);

        if(sysCell == null){
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RESOURCE_storageNotExist,pdaLoadDTO.getStorageCode(),pdaLoadDTO.getStorageType());
        }

        String loadUniqueId = Util.createId(siteId,loadSpecification.getLoadTypeCode(),loadCode);
        Load load = new Load();
        load.setId(loadUniqueId);
        load.setLoadCode(loadCode);
        load.setLoadSpecificationCode(loadSpecification.getCode());
        if(pdaLoadDTO.getLoadAngle() == null){
            load.setAngle(0);
        }else{
            load.setAngle(pdaLoadDTO.getLoadAngle());
        }
        load.setStorageUniqueId(storageUniqueId);
        //现获取系统中载具数据
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(storageLockService.canLockStorageForTask(siteId,storageUniqueId,sysCell,UserThreadLocalManager.getUserName(),load.getLoadCode(),loadSpecification,load.getAngle()).getCode() == 0){
            try {
                load.setSiteId(siteId);
                List<Load> loadList = new ArrayList<>();
                loadList.add(load);
                List<Load> resultLoads = loadService.saveLoad(loadList,true,true,false,siteId);
                saveLoadTaskRecord(siteId,resultLoads.get(0));
                return new ResponseEntity(resultLoads,HttpStatus.OK);
            }catch (Exception e){
                storageLockService.unlockStoreCellsByLoad(siteId,loadUniqueId);
                rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
            }
        }else{
            List<String> useStorages = new ArrayList<>();
            useStorages.addAll(commonSiteMemory.getLoadStorageLockMap().keySet());
            useStorages.addAll(commonSiteMemory.getTaskStorageLockMap().keySet());
            List<String> restStorage = commonSiteMemory.getStorageMap().values().stream().filter(item -> {
                boolean existPod = useStorages.contains(item.getId());
                return !existPod;
            }).map(Storage::getCode).collect(Collectors.toList());
            throw new RMSException(ResultCode.FAILED.getCode(), "当前位置[{}]有任务或载具在使用,推荐可使用的储位{}!",locationId,Util.GSON.toJson(restStorage));
        }
    }

    /**
     * 获取可用储位
     * @param storageType
     * @return
     */
    @RequestMapping(value = "/getCanUseStorage", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> getCanUseStorage(@RequestParam String storageType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(storageType);
        //现获取系统中载具数据
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<String> useStorages = new ArrayList<>();
        useStorages.addAll(commonSiteMemory.getLoadStorageLockMap().keySet());
        useStorages.addAll(commonSiteMemory.getTaskStorageLockMap().keySet());
        List<String> restStorage = commonSiteMemory.getStorageMap().values().stream().filter(item -> {
            boolean existPod = useStorages.contains(item.getId());
            return !existPod && item.getStorageType().equals(storageType);
        }).map(Storage::getCode).collect(Collectors.toList());
        return new ResponseEntity<>(restStorage,HttpStatus.OK);
    }

    /**
     * 快捷接口删除载具
     * @param webHookMessage
     * @return
     */
    @RequestMapping(value = "/deleteLoads", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void deleteLoads(@RequestBody String webHookMessage){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        HashMap hashMap = JSON.parseObject(webHookMessage, HashMap.class);
        Object objectJson = hashMap.get("locationIds");
        Object deleteTime = hashMap.get("deleteTime");
        JSONArray jsonArray = new JSONArray((List<Object>) objectJson);
        JSONArray timeJsonArray = new JSONArray((List<Object>) deleteTime);
        List<Object> locationIds = new ArrayList<>();
        for (Object locationId : jsonArray){
            locationIds.add(locationId);
        }

        loadService.deleteLoads(locationIds, siteId, Long.valueOf(String.valueOf(timeJsonArray.get(0))));
        //return new ResponseEntity(ResultCode.SUCCESS.getCode(), HttpStatus.OK);
    }

    /**
     * 触发器触发接口模拟载具生成
     * @param generateLoadParam
     */
    @RequestMapping(value = "/generateLoad", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void generateLoad(@RequestBody String generateLoadParam){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        HashMap hashMap = JSON.parseObject(generateLoadParam, HashMap.class);
        Object locationIdJson = hashMap.get("locationIds");
        Object uniqueIdJson = hashMap.get("vehicleUniqueId");
        Object loadSpecificationCode = hashMap.get("loadSpecificationCode");
        JSONArray jsonArray = new JSONArray((List<Object>) locationIdJson);
        JSONArray vehicleJsonArray = new JSONArray((List<Object>) uniqueIdJson);
        JSONArray loadSpecificationCodeJsonArray = new JSONArray((List<Object>) loadSpecificationCode);
        List<Object> locationIds = new ArrayList<>();
        for (Object locationId : jsonArray){
            locationIds.add(locationId);
        }
        loadService.generateLoad(locationIds, siteId, String.valueOf(vehicleJsonArray.get(0)), String.valueOf(loadSpecificationCodeJsonArray.get(0)));
    }

    /**
     * 更新货架满载率
     * @param fullEfficiency
     * @param loadCode
     */
    @RequestMapping(value = "/updateLoadGoods", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public void updateLoadGoods(@RequestBody String fullEfficiency, String loadCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(fullEfficiency,"fullEfficiency");
        AssertUtils.checkMandatoryFailed(loadCode,"loadCode");
        loadService.updateLoadGoods(siteId, fullEfficiency, loadCode);
    }

    /**
     * 载具导入检查
     */
    @RequestMapping(value = "/checkImportLoads", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LoadImportDTO>> checkImportLoads(@RequestBody List<Load> loads){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<LoadImportDTO> loadImportDTOS = new ArrayList<>();
        if(!CollectionUtils.isEmpty(loads)){

            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<Load> currentLoads = commonSiteMemory.getAllLoads();



            List<Load> repeat = new ArrayList<>();

            List<Load> noLoadCode = new ArrayList<>();
            List<Load> noLoadSpecification = new ArrayList<>();
            List<Load> noLocation = new ArrayList<>();

            Map<String,String> loadModels = new HashMap<>();
            Map<String,Load> loadIds = new HashMap<>();
            for(Load load : loads){
                if(StringUtils.isEmpty(load.getLoadCode())){
                    noLoadCode.add(load);
                    continue;
                }
                if(StringUtils.isEmpty(load.getLoadSpecificationCode())){
                    noLoadSpecification.add(load);
                    continue;
                }
                if(StringUtils.isEmpty(load.getStorageUniqueId())){
                    noLocation.add(load);
                    continue;
                }
                String loadType = loadModels.get(load.getLoadSpecificationCode());
                if(StringUtils.isEmpty(loadType)){
                    LoadSpecification loadSpecification = loadService.getLoadSpecificationByCode(siteId,load.getLoadSpecificationCode());
                    if(loadSpecification == null){
                        noLoadSpecification.add(load);
                        continue;
                    }
                    loadType = loadSpecification.getLoadTypeCode();
                    loadModels.put(load.getLoadSpecificationCode(),loadType);
                }
                String loadUniqueId = Util.createId(siteId,loadType,load.getLoadCode());
                load.setId(loadUniqueId);
                if(loadIds.containsKey(loadUniqueId)){
                    repeat.add(load);
                    continue;
                }
                loadIds.put(loadUniqueId,load);
            }

            //系统中不存在的
            Map<String,Load> loadLocation = currentLoads.stream().filter(load -> !loadIds.containsKey(load.getId()) && load.getStorageUniqueId() != null).collect(Collectors.toMap(Load::getStorageUniqueId, Function.identity(),(k1,k2)->k1));

            Map<String,Load> newLocation = new HashMap<>();

            Map<String,Load> newLoad = new HashMap<>();
            Map<String,Load> updateLoad = new HashMap<>();
            Map<String,Load> systemUpdateLoad = new HashMap<>();

            Map<String,Load> conflict = new HashMap<>();
            Map<String,Load> systemConflict = new HashMap<>();
            Map<String,Load> importConflict = new HashMap<>();

            for(Map.Entry<String,Load> loadEntry : loadIds.entrySet()){

                String loadId = loadEntry.getKey();
                Load load = loadEntry.getValue();
                String locationId = load.getStorageUniqueId();

                long count = repeat.stream().filter(repeatLoad->repeatLoad.getId().equals(loadId)).count();
                if(count > 0){
                    //载具重复了
                    repeat.add(load);
                    continue;
                }

                //老的冲突
                Load sysLoad = loadLocation.get(locationId);
                if(sysLoad != null){
                    conflict.put(loadId,load);
                    systemConflict.put(loadId,sysLoad);
                    continue;
                }

                //新的冲突
                Load importLoad = newLocation.get(locationId);
                if(importLoad != null){
                    conflict.put(loadId,load);
                    importConflict.put(loadId,importLoad);

                    //清除
                    newLoad.remove(loadId);
                    updateLoad.remove(loadId);
                    systemUpdateLoad.remove(loadId);
                    continue;
                }

                //系统原本不存在-新增
                Load l = commonSiteMemory.getLoadById(loadId);
                if(l == null){
                    newLoad.put(loadId,load);
                }else{
                    updateLoad.put(loadId,load);
                    systemUpdateLoad.put(loadId,l);
                }
                newLocation.put(locationId,load);
            }



            LoadImportDTO addImportDTO = new LoadImportDTO();
            addImportDTO.setType("create");
            addImportDTO.setImportLoads(newLoad.values());
            loadImportDTOS.add(addImportDTO);

            LoadImportDTO updateImportDTO = new LoadImportDTO();
            updateImportDTO.setType("update");
            updateImportDTO.setImportLoads(updateLoad.values());
            updateImportDTO.setSystemLoads(systemUpdateLoad.values());
            loadImportDTOS.add(updateImportDTO);

            LoadImportDTO loadCodeNoExist = new LoadImportDTO();
            loadCodeNoExist.setType("noLoadCode");
            loadCodeNoExist.setImportLoads(noLoadCode);
            loadImportDTOS.add(loadCodeNoExist);

            LoadImportDTO loadModeNoExist = new LoadImportDTO();
            loadModeNoExist.setType("noLoadSpecification");
            loadModeNoExist.setImportLoads(noLoadSpecification);
            loadImportDTOS.add(loadModeNoExist);

            LoadImportDTO locationIdNoExist = new LoadImportDTO();
            locationIdNoExist.setType("noStorage");
            locationIdNoExist.setImportLoads(noLocation);
            loadImportDTOS.add(locationIdNoExist);

            LoadImportDTO conflictLoad = new LoadImportDTO();
            conflictLoad.setType("conflictLoad");
            conflictLoad.setImportLoads(conflict.values());
            conflictLoad.setSystemLoads(systemConflict.values());
            conflictLoad.setImportConflictLoads(importConflict.values());
            loadImportDTOS.add(conflictLoad);
        }
        return new ResponseEntity<>(loadImportDTOS,HttpStatus.OK);
    }
}
