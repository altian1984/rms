package com.dao.load;

import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.webhook.entity.WebHookMessage;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.DaoPubMonitorTopic;
import com.dao.common.topic.WebHookTopic;
import com.dao.entity.action.ParamType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.*;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.resource.dto.ResourceGroupDTO;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.resource.service.ResourceGroupService;
import com.dao.resource.service.StorageLockService;
import com.dao.storage.StorageRepository;
import com.dao.task.entity.VehicleTask;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.adapter.SimulatorService;
import com.dao.webhook.dto.LoadChangePushDTO;
import com.dao.webhook.eventhanlder.RMSEventBus;
import com.dao.webhook.service.MessagePushDispatcher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;
import java.util.stream.Collectors;

@Service
@Slf4j
public class LoadService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private StorageRepository storageRepository;

    @Autowired
    private MessagePub messagePub;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    ApplicationContext context;

    @Autowired
    private LoadCirculationRecordRepository loadCirculationRecordRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private RMSEventBus rmsEventBus;

    @Autowired
    private AdapterVehicleService adapterVehicleService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private LoadTypeRepository loadTypeRepository;

    @Autowired
    private LoadInterfaceImpl loadInterfaceImpl;

    @Autowired
    private MessagePushDispatcher messagePushDispatcher;

    @Autowired
    private StorageLockService storageLockService;

    private Map<String, String> loadCodeMap = new NullSafeConcurrentMap<>();

    public LoadInterface loadInterface(String loadType) {
        Map<String, LoadInterface> loadInterfaceMap = SpringUtil.getApplicationContext().getBeansOfType(LoadInterface.class);
        if (CollectionUtils.isEmpty(loadInterfaceMap) || loadInterfaceMap.size() <= 1) {
            throw new RMSException(ResultCode.FAILED.getCode(), "当前没有载具类型插件！");
        }
        LoadInterface loadInterface;
        try {
            if (loadType != null) {
                loadInterface = SpringUtil.getBean(Constant.LOAD_TYPE_SERVICE + loadType, LoadInterface.class);
            } else {
                loadInterface = loadInterfaceImpl;
            }
        } catch (Exception e) {
            loadInterface = loadInterfaceImpl;
        }
        if(loadInterface == null){
            loadInterface = loadInterfaceImpl;
        }
        return loadInterface;
    }

    public LoadType saveLoadType(LoadType loadType) {
        if (loadType == null || loadType.getCode() == null || loadType.getSiteId() == null) {
            return loadType;
        }
        String id = Util.createId(loadType.getSiteId(), loadType.getCode());
        loadType.setId(id);
        LoadType result = loadInterface(loadType.getCode()).saveLoadType(loadType);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(result.getSiteId());
        commonSiteMemory.getLoadTypeMap().put(result.getCode(), result);
        return result;
    }

    public void deleteLoadType(List<String> ids) {
        if (ids == null) {
            return;
        }
        List<LoadType> loadTypes = loadTypeRepository.findByIdIn(ids);
        if (!CollectionUtils.isEmpty(loadTypes)) {
            for (LoadType loadType : loadTypes) {
                if (loadType != null && loadType.getCode() != null) {
                    String code = loadType.getCode();
                    if (!GlobalMemory.loadTypeMap.containsKey(code)) {
                        Map<String,LoadSpecification> loadSpecifications = getLoadSpecificationByLoadType(loadType.getSiteId(),loadType.getCode());
                        if (!CollectionUtils.isEmpty(loadSpecifications)) {
                            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_LOADTYPE_HASRELATIONLOAD);
                        }
                    }
                    loadInterface(loadType.getCode()).deleteLoadType(loadType);
                    if (loadType.getSiteId() != null && loadType.getCode() != null) {
                        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(loadType.getSiteId());
                        commonSiteMemory.getLoadTypeMap().remove(loadType.getCode());
                    }
                }

            }
        }

    }

    /**
     * 获取所有载具类型
     *
     * @return
     */

    public Collection<LoadType> getAllLoadType(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return commonSiteMemory.getAllLoadType().values();
    }


    /**
     * 保存载具规格
     *
     * @param obj
     * @return
     */
    public LoadSpecification saveLoadSpecification(Integer siteId,Object obj) {
        if(obj == null){
            return null;
        }
        LoadSpecification loadSpecification = Util.GSON.fromJson(Util.GSON.toJson(obj),LoadSpecification.class);
        if (loadSpecification.getLoadTypeCode() == null) return null;
        LoadSpecification result = loadInterface(loadSpecification.getLoadTypeCode()).saveLoadSpecification(siteId,obj);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.getLoadSpecificationMap().put(result.getCode(),result);
        return result;
    }

    /**
     * 获取所有载具规格
     *
     * @return
     */
    public Map<String,LoadSpecification> getAllLoadSpecification(Integer siteId) {
        return getLoadSpecificationByLoadType(siteId,null);
    }

    /**
     * 根据载具类型获取载具规格
     *
     * @param loadTypeCode
     * @return
     */
    public Map<String,LoadSpecification> getLoadSpecificationByLoadType(Integer siteId,String loadTypeCode) {
        Map<String,LoadSpecification> loadSpecifications = new HashMap<>();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for(LoadSpecification loadSpecification : GlobalMemory.loadSpecificationMap.values()){
            if(loadTypeCode == null || loadTypeCode.equals(loadSpecification.getLoadTypeCode())){
                loadSpecifications.put(loadSpecification.getCode(),loadSpecification);
            }
        }
        for(LoadSpecification loadSpecification : commonSiteMemory.getLoadSpecificationMap().values()){
            if(loadTypeCode == null || loadTypeCode.equals(loadSpecification.getLoadTypeCode())){
                loadSpecifications.put(loadSpecification.getCode(),loadSpecification);
            }
        }

        return loadSpecifications;
    }

    /**
     * 批量删除载具规格
     *
     * @param ids
     */
    public void deleteLoadSpecification(List<String> ids) {
        List<LoadSpecification> specifications = loadSpecificationRepository.findByIdIn(ids);
        if (!CollectionUtils.isEmpty(specifications)) {
            Map<String, List<String>> deleteIds = new HashMap<>();
            for (LoadSpecification specification : specifications) {
                String specCode = specification.getCode();
                List<Load> loadList = loadRepository.findAllBySiteIdAndLoadSpecificationCode(specification.getSiteId(),specCode);
                if (!CollectionUtils.isEmpty(loadList)) {
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_LOADSPECIFICATION_HASRELATIONLOAD);
                }
                List<String> deletes = deleteIds.get(specification.getLoadTypeCode());
                if (CollectionUtils.isEmpty(deletes)) {
                    deletes = new ArrayList<>();
                }
                deletes.add(specification.getId());
                deleteIds.put(specification.getLoadTypeCode(), deletes);
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(specification.getSiteId());
                commonSiteMemory.getLoadSpecificationMap().remove(specCode);
            }
            if (!CollectionUtils.isEmpty(deleteIds)) {
                for (Map.Entry<String, List<String>> entry : deleteIds.entrySet()) {
                    loadInterface(entry.getKey()).deleteLoadSpecification(entry.getValue());
                }
            }
        }
    }

    /**
     * 保存载具
     *
     * @return
     */
    public List<Load> saveLoad(List<Load> loadList, Boolean lockFlag, Boolean pushFlag, Boolean withTask, Integer siteId) {
        if (CollectionUtils.isEmpty(loadList)) return null;
        Map<String, List<Load>> saveList = new HashMap<>();
        if (lockFlag == null) {
            lockFlag = true;
        }
        if (pushFlag == null) {
            pushFlag = true;
        }
        Boolean finalLockFlag = lockFlag;
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (layout == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "更新载具失败,当前未有激活地图!");
        }
        String task = null;
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for(Load load : loadList){
            //rmsLogService.trace(load.getSiteId(), "更新载具,开始保存载具[{}]信息[{}]",load.getId(),load);
            //更新载具规格
            load.setSiteId(siteId);
            String loadSpecificationCode = load.getLoadSpecificationCode();
            LoadSpecification loadSpecification = getLoadSpecificationByCode(siteId,loadSpecificationCode);
            if(loadSpecification != null){
                load.setType(loadSpecification.getLoadTypeCode());
                load.setTemplate(loadSpecification.getTemplate());
            }else{
                continue;
            }
            //todo 其他类型的 储位
            String storageUniqueId = load.getStorageUniqueId();
//            if(storageCode == null){
//                rmsLogService.debug(siteId,"添加载具[{}]失败,未设置储位!",load.getLoadCode());
//                return;
//            }
            SysCell locationCell = null;
            String locationId = load.getLocationId();
            Storage storage = commonSiteMemory.getStorageById(storageUniqueId);
            if (storage == null) {
                //未有给的储位
                //查看是否是点位
                if (storageUniqueId != null && storageUniqueId.contains(ParamType.GROUND.toString())) {
                    if (locationId == null) {
                        int index = storageUniqueId.indexOf(ParamType.GROUND.toString());
                        locationId = storageUniqueId.substring(1 + index + ParamType.GROUND.toString().length());
                    }

                    locationCell = layout.getSysCellMap().get(locationId);
//                    if(CollectionUtils.isEmpty(locationCell)){
//                        rmsLogService.debug(siteId,"更新载具[{}]失败，当前激活地图未找到点位[{}]",load.getLoadCode(),locationId);
//                        return;
//                    }
                    if (locationCell != null) {
                        load.setY(locationCell.getY());
                        load.setX(locationCell.getX());
                    }
                } else {
                    //rmsLogService.debug(siteId,"更新载具[{}]失败，当前未找到储位[{}]",load.getLoadCode(),storageCode);
                    //return;
                }
            } else {
                locationId = storage.getLocationId();
                locationCell = layout.getSysCellMap().get(locationId);
            }
            if (locationId == null) {
                locationId = load.getLocationId();
            }
            if (locationId == null && storageUniqueId == null) {
                //rmsLogService.debug(siteId,"添加载具[{}]失败,储位[{}]未找到取载具点!",load.getLoadCode(),storageCode);
                continue;
            }
            load.setLocationId(locationId);
            if(locationCell != null){
                load.setAreaCode(locationCell.getAreaCode());
            }
            //修改货架 新增货架
            String id = Util.createId(load.getSiteId(), loadSpecification.getLoadTypeCode(), load.getLoadCode());
            load.setId(id);
            Load memoryLoad = null;
            if (load.getId() != null) {
                memoryLoad = commonSiteMemory.getLoadById(load.getId());
                if (memoryLoad != null) {
                    //判断载具是否在小车上 如果在小车上则 需要删除小车容器上的载具
                    //如果载具在车上 设置货架 目前认为载具从车上弄走
                    VehicleInfo vehicleInfo = commonSiteMemory.getVehicleByLoadUniqueId(load.getId());
                    if (vehicleInfo != null) {
                        //如果是接口调用 人为设置货架
                        if (!CollectionUtils.isEmpty(vehicleInfo.getContainers()) && !withTask) {
                            rmsLogService.debug(load.getSiteId(), "设置载具[{}]到地面,当前载具在小车[{}]容器上,操作人:[{}]",
                                    load.getId(), vehicleInfo.getVehicleCode(), UserThreadLocalManager.getUserName());

                            List<Container> containers = new ArrayList<>();
                            for (Container container : vehicleInfo.getContainers()) {
                                if (container != null && container.getLoadUniqueId().equals(load.getId())) {
                                    container.setLoadUniqueId(null);
                                    container.setLoadCode("0");
                                    container.setLoadAngle(0);
                                    containers.add(container);
                                }
                            }
                            Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                            VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                            SimulatorService simulatorService = adapterVehicleService.getSimulatorService(vehicleModel.getAdapterType(vehicle));
                            simulatorService.setVehicleContainerLoads(siteId, vehicleModel.getCode(), vehicle.getVehicleCode(), containers);
                        }
                    }
                    if (load.getDisabled() == null) {
                        load.setDisabled(memoryLoad.getDisabled());
                    }
                    load.setCreateTime(memoryLoad.getCreateTime());
                    load.setCreatedByUser(memoryLoad.getCreatedByUser());
                }
                load.setUpdateTime(LocalDateTime.now());
                load.setUpdatedByUser(UserThreadLocalManager.getUserName());
            }
            //载具流转记录 无任务流转，用户自己设置货架等

            //todo 其他类型 定义storeCodel

            List<Load> loads = saveList.get(load.getType());
            if (CollectionUtils.isEmpty(loads)) {
                loads = new ArrayList<>();
            }
            loads.add(load);
            saveList.put(load.getType(), loads);
        }
        if (siteId != null) {
            rmsLogService.trace(siteId, "更新载具,开始保存载具信息[{}]", JsonUtils.toJson(saveList));
        }
        List<Load> results = new ArrayList<>();
        if (!CollectionUtils.isEmpty(saveList)) {
            for (Map.Entry<String, List<Load>> entry : saveList.entrySet()) {
                List<Load> saves = null;
                try {
                    saves = loadInterface(entry.getKey()).saveLoads(entry.getValue());
                } catch (Exception e) {
                    rmsLogService.error(siteId, "保存载具出现异常:{}", Util.getExceptionInfo(e));
                }
                if (!CollectionUtils.isEmpty(saves)) {
                    results.addAll(saves);
                }
            }
        }
        if(!CollectionUtils.isEmpty(results)){
            for (Load item : results) {
                String locationId = item.getLocationId();
                String storageUniqueId = item.getStorageUniqueId();
                Storage storage = commonSiteMemory.getStorageById(storageUniqueId);
                SysCell locationCell = layout.getSysCellMap().get(locationId);
                String storageType = null;
                if (storage == null) {
                    //未有给的储位
                    //查看是否是点位
                    if (storageUniqueId != null && storageUniqueId.contains(ParamType.GROUND.toString())) {
                        storageType = ParamType.GROUND.toString();
                    }
                } else {
                    storageType = storage.getStorageType();
                }
                try {
                    if (finalLockFlag) {
                        storageLockService.lockStorageForLoad(storageUniqueId, locationCell, item, storageType);
                        storageLockService.unlockStoreCellsByLoadNotCurrentLocationId(siteId, item.getId(), item.getLocationId(), item.getStorageUniqueId());
                        rmsLogService.trace(siteId, "更新载具,开始处理载具储位锁信息[{}]", item);
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"更新载具[{}]储位锁出现异常:{}",item.getId(),Util.getExceptionInfo(e));
                }

                commonSiteMemory.saveLoad(item);
                try {
                    if (!withTask) {
                        LoadCirculationRecord loadCirculationRecord = new LoadCirculationRecord();
                        loadCirculationRecord.setLoadCode(item.getLoadCode());
                        loadCirculationRecord.setLoadType(item.getType());
                        if (item.getId() != null) {
                            String taskId = commonSiteMemory.getLoadLockMap().get(item.getId());
                            loadCirculationRecord.setTaskId(taskId);
                            Container container = commonSiteMemory.getContainerByLoadUniqueId(item.getId());
                            //判断载具是否在容器 如果不在容器判断是否在
                            if (container != null) {
                                loadCirculationRecord.setSourceType(container.getContainerType());
                                loadCirculationRecord.setSourceCode(String.valueOf(container.getIndex()));
                            } else {
                                Load memoryLoad = commonSiteMemory.getLoadById(item.getId());
                                if (memoryLoad != null) {
                                    loadCirculationRecord.setSourceCode(memoryLoad.getStorageUniqueId());
                                    if (storage != null) {
                                        loadCirculationRecord.setSourceType(String.valueOf(storage.getStorageType()));
                                    }
                                }
                            }
                        }
                        loadCirculationRecord.setTargetCode(storageUniqueId);

                        if (storageType == null) {
                            loadCirculationRecord.setTargetType(LoadLocationType.CELL.toString());
                        } else {
                            if (loadCirculationRecord.getTargetType() == null && loadCirculationRecord.getTargetCode() != null) {
                                loadCirculationRecord.setTargetType(storageType);
                            }
                            if (loadCirculationRecord.getSourceType() == null && loadCirculationRecord.getSourceCode() != null) {
                                loadCirculationRecord.setSourceType(storageType);
                            }
                        }

                        loadCirculationRecord.setSiteId(item.getSiteId());
                        if (UserThreadLocalManager.getUserName().equals("system")) {
                            String taskId = item.getCreatedByUser();
                            VehicleTask taskFromExecute = commonSiteMemory.getTaskFromExecute(taskId);
                            if (taskFromExecute != null) {
                                loadCirculationRecord.setTaskId(taskFromExecute.getTaskId());
                            } else {
                                loadCirculationRecord.setCreatedByUser(item.getCreatedByUser());
                            }
                        }
                        loadCirculationRecord.setCreatedByUser(UserThreadLocalManager.getUserName());
                        loadCirculationRecord.setCreateTime(LocalDateTime.now());
                        saveLoadCirculationRecord(loadCirculationRecord);
                        commonSiteMemory.saveLoadCirculationRecord(item.getId(), loadCirculationRecord);
                        //推送webHook
                        LoadChangePushDTO loadChangePushDTO = new LoadChangePushDTO();
                        loadChangePushDTO.setTaskId(loadCirculationRecord.getTaskId());
                        loadChangePushDTO.setSourceCode(loadCirculationRecord.getSourceCode());
                        loadChangePushDTO.setSourceType(loadCirculationRecord.getSourceType());
                        loadChangePushDTO.setOrderNumber(loadCirculationRecord.getOrderCode());
                        loadChangePushDTO.setTargetCode(loadCirculationRecord.getTargetCode());
                        loadChangePushDTO.setTargetType(loadCirculationRecord.getTargetType());
                        loadChangePushDTO.setLoadCode(loadCirculationRecord.getLoadCode());
                        loadChangePushDTO.setLoadType(loadCirculationRecord.getLoadType());
                        loadChangePushDTO.setVehicleCode(loadCirculationRecord.getVehicleCode());
                        loadChangePushDTO.setVehicleType(loadCirculationRecord.getVehicleType());
                        loadChangePushDTO.setVehicleModel(loadCirculationRecord.getVehicleModel());

                        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(loadCirculationRecord.getVehicleCode(), loadCirculationRecord.getVehicleModel());
                        String vehicleModel = null;
                        if (vehicle != null) {
                            vehicleModel = vehicle.getVehicleModel();
                        }
                        rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_LOAD_CELL_CHANGE.toString(), new WebHookMessage(loadChangePushDTO),
                                loadCirculationRecord.getTaskId(), loadCirculationRecord.getVehicleCode(), loadCirculationRecord.getVehicleType(), vehicleModel);
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"记录载具[{}]流转记录或推送出现异常:{}",item.getId(),Util.getExceptionInfo(e));
                }

                try {
                    if (pushFlag) {
                        List<VehicleInfo> vehicleInfoList = commonSiteMemory.getVehicleInfoMap().values().stream()
                                .filter(vehicleInfo -> commonSiteMemory.ifContainsLoad(vehicleInfo.getContainers(), item.getId())).collect(Collectors.toList());
                        String vehicleCode = null;
                        if (!CollectionUtils.isEmpty(vehicleInfoList)) {
                            VehicleInfo vehicleInfo = vehicleInfoList.get(0);
                            vehicleCode = vehicleInfo.getVehicleCode();
                        }
                        //推送位置变化 及载具状态
                        pushLoadEventToMonitor(item, vehicleCode, null);
                    }
                }catch (Exception e){
                    rmsLogService.error(siteId,"推送载具[{}]位置变化消息异常:{}",item.getId(),Util.getExceptionInfo(e));
                }

            }


        }
        return results;
    }


    /**
     * 获取载具 分页
     *
     * @param param
     * @return
     * @throws Exception
     */
    public PageResponseData<Load> getAllLoad(LoadSearchParam param) throws Exception {
        Query query = param.buildQuery();
        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new Exception("页面参数异常，请调整每页显示记录条数");
        }
        //每页条数
        pageable.setPageSize(param.getSize());
        //查询出一共的条数
        Long total = mongoTemplate.count(query, Load.class);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        //查询
        List<Load> list = mongoTemplate.find(query.with(pageable), Load.class);
        processLoadInfo(list, param.getSiteId());
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(param.getSiteId());
        for (Load load : list) {
            load.setTypeName(getLoadTypeNameTranslation(load.getType(),commonSiteMemory));
            load.setLoadSpecificationName(getLoadModelNameTranslation(load.getLoadSpecificationCode(),commonSiteMemory));
        }
        if (!StringUtils.isEmpty(param.getLoadType()) && !CollectionUtils.isEmpty(list)) {
            list = list.stream().filter(item -> item.getType().equals(param.getLoadType())).collect(Collectors.toList());
        }
        String languageTypes = UserThreadLocalManager.getUserLanguage();
        PageResponseData<Load> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    /**
     * 获取载具 不分页
     */
    public List<Load> getAllLoadWithoutPaging(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Load> loadMap = commonSiteMemory.getLoadMap();
        List<Load> loads = new ArrayList<>();
        if (!CollectionUtils.isEmpty(loadMap)) {
            loads.addAll(loadMap.values());
        }
        return loads;
    }

    /**
     * 添加载具组信息到载具
     *
     * @param list
     * @param siteId
     */
    public void processLoadInfo(List<Load> list, Integer siteId) {
        if (!CollectionUtils.isEmpty(list)) {
            list.forEach(item -> {
                List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.LOAD.toString(),item.getId(), siteId);
                List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                item.setGroupNames(groupNames);
            });
        }
    }

    /**
     * 获取所有载具信息 - 地图监控页面
     *
     * @param siteId
     * @return
     */
    public List<MonitorLoadDTO> getAllLoadForMap(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<MonitorLoadDTO> result = new ArrayList<>();
        Map<String, Load> loadMap = commonSiteMemory.getLoadMap();
        List<LoadDTO> loadDTOS = checkLoadIsNormal(siteId, new ArrayList<>(loadMap.values()));
        if (!CollectionUtils.isEmpty(loadDTOS)) {
            loadDTOS.forEach(item -> {
                MonitorLoadDTO monitorLoadDTO = new MonitorLoadDTO();
                monitorLoadDTO.setLoadCode(item.getLoadCode());
                monitorLoadDTO.setF(item.getFullEfficiency());
                monitorLoadDTO.setId(item.getId());
                monitorLoadDTO.setLocationId(item.getLocationId());
                monitorLoadDTO.setAc(item.getAreaCode());
                LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(item.getLoadSpecificationCode());
                if (loadSpecification != null) {
                    monitorLoadDTO.setH(loadSpecification.getLength());
                    monitorLoadDTO.setW(loadSpecification.getWidth());
                    monitorLoadDTO.setLt(loadSpecification.getLoadTypeCode());
                }
                monitorLoadDTO.setAngle(item.getAngle());
                monitorLoadDTO.setStorageUniqueId(item.getStorageUniqueId());
                monitorLoadDTO.setDisabled(item.getDisabled());
                monitorLoadDTO.setGroups(item.getGroups());
//                monitorLoadDTO.setResourceGroups(item.getResourceGroups());
                monitorLoadDTO.setName(item.getName());
                monitorLoadDTO.setType(item.getType());
                monitorLoadDTO.setTypeName(getLoadTypeNameTranslation(item.getType(),commonSiteMemory));
                monitorLoadDTO.setTm(item.getTemplate());
                monitorLoadDTO.setLoadSpecificationCode(item.getLoadSpecificationCode());
                monitorLoadDTO.setLoadStatus(item.getLoadStatus());
//                monitorLoadDTO.setVt();
//                monitorLoadDTO.setVId();
                result.add(monitorLoadDTO);
            });
        }
        return result;
    }

    /**
     * 批量删除载具
     *
     * @param ids
     */
    public List<Load> deleteLoad(List<String> ids, Integer siteId) {
        if (CollectionUtils.isEmpty(ids)) {
            return null;
        }
        //todo 删除储位锁等
        //todo 检测载具是否可以删除  小车任务绑定等。
        List<LoadCirculationRecord> saveList = new ArrayList<>();
        List<Load> result = new ArrayList<>();
        Map<String, List<String>> deleteLoads = new HashMap<>();
        if (!CollectionUtils.isEmpty(ids)) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            //删除组绑定关键 参数
            List<ResourceGroup> allResource = resourceGroupRepository.findAllBySiteId(siteId);
            ids.forEach(loadId -> {
                Load item = commonSiteMemory.getLoadById(loadId);
                if (item != null) {
                    result.add(item);
                    String specCode = item.getLoadSpecificationCode();
                    LoadSpecification loadSpecification = getLoadSpecificationByCode(siteId, specCode);
                    String loadTypeCode = null;
                    if (loadSpecification != null) {
                        loadTypeCode = loadSpecification.getLoadTypeCode();
                    }else{
                        loadTypeCode = item.getType();
                    }
                    List<String> delete = deleteLoads.get(loadTypeCode);
                    if (CollectionUtils.isEmpty(delete)) {
                        delete = new ArrayList<>();
                    }
                    delete.add(loadId);
                    deleteLoads.put(loadTypeCode, delete);

                    commonSiteMemory.deleteLoadById(item.getId());
                    storageLockService.unlockStoreCellsByLoad(siteId, item.getId());
                    //推送位置变化 及载具状态
                    item.setLocationId("-1");
                    item.setAreaCode(null);
                    item.setStorageUniqueId("-1");
                    pushLoadEventToMonitor(item, null, null);
                    //删除载具的时候记录一条流转记录从当前位置 到无
                    LoadCirculationRecord loadCirculationRecord = new LoadCirculationRecord();
                    loadCirculationRecord.setLoadCode(item.getLoadCode());
                    if (loadTypeCode != null) {
                        loadCirculationRecord.setLoadType(loadSpecification.getLoadTypeCode());
                    }
                    String taskId = commonSiteMemory.getLoadLockMap().get(item.getId());

                    if (!StringUtils.isEmpty(taskId)) {
                        taskLogService.formatTaskLog(LogType.SYSTEM, taskId, null, null,
                                null, null, null, siteId, TaskLogConstant.LOAD_CHANGE_LOG_ID,
                                TaskLogConstant.LOAD_CHANGE_LOG_NAME, null, UserThreadLocalManager.getUserName(),
                                null, item.getLoadCode(), null, LogLevel.INFO);
                    }

                    loadCirculationRecord.setTaskId(taskId);
                    Container container = commonSiteMemory.getContainerByLoadUniqueId(item.getId());
                    //判断载具是否在容器 如果不在容器判断是否在
                    if (container != null) {
                        loadCirculationRecord.setSourceType(container.getContainerType());
                        loadCirculationRecord.setSourceCode(String.valueOf(container.getIndex()));
                        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleByLoadUniqueId(item.getId());
                        if (vehicleInfo != null) {
                            VehicleContainerDTO vehicleContainerDTO = new VehicleContainerDTO();
                            vehicleContainerDTO.setSiteId(siteId);
                            vehicleContainerDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                            vehicleContainerDTO.setVehicleCode(vehicleInfo.getVehicleCode());
                            vehicleContainerDTO.setVehicleModel(vehicleInfo.getVehicleModel());
                            ContainerDTO containerDTO = new ContainerDTO();
                            containerDTO.setIndex(container.getIndex());
                            vehicleContainerDTO.setContainerDTOS(Arrays.asList(containerDTO));
                            setVehicleContainers(vehicleContainerDTO);
                        }

                    } else {
                        loadCirculationRecord.setSourceCode(item.getStorageUniqueId());
                        Storage storage = commonSiteMemory.getStorageById(item.getStorageUniqueId());
                        if (storage != null) {
                            loadCirculationRecord.setSourceType(String.valueOf(storage.getStorageType()));
                        }
                    }
                    if (loadCirculationRecord.getTargetType() == null && loadCirculationRecord.getTargetCode() != null) {
                        loadCirculationRecord.setTargetType(LoadLocationType.CELL.toString());
                    }
                    if (loadCirculationRecord.getSourceType() == null && loadCirculationRecord.getSourceCode() != null) {
                        loadCirculationRecord.setSourceType(LoadLocationType.CELL.toString());
                    }
                    loadCirculationRecord.setSiteId(item.getSiteId());
                    loadCirculationRecord.setCreatedByUser(UserThreadLocalManager.getUserName());
                    loadCirculationRecord.setCreateTime(LocalDateTime.now());
                    commonSiteMemory.deleteLoadCirculationRecord(item.getId());
                    saveList.add(loadCirculationRecord);
                    //推送webHook
                    LoadChangePushDTO loadChangePushDTO = new LoadChangePushDTO();
                    loadChangePushDTO.setTaskId(loadCirculationRecord.getTaskId());
                    loadChangePushDTO.setSourceCode(loadCirculationRecord.getSourceCode());
                    loadChangePushDTO.setSourceType(loadCirculationRecord.getSourceType());
                    loadChangePushDTO.setOrderNumber(loadCirculationRecord.getOrderCode());
                    loadChangePushDTO.setTargetCode(loadCirculationRecord.getTargetCode());
                    loadChangePushDTO.setTargetType(loadCirculationRecord.getTargetType());
                    loadChangePushDTO.setLoadCode(loadCirculationRecord.getLoadCode());
                    loadChangePushDTO.setLoadType(loadCirculationRecord.getLoadType());
                    loadChangePushDTO.setVehicleCode(loadCirculationRecord.getVehicleCode());
                    loadChangePushDTO.setVehicleType(loadCirculationRecord.getVehicleType());
                    loadChangePushDTO.setVehicleModel(loadCirculationRecord.getVehicleModel());
                    Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(loadCirculationRecord.getVehicleCode(), loadCirculationRecord.getVehicleModel());
                    String vehicleModel = null;
                    if (vehicle != null) {
                        vehicleModel = vehicle.getVehicleModel();
                    }
                    rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_LOAD_CELL_CHANGE.toString(), new WebHookMessage(loadChangePushDTO),
                            loadCirculationRecord.getTaskId(), loadCirculationRecord.getVehicleCode(), loadCirculationRecord.getVehicleType(), vehicleModel);
                }else{
                    loadRepository.deleteById(loadId);
                }
            });
            resourceGroupService.deleteGroupMembers(siteId, ids, ParamType.LOAD.toString());
            loadCirculationRecordRepository.saveAll(saveList);
        }
        if (!CollectionUtils.isEmpty(deleteLoads)) {
            for (Map.Entry<String, List<String>> entry : deleteLoads.entrySet()) {
                try {
                    loadInterface(entry.getKey()).deleteLoadById(entry.getValue());
                } catch (Exception e) {
                    rmsLogService.error(siteId, "删除载具异常:{}", Util.getExceptionInfo(e));
                }
            }
        }
        return result;
    }

    public void saveLoadCirculationRecord(LoadCirculationRecord loadCirculationRecord) {
        loadCirculationRecordRepository.save(loadCirculationRecord);
    }

    /**
     * 获取载具流转记录 分页
     *
     * @param param
     * @return
     * @throws Exception
     */
    public PageResponseData<LoadCirculationRecord> getLoadCirculation(LoadCirculationSearchParam param) throws Exception {
        Query query = param.buildQuery();
        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new Exception("页面参数异常，请调整每页显示记录条数");
        }
        //每页条数
        pageable.setPageSize(param.getSize());
        //查询出一共的条数
        Long total = mongoTemplate.count(query, LoadCirculationRecord.class);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        //查询
        List<LoadCirculationRecord> list = mongoTemplate.find(query.with(pageable), LoadCirculationRecord.class);
        String languageTypes = UserThreadLocalManager.getUserLanguage();
        processLoadCirculationRecord(list, languageTypes, param.getSiteId());
        PageResponseData<LoadCirculationRecord> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    public void processLoadCirculationRecord(List<LoadCirculationRecord> list, String languageTypes, Integer siteId) {
        if (CollectionUtils.isEmpty(list)) {
            return;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (LoadCirculationRecord loadCirculationRecord : list) {
            String loadType = loadCirculationRecord.getLoadType();
            if (!StringUtils.isEmpty(loadType)) {
                LoadType type = commonSiteMemory.getLoadType(loadType);
                if (type != null) {
                    String typeName = i18nService.getValueFromI18nByLanguage(type.getName(), languageTypes);
                    loadCirculationRecord.setLoadTypeName(typeName);
                }
            }
            String targetType = loadCirculationRecord.getTargetType();
            String sourceType = loadCirculationRecord.getSourceType();
            String targetCode = loadCirculationRecord.getTargetCode();
            String sourceCode = loadCirculationRecord.getSourceCode();
            String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE;
            String containerKey = MessageConstant.PLATFORM_RESOURCE_CONTAINER;
            String targetValue = "";
            String sourceValue = "";
            if (!StringUtils.isEmpty(targetType)) {
                if (targetType.equals(LoadLocationType.CELL.toString())) {
                    targetValue = i18nService.getValueFromI18nByLanguage(MessageConstant.PLATFORM_RESOURCE_CELL, languageTypes);
                    if (!StringUtils.isEmpty(targetCode)) {
                        String[] s = targetCode.split("_");
                        if (s.length > 4) {
                            targetCode = s[s.length - 2] + "_" + s[s.length - 1];
                        } else {
                            targetCode = s[s.length - 1];
                        }
                    }
                } else {
                    String storageTargetTypeKey = storageKey + targetType;
                    String containerTargetTypeKey = containerKey + targetType;
                    String storageValue = i18nService.getValueFromI18nByLanguage(storageTargetTypeKey, languageTypes);
                    String containerValue = i18nService.getValueFromI18nByLanguage(containerTargetTypeKey, languageTypes);
                    targetValue = !StringUtils.isEmpty(storageValue) && !storageValue.equals(storageTargetTypeKey) ? storageValue : containerValue;

                    if (GlobalMemory.storageTypeMap.containsKey(targetType)) {
                        if (!StringUtils.isEmpty(targetCode)) {
                            String[] s = targetCode.split("_");
//                            targetCode = s[s.length - 1];
                            if (s.length > 4) {
                                targetCode = s[s.length - 2] + "_" + s[s.length - 1];
                            } else {
                                targetCode = s[s.length - 1];
                            }
                        }
                    }
                }
            }
            if (!StringUtils.isEmpty(sourceType)) {
                if (sourceType.equals(LoadLocationType.CELL.toString())) {
                    sourceValue = i18nService.getValueFromI18nByLanguage(MessageConstant.PLATFORM_RESOURCE_CELL, languageTypes);
                    if (!StringUtils.isEmpty(sourceCode)) {
                        String[] s = sourceCode.split("_");
//                        sourceCode = s[s.length - 1];
                        if (s.length > 4) {
                            sourceCode = s[s.length - 2] + "_" + s[s.length - 1];
                        } else {
                            sourceCode = s[s.length - 1];
                        }
                    }
                } else {
                    String storageTargetTypeKey = storageKey + sourceType;
                    String containerTargetTypeKey = containerKey + sourceType;
                    String storageValue = i18nService.getValueFromI18nByLanguage(storageTargetTypeKey, languageTypes);
                    String containerValue = i18nService.getValueFromI18nByLanguage(containerTargetTypeKey, languageTypes);
                    sourceValue = !StringUtils.isEmpty(storageValue) && !storageValue.equals(storageTargetTypeKey) ? storageValue : containerValue;

                    if (GlobalMemory.storageTypeMap.containsKey(sourceType)) {
                        if (!StringUtils.isEmpty(sourceCode)) {
                            String[] s = sourceCode.split("_");
//                            sourceCode = s[s.length - 1];
                            if (s.length > 4) {
                                sourceCode = s[s.length - 2] + "_" + s[s.length - 1];
                            } else {
                                sourceCode = s[s.length - 1];
                            }
                        }
                    }
                }
            }
            loadCirculationRecord.setTargetType(targetValue);
            loadCirculationRecord.setSourceType(sourceValue);
            loadCirculationRecord.setTargetCode(targetCode);
            loadCirculationRecord.setSourceCode(sourceCode);

        }
    }


    public void addSimulationLoads(SimulationLoadParams simulationLoadParams) {
        if (simulationLoadParams == null) return;
        Integer siteId = simulationLoadParams.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        Integer startLoadId = simulationLoadParams.getStartLoadCode();
        Integer loadNum = simulationLoadParams.getLoadNum();
        String loadSpecificationCode = simulationLoadParams.getLoadSpecificationCode();
        LoadSpecification loadSpecification = getLoadSpecificationByCode(siteId, loadSpecificationCode);
        Integer angle = simulationLoadParams.getAngle();
        SimulationLoadAddtionMode mode = simulationLoadParams.getMode();
        Map<String, String> additional = simulationLoadParams.getAdditional();
        if (loadNum == null || loadNum <= 0) return;//为给生成个数则跳过
        List<String> bindStorageGroupList = simulationLoadParams.getBindStorageGroupList();

        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (layout == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "添加虚拟载具失败,当前无激活地图!");
        }
        //先判断 是增量还是全量替换
        //如果是全量替换 根据传参储位组删除储位
        if (SimulationLoadAddtionMode.TOTAL.equals(mode)) {
            List<Load> loads = new ArrayList<>();
            if (CollectionUtils.isEmpty(bindStorageGroupList)) {
                //删除所有的载具
                loads = commonSiteMemory.getAllLoads();
            } else {
                //删除提供的储位组里的载具
                for (String code : bindStorageGroupList) {
                    ResourceGroup storageGroup = resourceGroupRepository.findBySiteIdAndCode(siteId, code);
                    if (storageGroup != null && !CollectionUtils.isEmpty(storageGroup.getMembers())) {
                        List<String> members = storageGroup.getMembers();
                        //删除当前 储位绑定的载具
                        for (String member : members) {
                            Storage storage = commonSiteMemory.getStorageById(member);
                            if (storage != null) {
                                SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                                if (sysCell != null) {
                                    LockStoreCellValue lockStoreCellValue = storageLockService
                                            .getLoadsInStorage(siteId, storage.getId(), sysCell.getLocationId(), sysCell.getAreaCode());
                                    if (lockStoreCellValue != null) {
                                        String loadId = Util.createId(commonSiteMemory.getSiteId(),lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                                        Load load = commonSiteMemory.getLoadById(loadId);
                                        if (load != null) {
                                            loads.add(load);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!CollectionUtils.isEmpty(loads)) {
                List<String> ids = new ArrayList<>();
                for (Load load : loads) {
                    if (load != null) {
                        ids.add(load.getId());
                    }
                }
                deleteLoad(ids, siteId);
            }
        }
        //todo 添加到点位 目前默认添加到储位

        // 获取添加到的点位
        //如果没有绑定的储位组 则全图选点
        //有绑定储位组 从储位组选点
        List<Cell> cellList = new ArrayList<>();
//        Map<String, Cell> cellMap = matrixMap.getCellMap();
        if (CollectionUtils.isEmpty(bindStorageGroupList)) {
//            if(!CollectionUtils.isEmpty(cellMap)){
//                cellMap.values().forEach(item->{
//                    String storageId = Util.createId(siteId,ParamType.GROUND,item.getLocationId());
//                    List<LoadGeoModel> loadGeoModels = commonSiteMemory.getLoadsInStorage(storageId);
//                    if(CollectionUtils.isEmpty(loadGeoModels)){
//                        cellList.add(item);
//                    }
//                });
//            }
            commonSiteMemory.getStorageMap().values().forEach(item -> {
                SysCell sysCell = layout.getSysCellMap().get(item.getLocationId());
                if (sysCell != null) {
                    LockStoreCellValue lockStoreCellValue = storageLockService.getLoadsInStorage(siteId, item.getId(), item.getLocationId(), sysCell.getAreaCode());
                    Storage storage = commonSiteMemory.getStorageById(item.getId());
                    if (storage != null && lockStoreCellValue == null) {
                        cellList.addAll(sysCell.getCellMap().values());
                    }
                }
            });
        } else {
            List<ResourceGroup> storageGroups = resourceGroupRepository.findAllBySiteIdAndCodeIn(siteId, bindStorageGroupList);
            if (!CollectionUtils.isEmpty(storageGroups)) {
                storageGroups.forEach(item -> {
                    List<String> members = item.getMembers();
                    if (!CollectionUtils.isEmpty(members)) {
                        members.forEach(x -> {
                            Storage storage = commonSiteMemory.getStorageById(x);
                            if (storage != null) {
                                SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                                LockStoreCellValue lockStoreCellValue = storageLockService.getLoadsInStorage(siteId, x, storage.getLocationId(), sysCell.getAreaCode());
                                if (lockStoreCellValue == null) {
                                    cellList.addAll(sysCell.getCellMap().values());
                                }
                            }
                        });
                    }
                });
            }
        }
        if (!CollectionUtils.isEmpty(cellList)) {
            List<String> blockCells = new ArrayList<>();
            for (MatrixMap matrixMap : matrixMapService.getAllMemoryMatrixMaps().values()) {
                if (!CollectionUtils.isEmpty(matrixMap.getRouteMap())) {
                    for (ScopeInfo scopeInfo : matrixMap.getRouteMap().values()) {
                        if (scopeInfo != null && scopeInfo.getBlockLocationIds() != null) {
                            blockCells.addAll(scopeInfo.getBlockLocationIds());
                        }
                    }
                }
            }
            if (!CollectionUtils.isEmpty(blockCells)) {
                cellList.removeIf(x -> blockCells.contains(x.getLocationId()));
            }
        }
        //如果开始载具编号为null则认为按地面码生成
        //否则按开始编码递增 生成
        Map<String, List<Load>> saveList = new HashMap<>();
        if (!CollectionUtils.isEmpty(cellList)) {
            cellList.sort(Comparator.comparing(Cell::getLocationId));
            int createNUm;
            if (cellList.size() >= loadNum) {
                createNUm = loadNum;
            } else {
                createNUm = cellList.size();
            }
            //按地面码生成
            String loadCode = null;
            Integer loadCodeNum = startLoadId;
            for (int i = 0; i < createNUm; i++) {
                Cell cell = cellList.get(i);
                Load load = new Load();
                load.setSiteId(siteId);
                if (startLoadId == null) {
                    loadCode = String.valueOf(cell.getLocationId());
                } else {
                    boolean stop = false;
                    while (!stop) {
                        loadCode = String.valueOf(loadCodeNum);
                        String id = Util.createId(siteId, loadSpecification.getLoadTypeCode(), loadCode);
                        Load existLoad = commonSiteMemory.getLoadById(id);
                        if (existLoad == null) {
                            stop = true;
                        }
                        loadCodeNum++;
                    }
                }
                if (loadCode == null) continue;
                load.setLoadCode(loadCode);
                load.setLoadSpecificationCode(loadSpecificationCode);
                load.setAngle(angle);
                load.setType(loadSpecification.getLoadTypeCode());
                String storageId = Util.createId(siteId, ParamType.GROUND, cell.getLocationId());
                load.setStorageUniqueId(storageId);
                load.setLocationId(cell.getLocationId());
                load.setAreaCode(cell.getAreaCode());
                Storage storage = commonSiteMemory.getStorageById(storageId);
                String storageType = null;
                if (storage != null) {
                    storageType = storage.getStorageType();
                } else {
                    storageType = ParamType.GROUND.toString();
                }
                load.setAdditional(additional);
                load = commonSiteMemory.saveLoad(load);
                storageLockService.lockStorageForLoad(storageId, layout.getSysCellMap().get(load.getLocationId()), load, storageType);
                List<Load> saveLoads = saveList.get(loadSpecification.getLoadTypeCode());
                if (CollectionUtils.isEmpty(saveLoads)) {
                    saveLoads = new ArrayList<>();
                }
                saveLoads.add(load);
                saveList.put(loadSpecification.getLoadTypeCode(), saveLoads);
            }
        } else {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_LOAD_NOSTORAGE);
        }
        if (!CollectionUtils.isEmpty(saveList)) {
            for (Map.Entry<String, List<Load>> entry : saveList.entrySet()) {
                loadInterface(entry.getKey()).saveLoads(entry.getValue());
                entry.getValue().forEach(load -> pushLoadEventToMonitor(load, null, null));
            }
        }
    }


    /**
     * 根据载具唯一id查找载具
     *
     * @param loadUniqueId
     * @return
     */
    public Load getLoadById(String loadUniqueId) {
        if (loadUniqueId == null) {
            return null;
        }
        return loadRepository.findById(loadUniqueId).orElse(null);
    }

    public LoadSpecification getLoadSpecificationByCode(Integer siteId, String loadSpecificationCode) {
        if (loadSpecificationCode == null) {
            return null;
        }
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return commonSiteMemory.getLoadSpecification(loadSpecificationCode);
    }

    /**
     * 推送Load状态至地图监控
     *
     * @param vId
     * @param vt
     */
    public void pushLoadEventToMonitor(Load load, String vId, String vt) {
        if (load != null) {
            MonitorLoadDTO monitorLoadDTO = new MonitorLoadDTO();
            monitorLoadDTO.setId(load.getId());
            monitorLoadDTO.setLocationId(load.getLocationId());
            monitorLoadDTO.setAc(load.getAreaCode());
            monitorLoadDTO.setAngle(load.getAngle());
            monitorLoadDTO.setLoadCode(load.getLoadCode());
//            LoadSpecification loadSpecification = getLoadSpecificationByCode(load.getSiteId(),load.getLoadSpecificationCode());
//            if(loadSpecification != null){
//                monitorLoadDTO.setH(loadSpecification.getLength());
//                monitorLoadDTO.setW(loadSpecification.getWidth());
//            }
            monitorLoadDTO.setVId(vId);
//            monitorLoadDTO.setLt(load.getType());
            monitorLoadDTO.setVt(vt);
            monitorLoadDTO.setF(load.getFullEfficiency());
            monitorLoadDTO.setTm(load.getLoadSpecificationCode());
            monitorLoadDTO.setDisabled(load.getDisabled());

            rmsLogService.debug(load.getSiteId(), "推送载具[{}]状态信息:[{}]", load.getLoadCode(), monitorLoadDTO.toString());
            messagePub.sendString(Util.GSON.toJson(monitorLoadDTO), DaoPubMonitorTopic.MONITOR_LOAD + Util.getMonitorPrefix(load.getSiteId()));

            messagePushDispatcher.pushLoadMessage(load);
        }

//        rabbitTemplate.convertAndSend("amq.topic",
//                LatentPubMonitorTopic.LATENT_LIFTING_MONITOR_POD + Util.getMonitorPrefix(siteId), Util.GSON.toJson(monitorPodDTO));
//        String loadJson = Util.GSON.toJson(monitorLoadDTO);
//        rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_LOAD_CELL_CHANGE.toString(), loadJson);
    }


    /**
     * 批量修改载具规格
     *
     * @param siteId
     * @param loadSpecificationChangeDTO
     */
    public void batchUpdateLoadSpecification(Integer siteId, LoadSpecificationChangeDTO loadSpecificationChangeDTO) {
        if (loadSpecificationChangeDTO == null || CollectionUtils.isEmpty(loadSpecificationChangeDTO.getLoadIds())
                || StringUtils.isEmpty(loadSpecificationChangeDTO.getSpecificationCode()))
            return;
        String code = loadSpecificationChangeDTO.getSpecificationCode();
        List<String> loadIds = loadSpecificationChangeDTO.getLoadIds();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LoadSpecification loadSpecification = getLoadSpecificationByCode(siteId, code);
        List<Load> saveList = new ArrayList<>();
        loadIds.forEach(loadId -> {
            Load load = commonSiteMemory.getLoadById(loadId);
            if (load != null) {
                load.setLoadSpecificationCode(code);
                if (loadSpecification != null && loadSpecification.getLoadTypeCode() != null) {
                    load.setType(loadSpecification.getLoadTypeCode());
                }
//            commonSiteMemory.saveLoad(load);
                saveList.add(load);
            }
        });
        loadInterface(loadSpecification.getLoadTypeCode()).saveLoads(saveList);
        if (!CollectionUtils.isEmpty(saveList)) {
            saveList.forEach(item -> {
                //推送位置变化 及载具状态
                pushLoadEventToMonitor(item, null, null);
            });
        }
    }

    //设置车辆储位载具
    public void setVehicleContainers(VehicleContainerDTO vehicleContainerDTO) {
        if (vehicleContainerDTO != null
                && vehicleContainerDTO.getSiteId() != null
                && vehicleContainerDTO.getVehicleCode() != null
                && !CollectionUtils.isEmpty(vehicleContainerDTO.getContainerDTOS())) {
            Integer siteId = vehicleContainerDTO.getSiteId();
            String vehicleCode = vehicleContainerDTO.getVehicleCode();
            VehicleInfo vehicleInfo = null;
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(vehicleContainerDTO.getSiteId());
            if (vehicleContainerDTO.getVehicleModel() != null) {
                String id = Util.createId(siteId, vehicleContainerDTO.getVehicleModel(), vehicleCode);
                vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(id);
            }
            if (vehicleInfo == null && vehicleContainerDTO.getVehicleModel() != null) {
                VehicleModel model = commonSiteMemory.getVehicleModel(vehicleContainerDTO.getVehicleModel());
                if (model != null) {
                    String id = Util.createId(siteId, model.getCode(), vehicleCode);
                    vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(id);
                }
            }
            if (vehicleInfo != null) {
                List<ContainerDTO> containerDTOS = vehicleContainerDTO.getContainerDTOS();
                List<Container> containers = new ArrayList<>();
                Container container;
                for (ContainerDTO containerDTO : containerDTOS) {
                    container = new Container();
                    container.setIndex(containerDTO.getIndex());
                    container.setLoadCode(containerDTO.getLoadCode());
                    container.setLoadUniqueId(containerDTO.getLoadUniqueId());
                    container.setLoadAngle(containerDTO.getLoadAngle());
                    containers.add(container);
                }
                Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
                VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleInfo.getVehicleModel());
                SimulatorService simulatorService = adapterVehicleService.getSimulatorService(vehicleModel.getAdapterType(vehicle));
                simulatorService.setVehicleContainerLoads(siteId, vehicleModel.getCode(), vehicleCode, containers);
            }
        }
    }

    /**
     * 根据载具的code和类型获取储位信息
     *
     * @param loadCode
     * @param loadType
     * @param siteId
     * @return
     */
    public LoadOnStorageInfo getLoadByLoadCode(String loadCode, String loadType, Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Load> loadMap = siteMemory.getLoadMap();
        List<Load> loadList = loadMap.values().stream().filter(load -> loadCode.equals(load.getLoadCode())
                && loadType.equals(load.getType())).collect(Collectors.toList());
        Load load = null;
        if (!CollectionUtils.isEmpty(loadList)) {
            load = loadList.get(0);
        }
        LoadOnStorageInfo loadOnStorageInfo = new LoadOnStorageInfo();
        loadOnStorageInfo.setLoadCode(loadCode);
        if (load != null) {
            String storageCode = load.getStorageUniqueId();
            Storage storage = storageRepository.findByIdAndSiteId(storageCode, siteId);
            rmsLogService.debug(siteId, "储位信息[{}]", Util.GSON.toJson(storage));
            if (storage != null) {
                loadOnStorageInfo.setLocationId(load.getLocationId());
                loadOnStorageInfo.setAreaCode(load.getAreaCode());
                loadOnStorageInfo.setStorage(storage);
                loadOnStorageInfo.setLoadUniqueId(load.getId());
                loadOnStorageInfo.setIsOnVehicle(false);
            } else {
                String loadId = load.getId();
                Collection<VehicleInfo> vehicleInfos = siteMemory.getVehicleInfoMap().values();
                for (VehicleInfo vehicleInfo : vehicleInfos) {
                    List<Container> containers = vehicleInfo.getContainers();
                    List<Container> containerList = containers.stream()
                            .filter(container -> loadId.equals(container.getLoadUniqueId())).collect(Collectors.toList());
                    rmsLogService.debug(siteId, "容器列表[{}]", Util.GSON.toJson(containerList));
                    if (!CollectionUtils.isEmpty(containerList)) {
                        loadOnStorageInfo.setLocationId(load.getLocationId());
                        loadOnStorageInfo.setAreaCode(load.getAreaCode());
                        loadOnStorageInfo.setLoadUniqueId(load.getId());
                        loadOnStorageInfo.setIsOnVehicle(true);
                        loadOnStorageInfo.setVehicleInfo(vehicleInfo);
                        break;
                    }
                }
            }
        }
        VehicleInfo vehicleInfo = loadOnStorageInfo.getVehicleInfo();
        Collection<LoadType> allLoadType = this.getAllLoadType(siteId);
        if (vehicleInfo != null) {
            List<Container> containers = vehicleInfo.getContainers();
            for (Container container : containers) {
                String containerLoadType = container.getLoadType();
                if (containerLoadType != null) {
                    LoadType type = allLoadType.stream().filter(containerLoad -> containerLoadType.equals(containerLoad.getCode())).findFirst().orElse(null);
                    if (type != null) {
                        container.setLoadTypeName(i18nService.getValueFromI18n(type.getName()));
                    }
                }
            }
        }
        return loadOnStorageInfo;
    }


    public List<Load> getLoadForMap(LoadSearchParam loadSearchParam) {
        Query query = loadSearchParam.buildQuery();
        //查询
        List<Load> list = mongoTemplate.find(query, Load.class);
        processLoadInfo(list, loadSearchParam.getSiteId());
        if (!StringUtils.isEmpty(loadSearchParam.getLoadType()) && !CollectionUtils.isEmpty(list)) {
            list = list.stream().filter(item -> {
                LoadSpecification loadSpecification = loadSpecificationRepository.findBySiteIdAndCode(loadSearchParam.getSiteId(), item.getLoadSpecificationCode());
                if(loadSpecification == null){
                    loadSpecification = GlobalMemory.loadSpecificationMap.get(item.getLoadSpecificationCode());
                }
                if(loadSpecification != null && loadSpecification.getLoadTypeCode().equals(loadSearchParam.getLoadType())){
                    item.setType(loadSpecification.getLoadTypeCode());
                    return true;
                }
                return false;
            }).collect(Collectors.toList());
        }
        if (!CollectionUtils.isEmpty(list)) {
            for (Load load : list) {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(load.getSiteId());
                load.setTypeName(getLoadTypeNameTranslation(load.getType(),commonSiteMemory));
                load.setLoadSpecificationName(getLoadModelNameTranslation(load.getLoadSpecificationCode(),commonSiteMemory));
            }
        }
        return list;
    }

    /**
     * 删除载具
     *
     * @param locationIds
     * @param siteId
     */
    public void deleteLoads(List<Object> locationIds, Integer siteId, Long deleteTime) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Load> loadMap = siteMemory.getLoadMap();
        List<Load> loadList = new ArrayList<>(loadMap.values());
        loadList.sort(Comparator.comparing(Load::getCreateTime).reversed());
        List<String> storageCodes = new ArrayList<>();
        for (Object locationId : locationIds) {
            String ground = Util.createId(siteId, "GROUND", locationId);
            storageCodes.add(ground);
        }
        List<LoadCirculationRecord> loadCirculationRecordList = loadCirculationRecordRepository.findAllBySiteIdAndTargetCodeIn(siteId, storageCodes);
        for (Load load : loadList) {
            String locationId = load.getLocationId();
            String loadCode = load.getLoadCode();
            String type = load.getType();
            List<LoadCirculationRecord> circulationRecordList = loadCirculationRecordList.stream()
                    .filter(loadCirculationRecord -> loadCode.equals(loadCirculationRecord.getLoadCode())
                            && type.equals(loadCirculationRecord.getLoadType()))
                    .sorted(Comparator.comparing(LoadCirculationRecord::getUpdateTime).reversed())
                    .collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(circulationRecordList)) {
                LoadCirculationRecord loadCirculationRecord = circulationRecordList.get(0);
                LocalDateTime createTime = loadCirculationRecord.getCreateTime();
                long duration = Duration.between(createTime, LocalDateTime.now()).getSeconds();
                if (locationIds.contains(locationId) && (duration >= deleteTime)) {
                    List<String> list = new ArrayList();
                    list.add(load.getId());
                    this.deleteLoad(list, siteId);
                    break;
                }
            }
        }
    }

    /**
     * @param locationIds
     * @param siteId
     * @param vehicleUniqueId
     */
    public void generateLoad(List<Object> locationIds, Integer siteId, String vehicleUniqueId, String loadSpecificationCode) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        VehicleInfo vehicleInfo = siteMemory.getVehicleInfoMap().get(vehicleUniqueId);
        LoadSpecification loadSpecification = siteMemory.getLoadSpecification(loadSpecificationCode);
        if(loadSpecification == null || loadSpecification.getLoadTypeCode() == null){
            return;
        }
        Map<String, Load> loadMap = siteMemory.getLoadMap();
        List<String> allLoadLocationIds = loadMap.values().stream().map(Load::getLocationId).collect(Collectors.toList());
        for (Object locationId : locationIds) {
            VehicleTask currentTask = siteMemory.getTaskFromExecuteByVehicleCode(vehicleInfo.getVehicleCode(), vehicleInfo.getVehicleModel());
            if (!allLoadLocationIds.contains(String.valueOf(locationId)) && currentTask == null) {
                String loadCodeStartWith = "";
                String loadCode = null;
                if (vehicleInfo.getVehicleType().contains("latent")) {
                    String lastLoadCode = loadCodeMap.get(vehicleInfo.getVehicleType());
                    String num;
                    if (StringUtils.isEmpty(lastLoadCode)) {
                        num = "0";
                    } else {
                        num = lastLoadCode.split("_")[1];
                    }
                    int nextCode = Integer.valueOf(num) + 1;
                    loadCodeStartWith = "C_";
                    loadCode = loadCodeStartWith + nextCode;
                } else {
                    String lastLoadCode = loadCodeMap.get(vehicleInfo.getVehicleType());
                    String code;
                    if (StringUtils.isEmpty(lastLoadCode)) {
                        code = "0";
                    } else {
                        code = lastLoadCode.split("_")[0];
                    }
                    if ("A".equals(code)) {
                        loadCodeStartWith = "B_";
                    } else if ("B".equals(code)) {
                        loadCodeStartWith = "A_";
                    }
                    String num = lastLoadCode.split("_")[1];
                    int nextCode = Integer.valueOf(num) + 1;
                    loadCode = loadCodeStartWith + nextCode;
                }
                loadCodeMap.put(vehicleInfo.getVehicleType(), loadCode);
                String storageUniqueId = Util.createId(siteId, "GROUND", locationId);
                Load load = new Load();
                String loadUniqueId = Util.createId(siteId, loadSpecification.getLoadTypeCode(), loadCode);
                load.setId(loadUniqueId);
                load.setAngle(90);
                load.setLoadCode(loadCode);
                load.setLoadSpecificationCode(loadSpecificationCode);
                load.setSiteId(siteId);
                load.setStorageUniqueId(storageUniqueId);
                List<Load> loadList = new ArrayList<>();
                loadList.add(load);
                this.saveLoad(loadList, true, true, false, siteId);
                break;
            }
        }
    }

    /**
     * 更新在载具满载率
     *
     * @param siteId
     * @param fullEfficiency
     * @param loadCode
     */
    public void updateLoadGoods(Integer siteId, String fullEfficiency, String loadCode) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<Load> loadList = siteMemory.getLoadByLoadCode(loadCode);
        if (CollectionUtils.isEmpty(loadList)) {
            loadList.forEach(load -> {
                load.setFullEfficiency(Float.valueOf(fullEfficiency));
            });
            this.saveLoad(loadList, true, true, true, siteId);
        }
    }

    /**
     * 储位里生成虚拟载具
     *
     * @param simulationLoadParams
     */
    public void generateSimulationLoads(SimulationLoadParams simulationLoadParams) {
        if (simulationLoadParams == null) return;
        Integer siteId = simulationLoadParams.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        Integer startLoadId = simulationLoadParams.getStartLoadCode();
        Integer loadNum = simulationLoadParams.getLoadNum();
        String loadSpecificationCode = simulationLoadParams.getLoadSpecificationCode();
        String areaCode = simulationLoadParams.getAreaCode();
        LoadSpecification loadSpecification = getLoadSpecificationByCode(siteId, loadSpecificationCode);
        Integer angle = simulationLoadParams.getAngle();
        SimulationLoadAddtionMode mode = simulationLoadParams.getMode();
        Map<String, String> additional = simulationLoadParams.getAdditional();
        if (loadNum == null || loadNum <= 0) return;//为给生成个数则跳过
        List<String> bindStorageGroupList = simulationLoadParams.getBindStorageGroupList();

        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (layout == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "添加虚拟载具失败,当前无激活地图!");
        }
        //先判断 是增量还是全量替换
        //如果是全量替换 根据传参储位组删除储位
        if (SimulationLoadAddtionMode.TOTAL.equals(mode)) {
            List<Load> loads = new ArrayList<>();
            if (CollectionUtils.isEmpty(bindStorageGroupList)) {
                //删除所有的 载具
                loads = commonSiteMemory.getAllLoads();
            } else {
                //删除提供的储位组里的载具
                for (String code : bindStorageGroupList) {
                    ResourceGroup storageGroup = resourceGroupRepository.findBySiteIdAndCode(siteId, code);
                    if (storageGroup != null && !CollectionUtils.isEmpty(storageGroup.getMembers())) {
                        List<String> members = storageGroup.getMembers();
                        //删除当前 储位绑定的载具
                        for (String member : members) {
                            Storage storage = commonSiteMemory.getStorageById(member);
                            if (storage != null) {
                                SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                                if (sysCell != null) {
                                    LockStoreCellValue lockStoreCellValue = storageLockService.getLoadsInStorage(siteId,
                                            storage.getId(), storage.getLocationId(), sysCell.getAreaCode());
                                    if (lockStoreCellValue != null) {
                                        String loadId = Util.createId(commonSiteMemory.getSiteId(),lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                                        Load load = commonSiteMemory.getLoadById(loadId);
                                        if (load != null) {
                                            loads.add(load);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!CollectionUtils.isEmpty(loads)) {
                List<String> ids = new ArrayList<>();
                for (Load load : loads) {
                    if (load != null) {
                        ids.add(load.getId());
                    }
                }
                deleteLoad(ids, siteId);
            }
        }
        // 获取添加到的点位
        //如果没有绑定的储位组 则全图选点
        //有绑定储位组 从储位组选点
        List<Storage> storageList = new ArrayList<>();
        if (CollectionUtils.isEmpty(bindStorageGroupList)) {
            Map<String, Storage> storageMap = commonSiteMemory.getStorageMap();
            if (!CollectionUtils.isEmpty(storageMap)) {
                storageMap.forEach((storageId, storage) -> {
                    if (storage != null) {
                        SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                        if (sysCell != null && (areaCode == null || areaCode.equals(sysCell.getAreaCode()))) {
                            LockStoreCellValue lockStoreCellValue = storageLockService.getLoadsInStorage(
                                    siteId, storage.getId(), storage.getLocationId(), sysCell.getAreaCode());
                            if (lockStoreCellValue == null) {
                                storageList.add(storage);
                            }
                        }
                    }
                });
            }
        } else {
            List<ResourceGroup> storageGroups = resourceGroupRepository.findAllBySiteIdAndCodeIn(siteId, bindStorageGroupList);
            if (!CollectionUtils.isEmpty(storageGroups)) {
                storageGroups.forEach(item -> {
                    List<String> members = item.getMembers();
                    if (!CollectionUtils.isEmpty(members)) {
                        members.forEach(x -> {
                            Storage storage = commonSiteMemory.getStorageById(x);
                            if (storage != null) {
                                SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                                if (sysCell != null && (areaCode == null || areaCode.equals(sysCell.getAreaCode()))) {
                                    LockStoreCellValue lockStoreCellValue = storageLockService.getLoadsInStorage(
                                            siteId, storage.getId(), storage.getLocationId(), sysCell.getAreaCode());
                                    if (lockStoreCellValue == null) {
                                        storageList.add(storage);
                                    }
                                }
                            }
                        });
                    }
                });
            }
        }

        //如果开始载具编号为null则认为按地面码生成
        //否则按开始编码递增 生成
        List<Load> saveList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(storageList)) {
            storageList.sort(Comparator.comparing(Storage::getId));
            int createNUm;
            if (storageList.size() >= loadNum) {
                createNUm = loadNum;
            } else {
                createNUm = storageList.size();
            }
            //按地面码生成
            String loadCode = null;
            Integer loadCodeNum = startLoadId;
            for (int i = 0; i < createNUm; i++) {
                Storage storage = storageList.get(i);
                if (storage != null) {
                    SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                    if (sysCell != null) {
                        Load load = new Load();
                        load.setSiteId(siteId);
                        if (startLoadId == null) {
                            loadCode = String.valueOf(storage.getLocationId());
                        } else {
                            boolean stop = false;
                            while (!stop) {
                                loadCode = String.valueOf(loadCodeNum);
                                String id = Util.createId(siteId, loadSpecification.getLoadTypeCode(), loadCode);
                                Load existLoad = commonSiteMemory.getLoadById(id);
                                if (existLoad == null) {
                                    stop = true;
                                }
                                loadCodeNum++;
                            }
                        }
                        if (loadCode == null) continue;
                        load.setLoadCode(loadCode);
                        load.setLoadSpecificationCode(loadSpecificationCode);
                        load.setAngle(angle);
                        load.setType(loadSpecification.getLoadTypeCode());
                        load.setStorageUniqueId(storage.getId());
                        load.setLocationId(storage.getLocationId());
                        load.setAreaCode(sysCell.getAreaCode());
                        String storageType = null;

                        storageType = storage.getStorageType();
                        if (!storageType.equals(ParamType.GROUND.toString())) {
                            if (storage.getStorageAngle() == null || storage.getModel() == null) {
                                continue;
                            }
                            load.setY(loadSpecification.getLength() / 2);
                            load.setX(loadSpecification.getWidth() / 2);
                        } else {
                            load.setX(sysCell.getX());
                            load.setY(sysCell.getY());
                        }
                        load.setAdditional(additional);
                        load = commonSiteMemory.saveLoad(load);
                        storageLockService.lockStorageForLoad(storage.getId(), sysCell, load, storageType);
                        saveList.add(load);
                    }
                }
            }
        } else {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_LOAD_NOSTORAGE);
        }
        if (!CollectionUtils.isEmpty(saveList)) {
            loadInterface(loadSpecification.getLoadTypeCode()).saveLoads(saveList);
            if (!CollectionUtils.isEmpty(saveList)) {
                saveList.forEach(load -> {
                    pushLoadEventToMonitor(load, null, null);
                });
            }
        }
    }

    /**
     * 校验载具是否正常
     */
    public List<LoadDTO> checkLoadIsNormal(Integer siteId, List<Load> loads) {
        if (CollectionUtils.isEmpty(loads)) {
            return new ArrayList<>();
        }
        List<LoadDTO> loadDTOs = new ArrayList<>();
        Map<String, String> vehicleLoads = new HashMap<>();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (VehicleInfo vehicleInfo : commonSiteMemory.getVehicleInfoMap().values()) {
            if (siteId.equals(vehicleInfo.getSiteId()) && !CollectionUtils.isEmpty(vehicleInfo.getContainers())) {
                for (Container container : vehicleInfo.getContainers()) {
                    if (container.getLoadUniqueId() != null) {
                        vehicleLoads.put(container.getLoadUniqueId(), vehicleInfo.getId());
                    }
                }
            }
        }
        for (Load load : loads) {
            LoadDTO loadDTO = Util.GSON.fromJson(Util.GSON.toJson(load), LoadDTO.class);
            loadDTO.setLoadStatus(getLoadStatus(loadDTO,vehicleLoads));
            loadDTO.setLoadSpecificationName(getLoadModelNameTranslation(load.getLoadSpecificationCode(),commonSiteMemory));
            loadDTOs.add(loadDTO);
        }
        return loadDTOs;
    }

    public String getLoadStatus(Load load,Map<String,String> vehicleLoads){
        if(load == null){
            return null;
        }
        LoadStatus loadStatus = LoadStatus.normal;
        Integer siteId = load.getSiteId();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String taskId = commonSiteMemory.getLoadLockMap().get(load.getId());
        if (!StringUtils.isEmpty(taskId)) {
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
            if (vehicleTask == null) {
                vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                if (vehicleTask == null) {
                    loadStatus = LoadStatus.taskError;
                }
            }
        }
        String storageId = load.getStorageUniqueId();
        if (StringUtils.isEmpty(storageId) && vehicleLoads.get(load.getId()) == null) {
            loadStatus = LoadStatus.noVehicle;
        }
        if (!StringUtils.isEmpty(storageId)){
            LockStoreCellValue lockStoreCellValue = storageLockService.getLoadsInStorage(siteId,storageId,null,null);
            if(lockStoreCellValue == null){
                loadStatus = LoadStatus.loseLock;
            }else {
                String loadId = Util.createId(siteId,lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
                if(!loadId.equals(load.getId())){
                    loadStatus = LoadStatus.lockError;
                }
            }
        }
        if (load.getAngle() == null){
            loadStatus = LoadStatus.noAngle;
        }
        if (load.getLoadSpecificationCode() == null){
            loadStatus = LoadStatus.noLoadModel;
        } else {
            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
            if(loadSpecification == null){
                loadStatus = LoadStatus.noLoadModel;
            }
        }
        return loadStatus.toString();
    }

    public String getLoadModelNameTranslation(String loadModel,CommonSiteMemory commonSiteMemory){
        String translation = null;
        if(loadModel != null){
            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(loadModel);
            if(loadSpecification != null){
                if(loadSpecification.getKey() != null){
                    translation = i18nService.getValueFromI18n(loadSpecification.getKey());
                }else{
                    translation = loadSpecification.getName();
                }
            }
        }
        if(translation == null){
            translation = loadModel;
        }
        return translation;
    }

    public String getLoadTypeNameTranslation(String type,CommonSiteMemory commonSiteMemory){
        String translation = null;
        if(type != null){
            LoadType loadType = commonSiteMemory.getLoadType(type);
            if(loadType != null){
                if(loadType.getName() != null){
                    translation = i18nService.getValueFromI18n(loadType.getName());
                }else{
                    translation = loadType.getNameTranslation();
                }
            }
        }
        if(translation == null){
            translation = type;
        }
        return translation;
    }

    public String getLoadTypeDescTranslation(String type,CommonSiteMemory commonSiteMemory){
        String translation = null;
        if(type != null){
            LoadType loadType = commonSiteMemory.getLoadType(type);
            if(loadType != null){
                if(loadType.getDesc() != null){
                    translation = i18nService.getValueFromI18n(loadType.getDesc());
                }else{
                    translation = loadType.getDescTranslation();
                }
            }
        }
        if(translation == null){
            translation = type;
        }
        return translation;
    }
}
