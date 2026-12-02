package com.dao.sso.service;


import com.dao.certificate.CertificateInfo;
import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.service.SystemInfoService;
import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.*;
import com.dao.init.MemoryInitService;
import com.dao.init.SiteLockService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.load.LoadRepository;
import com.dao.load.LoadService;
import com.dao.load.LoadSpecificationRepository;
import com.dao.load.LoadTypeRepository;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.matrixMap.entity.logic.LogicMapArea;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.plugin.PluginProgram;
import com.dao.plugin.PluginProgramRepository;
import com.dao.plugin.PluginService;
import com.dao.resource.entity.CustomTaskTrigger;
import com.dao.resource.entity.ResourceGroupBind;
import com.dao.resource.repository.ResourceGroupBindRepository;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.resource.service.CustomTriggerService;
import com.dao.resource.service.ResourceGroupBindService;
import com.dao.resource.service.ResourceGroupService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.SiteCloneDTO;
import com.dao.sso.entity.Site;
import com.dao.sso.entity.UserSite;
import com.dao.sso.repository.SiteRepository;
import com.dao.storage.StorageModelRepository;
import com.dao.storage.StorageRepository;
import com.dao.storage.StorageService;
import com.dao.storage.StorageTypeRepository;
import com.dao.task.TaskHoursStrategyRepository;
import com.dao.task.TaskLimiterRepository;
import com.dao.task.TaskLimiterService;
import com.dao.task.TaskStrategyService;
import com.dao.task.entity.TaskHoursStrategy;
import com.dao.task.entity.TaskLimiter;
import com.dao.traffic.TrafficLockService;
import com.dao.traffic.TrafficStrategy;
import com.dao.traffic.TrafficStrategyRepository;
import com.dao.traffic.TrafficStrategyService;
import com.dao.util.BeanCopyPropertiesUtils;
import com.dao.util.PropertyUtil;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleFindDTO;
import com.dao.vehicle.dto.VehicleModelDTO;
import com.dao.vehicle.repository.VehicleToolingModelRepository;
import com.dao.vehicle.repository.VehicleTypeRepository;
import com.dao.vehicle.service.VehicleService;
import com.dao.vehicle.service.VehicleToolingModelService;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * @author wangrifeng
 * @date 2019-01-28 15:33
 */
@Service("SiteService")
@Slf4j
public class SiteService {

    @Autowired
    private SiteRepository siteRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private UserSiteService userSiteService;

    @Autowired
    private SystemInfoService systemInfoService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private MatrixMapService matrixMapService;

    @Autowired
    private VehicleTypeRepository vehicleTypeRepository;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private PluginProgramRepository pluginProgramRepository;

    @Autowired
    private PluginService pluginService;

    @Autowired
    private StorageTypeRepository storageTypeRepository;

    @Autowired
    private StorageRepository storageRepository;

    @Autowired
    private StorageModelRepository storageModelRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private LoadTypeRepository loadTypeRepository;

    @Autowired
    private LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private LoadService loadService;

    @Autowired
    private ResourceGroupBindRepository resourceGroupBindRepository;

    @Autowired
    private ResourceGroupBindService resourceGroupBindService;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private VehicleToolingModelRepository vehicleToolingModelRepository;

    @Autowired
    private VehicleToolingModelService vehicleToolingModelService;

    @Autowired
    private TrafficLockService trafficLockService;

    @Autowired
    private TaskHoursStrategyRepository taskHoursStrategyRepository;

    @Autowired
    private TaskStrategyService taskStrategyService;

    @Autowired
    private TrafficStrategyRepository trafficStrategyRepository;

    @Autowired
    private TrafficStrategyService trafficStrategyService;

    @Autowired
    private TargetLocationLockService targetLocationLockService;

    @Autowired
    private TaskLimiterRepository taskLimiterRepository;

    @Autowired
    private TaskLimiterService taskLimiterService;

    @LazyInjectOnce
    private SiteLockService siteLockService;

    @LazyInjectOnce
    private CustomTaskService customTaskService;

    @LazyInjectOnce
    private CustomTriggerService customTriggerService;

    /**
     * 保存site
     * @param site
     * @return
     */
    public ResultDTO saveSite(Site site){
        ResultDTO result = new ResultDTO();

        Long quantity = siteRepository.count();
        log.debug("验证site数量，site数量:"+ Util.GSON.toJson(quantity));
        LimitValidationDTO message = null;
        try {
            CertificateInfo systemInfoDTO = commonSiteMemoryManager.getSystemInfoDTO();
            message = systemInfoService.checkSites(quantity.intValue(), systemInfoDTO);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if(message != null && !message.isValid()){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(message.getMessage());
            return result;
        }
        Site s = siteRepository.findSiteBySiteId(site.getSiteId());
        if (s != null){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.site_IS_EXIST));
            return result;
        }
        site.setCreatedByUser(UserThreadLocalManager.getUserName());
        site.setUpdatedByUser(UserThreadLocalManager.getUserName());
        Site resultSite = siteRepository.save(site);

        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        result.setData(resultSite);
        return result;
    }

    /**
     * 修改site
     * @param site
     * @return
     */
    public ResultDTO updateSite(Site site){
        ResultDTO result = new ResultDTO();
        Site s = siteRepository.findSiteBySiteId(site.getSiteId());
        if (s != null && !s.getId().equals(site.getId())){
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.site_IS_EXIST));
            return result;
        }
        boolean initMemory = false;
        if((site.getDisabled() == null || !site.getDisabled()) && s != null && s.getDisabled() != null && s.getDisabled()){
            initMemory = true;
        }
        siteRepository.deleteById(site.getId());
        if(s != null){
            site.setCreatedByUser(s.getCreatedByUser());
            site.setCreateTime(s.getCreateTime());
        }
        site.setUpdatedByUser(UserThreadLocalManager.getUserName());
        site.setUpdateTime(LocalDateTime.now());
        siteRepository.save(site);
        if(initMemory){
            Set<Integer> siteIds = new HashSet<>();
            siteIds.add(site.getSiteId());
            siteLockService.allCommonSiteMemoryInit(siteIds);
            siteLockService.initThread(siteIds);
        }
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 删除site
     * @param id
     * @return
     */
    public ResultDTO deleteSiteById(String id){
        ResultDTO result = new ResultDTO();
        Site site = getSiteById(id);
        if (site != null){
            siteRepository.deleteById(id);
            List<UserSite> userSites = userSiteService.getUserSiteBySiteId(site.getSiteId());
            if (!CollectionUtils.isEmpty(userSites)){
                for (UserSite userSite : userSites){
                    userSiteService.deleteUserSiteById(userSite.getId());
                }
            }
        }
        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 根据siteId查询site
     * @param siteId
     * @return
     */
    public Site querySiteBySiteId(Integer siteId){
        if (siteId == null){
            return null;
        }
        Site site = siteRepository.findSiteBySiteId(siteId);
        return site;
    }

    /**
     * 根据用户id查询site
     * @param userId
     * @return
     */
    public List<Site> querySiteByUserId(String userId){
        List<Site> sites = new ArrayList<>();
        List<UserSite> userSites = userSiteService.getUserSiteByUserId(userId);
        if (!CollectionUtils.isEmpty(userSites)){
            for (UserSite userSite : userSites){
                Site site = siteRepository.findSiteBySiteId(userSite.getSiteId());
                sites.add(site);
            }
        }
        return sites;
    }

    /**
     * 查询所有site列表
     * @return
     */
    public List<Site> querySiteList(){
        List<Site> sites = siteRepository.findAll();
        for(Site site : sites){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(site.getSiteId());
            site.setVehicleCount(commonSiteMemory.getVehicleMap().size());
            site.setTaskCount(commonSiteMemory.getPipelineTaskMap().size()+commonSiteMemory.getExecuteTaskMap().size());
        }
        return sites;
    }

    public Set<Integer> querySites(){
        List<Site> sites = siteRepository.findAll();
        return sites.stream().filter(site -> site.getDisabled() == null || !site.getDisabled()).map(Site::getSiteId).collect(Collectors.toSet());
    }

    /**
     * 根据id获取site
     * @param id
     * @return
     */
    public Site getSiteById(String id){
        Site site = null;
        Optional<Site> optional = siteRepository.findById(id);
        if (optional != null){
            site = optional.get();
        }
        return site;
    }

    public void cloneSite(SiteCloneDTO siteCloneDTO){
        Integer cloneSiteId = siteCloneDTO.getSourceSiteId();
        Integer targetSiteId = siteCloneDTO.getTargetSiteId();
        boolean needClear = siteCloneDTO.isNeedClear();
        if(cloneSiteId != null && targetSiteId != null){
            Site cloneSite = siteRepository.findSiteBySiteId(cloneSiteId);
            if(cloneSite == null){
                return;
            }
            Site site = siteRepository.findSiteBySiteId(targetSiteId);
            if(site == null){
                site = Util.GSON.fromJson(Util.GSON.toJson(cloneSite),Site.class);
                site.setId(null);
                site.setSiteId(targetSiteId);
                saveSite(site);
            }
            //恢复设备类型信息
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(targetSiteId);
            if(needClear){
                clearSiteResource(targetSiteId);
            }
            Layout layout = matrixMapService.getActiveMapBySiteId(cloneSiteId);
            Map<String,String> matrixMapIds = new HashMap<>();
            if(layout != null){
                String layoutId = layout.getId();
                String targetLayoutId = ObjectId.get().toString();
                Map<String,MatrixMap> matrixMapMap = matrixMapService.getMatrixMapBySiteAndSiteMapArea(cloneSiteId,layoutId,null);
                if(!CollectionUtils.isEmpty(matrixMapMap)){
                    for(MatrixMap matrixMap : matrixMapMap.values()){
                        String mapId = matrixMap.getId();
                        matrixMap.setId(null);
                        matrixMap.setSiteId(targetSiteId);
                        matrixMap.setLayoutId(targetLayoutId);
                        MatrixMap result = matrixMapService.saveMap(matrixMap,targetSiteId);
                        matrixMapIds.put(mapId,result.getId());
                    }
                }
                layout.setId(targetLayoutId);
                layout.setSiteId(targetSiteId);
                if(!CollectionUtils.isEmpty(layout.getAreaList())){
                    for(LogicMap logicMap : layout.getAreaList().values()){
                        if(logicMap.getMapList() != null){
                            Map<String, LogicMapArea> logicMapAreaMap = new HashMap<>();
                            for(LogicMapArea logicMapArea : logicMap.getMapList().values()){
                                String id = matrixMapIds.get(logicMapArea.getId());
                                if(id != null){
                                    logicMapArea.setId(id);
                                    logicMapAreaMap.put(id,logicMapArea);
                                }
                            }
                            logicMap.setMapList(logicMapAreaMap);
                        }
                    }
                }
                Layout result = matrixMapService.saveSiteMap(layout);
                matrixMapService.activeMap(result);
            }

            //初始化任务策略
            List<TaskHoursStrategy> taskHoursStrategies = taskHoursStrategyRepository.findBySiteId(cloneSiteId);
            for(TaskHoursStrategy taskHoursStrategy : taskHoursStrategies){
                taskHoursStrategy.setId(null);
                taskHoursStrategy.setSiteId(targetSiteId);
                taskStrategyService.saveTaskHoursStrategy(taskHoursStrategy,targetSiteId);
            }

            //初始化锁格策略
            List<TrafficStrategy> trafficStrategies = trafficStrategyRepository.findBySiteId(cloneSiteId);
            for(TrafficStrategy trafficStrategy : trafficStrategies){
                trafficStrategy.setId(null);
                trafficStrategy.setSiteId(targetSiteId);
                trafficStrategyService.saveTrafficStrategy(trafficStrategy,targetSiteId);
            }

            List<CustomTask> customTasks = customTaskService.getCustomTaskBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(customTasks)){
                for(CustomTask customTask : customTasks){
                    customTask.setId(null);
                    customTask.setSiteId(targetSiteId);
                    customTaskService.saveCustomTask(customTask);
                }
            }


            List<CustomTaskTrigger> customTaskTriggers = customTriggerService.getAllCustomTaskTrigger(null,cloneSiteId);
            if(!CollectionUtils.isEmpty(customTaskTriggers)){
                for(CustomTaskTrigger customTaskTrigger : customTaskTriggers){
                    customTaskTrigger.setId(null);
                    customTaskTrigger.setSiteId(targetSiteId);
                }
                customTriggerService.saveCustomTaskTrigger(customTaskTriggers,targetSiteId);
            }


            try {
                List<PluginProgram> pluginPrograms = pluginProgramRepository.findBySiteIdAndDisabled(cloneSiteId,false);
                pluginService.savePluginPrograms(targetSiteId,pluginPrograms);
            }catch (Exception e){
                log.error("复制插件清单异常:"+Util.getExceptionInfo(e));
            }

            List<StorageType> storageTypes = storageTypeRepository.findAllBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(storageTypes)){
                storageTypes.forEach(storageType -> {
                    storageType.setSiteId(targetSiteId);
                    storageType.setId(null);
                    storageService.saveStorageType(storageType);
                });
            }

            //恢复储位到内存
            List<Storage> storageList = storageRepository.findAllBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(storageList)){
                for(Storage storage : storageList){
                    storage.setId(null);
                    storage.setSiteId(targetSiteId);
                }
                storageService.saveStorages(targetSiteId,storageList);
            }
            //恢复载具类型到内存
            List<LoadType> loadTypeList = loadTypeRepository.findAllBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(loadTypeList)){
                loadTypeList.forEach(load->{
                    try {
                        load.setSiteId(targetSiteId);
                        load.setId(null);
                        loadService.saveLoadType(load);
                    }catch (Exception e){
                        log.error("复制载具类型出现异常:"+Util.getExceptionInfo(e));
                    }
                });
            }
            List<LoadSpecification> loadSpecifications = loadSpecificationRepository.findBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(loadSpecifications)){
                //commonSiteMemory.setLoadSpecificationRepository(loadSpecificationRepository);
                loadSpecifications.forEach(load->{
                    try {
                        load.setId(null);
                        load.setSiteId(targetSiteId);
                        loadService.saveLoadSpecification(targetSiteId,load);
                    }catch (Exception e){
                        log.error("复制载具规格出现异常:"+Util.getExceptionInfo(e));
                    }
                });
            }
            //恢复载具到内存
            List<Load> loadList = loadRepository.findAllBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(loadList)){
                loadList.forEach(load->{
                    load.setId(null);
                    load.setSiteId(targetSiteId);
                });
                loadService.saveLoad(loadList,true,true,false,targetSiteId);
            }



            //恢复组绑定关系到内存
            try {
                List<ResourceGroup> allResourceGroup = resourceGroupRepository.findAllBySiteId(cloneSiteId);
                if (!CollectionUtils.isEmpty(allResourceGroup)){
                    for(ResourceGroup resourceGroup : allResourceGroup){
                        resourceGroup.setId(null);
                        resourceGroup.setSiteId(targetSiteId);
                        resourceGroupService.saveOneResourceGroup(resourceGroup,resourceGroup.getCode());
                    }
                }
                List<ResourceGroupBind> allResourceBind = resourceGroupBindRepository.findAllBySiteId(cloneSiteId);
                if (!CollectionUtils.isEmpty(allResourceBind)){
                    for(ResourceGroupBind resourceGroupBind : allResourceBind){
                        resourceGroupBind.setId(null);
                        resourceGroupBind.setSiteId(targetSiteId);
                    }
                    resourceGroupBindService.saveBindResourceGroup(targetSiteId,allResourceBind);
                }

            }catch (Exception e){
                log.error("复制资源组及其绑定关系出现异常:"+Util.getExceptionInfo(e));
            }

            //恢复工装模型
            try {
                List<VehicleToolingModel> vehicleToolingModels = vehicleToolingModelRepository.findAllBySiteId(cloneSiteId);
                for (VehicleToolingModel vehicleToolingModel : vehicleToolingModels) {
                    vehicleToolingModel.setId(null);
                    vehicleToolingModel.setSiteId(targetSiteId);
                    vehicleToolingModelService.save(targetSiteId,vehicleToolingModel);
                }

            }catch (Exception e){
                log.error("复制恢复工装模型出现异常:"+Util.getExceptionInfo(e));
            }


            List<VehicleType> vehicleTypes = vehicleTypeRepository.findBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(vehicleTypes)){
                for(VehicleType vehicleType : vehicleTypes){
                    vehicleType.setId(null);
                    vehicleType.setSiteId(targetSiteId);
                    vehicleService.saveVehicleType(vehicleType);
                }
            }
            List<VehicleModel> vehicleModels = vehicleService.findAllVehicleModelBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(vehicleModels)){
                for(VehicleModel vehicleModel : vehicleModels){
                    try {
                        vehicleModel.setId(null);
                        vehicleModel.setSiteId(targetSiteId);
                        if(!CollectionUtils.isEmpty(vehicleModel.getSupportMapIds())){
                            List<String> mapIds = new ArrayList<>();
                            for(String mapId : vehicleModel.getSupportMapIds()){
                                if(matrixMapIds.containsKey(mapId)){
                                    mapIds.add(matrixMapIds.get(mapId));
                                }
                            }
                            vehicleModel.setSupportMapIds(mapIds);
                        }
                        VehicleModelDTO vehicleModelDTO = new VehicleModelDTO();
                        BeanUtils.copyProperties(vehicleModel, vehicleModelDTO, BeanCopyPropertiesUtils.getNullPropertyNames(vehicleModel));
                        vehicleModelDTO.setDimension(vehicleModel.getGeoModel().getDimension());
                        vehicleService.saveVehicleModel(targetSiteId,vehicleModelDTO);
                    }catch (Exception e){
                        log.error("复制车辆规格失败:"+Util.getExceptionInfo(e));
                    }

                }
            }
            //模拟小车内存初始化
            List<Vehicle> vehicles = vehicleService.findVehicleBySiteId(cloneSiteId);
            List<VehicleInfo> vehicleInfos = vehicleService.getVehicleInfoBySiteId(cloneSiteId);
            Map<String,VehicleInfo> vehicleInfoMap = vehicleInfos.stream().collect(Collectors.toMap(VehicleInfo::getId, Function.identity(),(key1, key2)->key2));
            List<VehicleFindDTO> vehicleFindDTOS = new ArrayList<>();
            for(Vehicle vehicle : vehicles){
                try {
                    if(vehicle.getId() == null){
                        continue;
                    }
                    VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicle.getId());
                    if(vehicleInfo == null){
                        continue;
                    }
                    String id = Util.createId(targetSiteId,vehicle.getVehicleModel(),vehicle.getVehicleCode());
                    vehicle.setId(id);
                    vehicle.setSiteId(targetSiteId);
                    vehicleInfo.setId(id);
                    vehicleInfo.setSiteId(targetSiteId);
                    vehicleService.saveVehicle(vehicle);
                    vehicleService.saveVehicleInfo(vehicleInfo);


                    VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicle.getVehicleModel());
                    if(vehicleModel != null){

                        try {
                            trafficLockService.vehicleLogin(vehicleInfo,vehicleModel);
                        } catch (Exception e) {
                            log.error("小车["+vehicle.getId()+"]恢复内存(恢复锁格)失败:"+Util.getExceptionInfo(e));
                        }
                        targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(),vehicleInfo);
                        targetLocationLockService.unlockTargetCellPerVehicle(vehicleInfo);
                        vehicleInfo.setActionProgressMap(null);
                        commonSiteMemory.getVehicleInfoMap().put(vehicleInfo.getId(),vehicleInfo);
                    }

                    if((vehicle.getIsSimulator() != null && vehicle.getIsSimulator()) || vehicle.getFindType() != null){
                        VehicleStatusDTO vehicleStatusDTO = new VehicleStatusDTO();
                        vehicleStatusDTO.setSiteId(vehicle.getSiteId());
                        vehicleStatusDTO.setVehicleModel(vehicle.getVehicleModel());
                        vehicleStatusDTO.setBattery(vehicleInfo.getBattery());
                        vehicleStatusDTO.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
                        vehicleStatusDTO.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
                        vehicleStatusDTO.setCurrentNaviId(vehicleInfo.getCurrentNaviId());
                        vehicleStatusDTO.setLocationId(vehicleInfo.getCurrentLocationId());
                        vehicleStatusDTO.setNAngle(vehicleInfo.getNaviDirection());
                        vehicleStatusDTO.setAngle(vehicleInfo.getDirection());
                        vehicleStatusDTO.setContainers(vehicleInfo.getContainers());
                        vehicleStatusDTO.setBaseInfo(vehicle.getBaseInfo());
                        vehicleStatusDTO.setBrand(vehicle.getBrand());
                        vehicleStatusDTO.setIsSimulator(vehicle.getIsSimulator());
                        vehicleStatusDTO.setX(vehicleInfo.getX());
                        vehicleStatusDTO.setY(vehicleInfo.getY());
                        vehicleStatusDTO.setVehicleType(vehicle.getVehicleType());
                        vehicleStatusDTO.setVehicleModel(vehicle.getVehicleModel());
                        vehicleStatusDTO.setAdapterType(vehicleModel.getAdapterType());
                        vehicleStatusDTO.setVehicleCode(vehicle.getVehicleCode());
                        vehicleStatusDTO.setAreaCode(vehicleInfo.getAreaCode());
                        vehicleStatusDTO.setMapId(vehicleInfo.getCurrentMapId());
                        VehicleFindDTO vehicleFindDTO = new VehicleFindDTO();
                        vehicleFindDTO.setSiteId(vehicle.getSiteId());
                        vehicleFindDTO.setVehicleAdapter(vehicleModel.getAdapterType());
                        vehicleFindDTO.setIsSimulator(vehicle.getIsSimulator());
                        vehicleFindDTO.setVehicleStatusDTO(vehicleStatusDTO);
                        vehicleFindDTO.setType(vehicle.getFindType());
                        vehicleFindDTO.setParams(vehicle.getFindParams());
                        vehicleFindDTOS.add(vehicleFindDTO);
                    }
                }catch (Exception e){
                    log.error("小车["+vehicle.getId()+"]恢复内存失败:"+Util.getExceptionInfo(e));
                }
            }

            //恢复限流器
            List<TaskLimiter> taskLimiters = taskLimiterRepository.findBySiteId(cloneSiteId);
            if(!CollectionUtils.isEmpty(taskLimiters)){
                for(TaskLimiter taskLimiter : taskLimiters){
                    if(taskLimiter.getLimitType() != null && taskLimiter.getLimitNum() != null){
                        taskLimiter.setId(null);
                        taskLimiter.setSiteId(targetSiteId);
                        taskLimiterService.saveTaskLimit(targetSiteId,taskLimiter);
                    }
                }
            }

            Map<String, MemoryInitService> memoryInitServiceMap = SpringUtil.getApplicationContext().getBeansOfType(MemoryInitService.class);
            //rmsLogService.debug(null,"恢复插件内存[{}]",Util.GSON.toJson(memoryInitServiceMap));
            if(!CollectionUtils.isEmpty(memoryInitServiceMap)){
                for(Map.Entry<String,MemoryInitService> memoryInitServiceEntry : memoryInitServiceMap.entrySet()){
                    String key = memoryInitServiceEntry.getKey();
                    MemoryInitService memoryInitService = memoryInitServiceEntry.getValue();
                    try {
                        memoryInitService.cloneMemory(cloneSiteId,targetSiteId);
                    }catch (Throwable e){
                        log.error("复制插件"+key+"内存失败:"+Util.getExceptionInfo(e));
                    }
                }
            }



            //模拟器登陆
            if(!CollectionUtils.isEmpty(vehicleFindDTOS)){
                for(VehicleFindDTO vehicleFindDTO : vehicleFindDTOS){
                    try {
                        vehicleService.findVehicle(vehicleFindDTO);
                    }catch (Exception e){
                        log.error("小车["+vehicleFindDTO.getVehicleStatusDTO().getVehicleCode()+"]恢复内存失败:"+Util.getExceptionInfo(e));
                    }
                }
            }
        }
    }


    public void clearSiteResource(Integer targetSiteId){

        List<TaskHoursStrategy> taskHoursStrategies = taskHoursStrategyRepository.findBySiteId(targetSiteId);
        if(!CollectionUtils.isEmpty(taskHoursStrategies)){
            for(TaskHoursStrategy taskHoursStrategy : taskHoursStrategies){
                taskHoursStrategyRepository.delete(taskHoursStrategy);
            }
        }

        List<TrafficStrategy> trafficStrategies = trafficStrategyRepository.findBySiteId(targetSiteId);
        if(!CollectionUtils.isEmpty(trafficStrategies)){
            for(TrafficStrategy trafficStrategy : trafficStrategies){
                trafficStrategyRepository.delete(trafficStrategy);
            }
        }

        List<TaskLimiter> taskLimiters = taskLimiterRepository.findBySiteId(targetSiteId);
        taskLimiterService.deleteTaskLimitById(targetSiteId,taskLimiters.stream().map(TaskLimiter::getId).collect(Collectors.toList()));

        List<CustomTaskTrigger> customTaskTriggers = customTriggerService.getAllCustomTaskTrigger(null,targetSiteId);
        if(!CollectionUtils.isEmpty(customTaskTriggers)){
            customTriggerService.deleteCustomTaskTriggerById(customTaskTriggers.stream().map(CustomTaskTrigger::getId).collect(Collectors.toList()), targetSiteId);
        }

        List<CustomTask> customTasks = customTaskService.getCustomTaskBySiteId(targetSiteId);
        if(!CollectionUtils.isEmpty(customTasks)){
            customTaskService.deleteAllCustomTaskByIds(customTasks.stream().map(CustomTask::getId).collect(Collectors.toList()), targetSiteId);
        }

        List<PluginProgram> pluginPrograms = pluginProgramRepository.findBySiteId(targetSiteId);
        pluginService.deletePluginProgramsByIds(pluginPrograms.stream().map(PluginProgram::getId).collect(Collectors.toList()));

        List<ResourceGroupBind> allResourceBind = resourceGroupBindRepository.findAllBySiteId(targetSiteId);
        for(ResourceGroupBind resourceGroupBind : allResourceBind){
            resourceGroupBindService.deleteBindResourceById(targetSiteId,resourceGroupBind.getId());
        }

        List<ResourceGroup> allResourceGroup = resourceGroupRepository.findAllBySiteId(targetSiteId);
        resourceGroupService.batchDeleteResourceGroup(targetSiteId,allResourceGroup.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));

        List<Load> loadList = loadRepository.findAllBySiteId(targetSiteId);
        loadService.deleteLoad(loadList.stream().map(Load::getId).collect(Collectors.toList()), targetSiteId);

        storageService.deleteStorageBySiteId(targetSiteId);

        List<Vehicle> vehicles = vehicleService.findVehicleBySiteId(targetSiteId);
        if(!CollectionUtils.isEmpty(vehicles)){
            vehicleService.vehicleLogout(targetSiteId,null,vehicles.stream().map(Vehicle::getId).collect(Collectors.toList()));
        }

        List<LoadSpecification> loadSpecifications = loadSpecificationRepository.findBySiteId(targetSiteId);
        loadService.deleteLoadSpecification(loadSpecifications.stream().map(LoadSpecification::getId).collect(Collectors.toList()));

        List<LoadType> loadTypeList = loadTypeRepository.findAllBySiteId(targetSiteId);
        loadService.deleteLoadType(loadTypeList.stream().map(LoadType::getId).collect(Collectors.toList()));

        List<StorageType> storageTypes = storageTypeRepository.findAllBySiteId(targetSiteId);
        if(!CollectionUtils.isEmpty(storageTypes)){
            storageTypes.forEach(storageType -> {
                storageService.deleteStorageType(storageType);
            });
        }

        List<VehicleToolingModel> vehicleToolingModels = vehicleToolingModelRepository.findAllBySiteId(targetSiteId);
        for(VehicleToolingModel vehicleToolingModel : vehicleToolingModels){
            vehicleToolingModelService.delete(targetSiteId,vehicleToolingModel.getId());
        }

        List<VehicleModel> vehicleModels = vehicleService.findAllVehicleModelBySiteId(targetSiteId);
        if(!CollectionUtils.isEmpty(vehicleModels)){
            try {
                vehicleService.deleteVehicleModel(targetSiteId,vehicleModels.stream().map(VehicleModel::getCode).collect(Collectors.toList()));
            }catch (Exception e){
                log.error("清除小车规格异常:"+Util.getExceptionInfo(e));
            }
        }

        List<VehicleType> vehicleTypes = vehicleTypeRepository.findBySiteId(targetSiteId);
        if(!CollectionUtils.isEmpty(vehicleTypes)){
            for(VehicleType vehicleType : vehicleTypes){
                vehicleService.deleteVehicleType(targetSiteId,vehicleType.getCode());
            }
        }

        List<Layout> layouts = matrixMapService.getSiteMapIdList(targetSiteId);
        if(!CollectionUtils.isEmpty(layouts)){
            for(Layout layout : layouts){
                matrixMapService.deleteSiteMap(layout.getId());
            }
        }

    }

}
