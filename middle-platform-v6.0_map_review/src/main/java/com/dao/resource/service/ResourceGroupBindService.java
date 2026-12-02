package com.dao.resource.service;

import com.dao.entity.action.ParamType;
import com.dao.entity.load.LoadType;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.StorageType;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.ScopeInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.resource.dto.BindDataDTO;
import com.dao.resource.dto.ResourceTypeDTO;
import com.dao.resource.entity.ResourceGroupBind;
import com.dao.resource.repository.ResourceGroupBindRepository;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.entity.VehicleTaskType;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;

@Component
@Slf4j
public class ResourceGroupBindService {
    @Autowired
    private ResourceGroupBindRepository resourceGroupBindRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @LazyInjectOnce
    private LoadService loadService;

    @Autowired
    private CustomTaskService customTaskService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    /**
     * 保存绑定资源组
     * @param siteId
     * @param resourceGroupBinds
     */
    public List<ResourceGroupBind> saveBindResourceGroup(Integer siteId, List<ResourceGroupBind> resourceGroupBinds) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<ResourceGroupBind> savedGroupBind = new ArrayList<>();
        for (ResourceGroupBind resourceGroupBind : resourceGroupBinds){
            ResourceGroupBind byBindCodeAndResourceCode = resourceGroupBindRepository.findBySiteIdAndBindCodeAndResourceCode(siteId,resourceGroupBind.getBindCode(), resourceGroupBind.getResourceCode());
            if (byBindCodeAndResourceCode == null){
                ResourceGroupBind result = resourceGroupBindRepository.save(resourceGroupBind);
                savedGroupBind.add(result);
            }
            if(resourceGroupBind.getResourceType() != null && (resourceGroupBind.getResourceType().contains("TASK") || resourceGroupBind.getResourceType().contains(ParamType.SCOPE.toString()))){
                String id = Util.createId(siteId,resourceGroupBind.getResourceType(),resourceGroupBind.getResourceCode());
                ResourceGroup resourceGroup = resourceGroupRepository.findById(id).orElse(null);
                if(resourceGroup == null){
                    resourceGroup = new ResourceGroup();
                    resourceGroup.setId(id);
                    resourceGroup.setCode(resourceGroupBind.getResourceCode());
                    resourceGroup.setGroupType(resourceGroupBind.getResourceType());
                    resourceGroup.setGroupName(resourceGroupBind.getResourceTypeName());
                    List<String> members = new ArrayList<>();
                    members.add(resourceGroupBind.getResourceCode());
                    resourceGroup.setMembers(members);
                    resourceGroup.setSiteId(resourceGroupBind.getSiteId());
                    resourceGroupRepository.save(resourceGroup);
                    siteMemory.saveResourceGroupMap(resourceGroup);
                }
            }

            if(resourceGroupBind.getBindType() != null && ("VEHICLE_TYPE".equals(resourceGroupBind.getBindType())
                    || "LOAD_TYPE".equals(resourceGroupBind.getBindType()) || (ParamType.LOAD+"_"+Constant.MODEL).equals(resourceGroupBind.getBindType()))){
                String id = Util.createId(siteId,resourceGroupBind.getBindType(),resourceGroupBind.getBindCode());
                ResourceGroup resourceGroup = resourceGroupRepository.findById(id).orElse(null);
                if(resourceGroup == null){
                    resourceGroup = new ResourceGroup();
                    resourceGroup.setId(id);
                    resourceGroup.setGroupName(resourceGroupBind.getBindName());
                    resourceGroup.setGroupType(resourceGroupBind.getBindType());
                    resourceGroup.setCode(resourceGroupBind.getBindCode());
                    List<String> members = new ArrayList<>();
                    members.add(resourceGroupBind.getBindCode());
                    resourceGroup.setMembers(members);
                    resourceGroup.setSiteId(resourceGroupBind.getSiteId());
                    resourceGroupRepository.save(resourceGroup);
                    siteMemory.saveResourceGroupMap(resourceGroup);
                }

            }
        }
        //更新到内存中
        List<ResourceGroupBind> allResourceGroupBind = resourceGroupBindRepository.findAllBySiteId(siteId);
        siteMemory.updateResourceBindMap(siteId, allResourceGroupBind);
        return savedGroupBind;
    }

    /**
     * 根据Id删除绑定关系
     * @param siteId
     * @param id
     */
    public void deleteBindResourceById(Integer siteId, String id) {
        resourceGroupBindRepository.deleteById(id);
        List<ResourceGroupBind> allResourceGroupBind = this.getAllResourceGroupBind(siteId);
        //更新到内存中
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        siteMemory.updateResourceBindMap(siteId, allResourceGroupBind);
    }

    /**
     * 根据siteId查询所有绑定关系
     * @param siteId
     * @return
     */
    public List<ResourceGroupBind> getAllResourceGroupBind(Integer siteId) {
        return resourceGroupBindRepository.findAllBySiteId(siteId);
    }

    /**
     * 获取绑定和被绑定的组关系
     * @param
     */
    public List<ResourceTypeDTO> getResourceBindMapping(Integer siteId) {
        List<ResourceTypeDTO> resourceTypeDTOList = new ArrayList<>();
        //小车类型/小车组
        List<String> vehicleBind = new ArrayList<>();
        vehicleBind.add(ParamType.LOAD+Constant.UNDERLINE+Constant.MODEL);
        vehicleBind.add(ParamType.LOAD.toString());
        vehicleBind.add(ParamType.CHARGER.toString());
        vehicleBind.add(ParamType.SCOPE.toString());
        vehicleBind.add(ParamType.ELEVATOR.toString());
        vehicleBind.add(ParamType.CHARGE_STRATEGY.toString());
        vehicleBind.add(ParamType.REST.toString());
        vehicleBind.add(ParamType.SAFETY.toString());
        //vehicleBind.add(ParamType.TASK.toString());
        vehicleBind.add(ParamType.TASK+Constant.UNDERLINE+ VehicleTaskType.CHARGE_RUN);
        vehicleBind.add(ParamType.TASK+Constant.UNDERLINE+ VehicleTaskType.EMPTY_RUN);
        vehicleBind.add(ParamType.TASK+Constant.UNDERLINE+ VehicleTaskType.RUN_TO_REST);
        vehicleBind.add(ParamType.TASK+Constant.UNDERLINE+ VehicleTaskType.RUN_TO_SAFETY_AREA);
        vehicleBind.add(ParamType.TASK+Constant.UNDERLINE+ VehicleTaskType.CARRY_LOAD);
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        //String translateKey = "platform.resource.group.type.";
        String translateKey = MessageConstant.PLATFORM_RESOURCE_GROUP_TYPE;
        String key;
        List<ResourceTypeDTO> vehicleBindList = new ArrayList<>();
        ResourceTypeDTO resourceTypeDTO;
        for (String bindType : vehicleBind){
            resourceTypeDTO = new ResourceTypeDTO();
            key = translateKey + bindType;
            String translateValue = i18nService.getValueFromI18nByLanguage(key, userLanguage);
            resourceTypeDTO.setName(translateValue);
            resourceTypeDTO.setResourceType(bindType);
            List<BindDataDTO> bindData = null;
            if(ParamType.SCOPE.toString().equals(bindType)){
                //todo
                bindData = this.getScopeBind(null);
            }else{
                bindData = this.getResourceByGroupOrType(siteId, bindType);
            }
            resourceTypeDTO.setBindData(bindData);
            vehicleBindList.add(resourceTypeDTO);
        }
        key = translateKey + ParamType.VEHICLE;
        String translateValue = i18nService.getValueFromI18nByLanguage(key, userLanguage);

        ResourceTypeDTO vehicleResourceType = new ResourceTypeDTO();
        vehicleResourceType.setResourceType(ParamType.VEHICLE.toString());
        vehicleResourceType.setName(translateValue);
        vehicleResourceType.setNeedBindResource(vehicleBindList);
        resourceTypeDTOList.add(vehicleResourceType);

        key = translateKey + ParamType.VEHICLE+Constant.UNDERLINE+ParamType.TYPE;
        translateValue = i18nService.getValueFromI18nByLanguage(key, userLanguage);
        vehicleResourceType = new ResourceTypeDTO();
        vehicleResourceType.setResourceType(ParamType.VEHICLE+Constant.UNDERLINE+ParamType.TYPE);
        vehicleResourceType.setName(translateValue);
        vehicleResourceType.setNeedBindResource(vehicleBindList);
        resourceTypeDTOList.add(vehicleResourceType);

        //载具类型/载具组
        List<String> loadBind = new ArrayList<>();
        loadBind.add(ParamType.STORE.toString());
        loadBind.add(ParamType.STORE + Constant.UNDERLINE + ParamType.TYPE);

        loadBind.add(ParamType.ELEVATOR.toString());
        List<ResourceTypeDTO> loadBindList = new ArrayList<>();
        for (String bindType : loadBind){
            resourceTypeDTO = new ResourceTypeDTO();
            key = translateKey + bindType;
            String value = i18nService.getValueFromI18nByLanguage(key, userLanguage);
            resourceTypeDTO.setName(value);
            resourceTypeDTO.setResourceType(bindType);
            List<BindDataDTO> bindData = this.getResourceByGroupOrType(siteId, bindType);
            resourceTypeDTO.setBindData(bindData);
            loadBindList.add(resourceTypeDTO);
        }
        key = translateKey + ParamType.LOAD;
        String value = i18nService.getValueFromI18nByLanguage(key, userLanguage);
        ResourceTypeDTO loadResourceTypeDTO = new ResourceTypeDTO();
        loadResourceTypeDTO.setName(value);
        loadResourceTypeDTO.setResourceType(ParamType.LOAD.toString());
        loadResourceTypeDTO.setNeedBindResource(loadBindList);
        resourceTypeDTOList.add(loadResourceTypeDTO);

        key = translateKey + ParamType.LOAD + Constant.UNDERLINE + Constant.MODEL;
        value = i18nService.getValueFromI18nByLanguage(key, userLanguage);
        loadResourceTypeDTO = new ResourceTypeDTO();
        loadResourceTypeDTO.setName(value);
        loadResourceTypeDTO.setResourceType(ParamType.LOAD + Constant.UNDERLINE + Constant.MODEL);
        loadResourceTypeDTO.setNeedBindResource(loadBindList);
        resourceTypeDTOList.add(loadResourceTypeDTO);
        return resourceTypeDTOList;
    }

    public List<BindDataDTO> getResourceByGroupOrType(Integer siteId, String type){
        List<BindDataDTO> resourceList = new ArrayList<>();
        if(type.contains("TYPE")){
            if (type.contains("LOAD")){
                Collection<LoadType> allLoadType = loadService.getAllLoadType(siteId);
                BindDataDTO bindDataDTO;
                for (LoadType loadType : allLoadType){
                    bindDataDTO = new BindDataDTO();
                    bindDataDTO.setCode(loadType.getCode());
                    bindDataDTO.setName(i18nService.getValueFromI18n(loadType.getName()));
                    resourceList.add(bindDataDTO);
                }
            }
            if (type.contains("STORE")){
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                Map<String,StorageType> storeTypes = commonSiteMemory.getAllStorageType();
                BindDataDTO bindDataDTO;
                String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE;
                for (StorageType storageType : storeTypes.values()){
                    bindDataDTO = new BindDataDTO();
                    bindDataDTO.setCode(storageType.getCode());
                    String key = storageKey + storageType.getName();
                    String translation = i18nService.getValueFromI18n(key);
                    if(translation.equals(key)){
                        translation = i18nService.getValueFromI18n(storageType.getName());
                    }
                    bindDataDTO.setName(translation);
                    resourceList.add(bindDataDTO);
                }
            }
        }else if (type.contains("TASK")){
//            Map<String, CustomTask> customTaskMap = GlobalMemory.customTaskMap;
//            resourceList.addAll(customTaskMap.values());
            List<CustomTask> allCustomTask = customTaskService.getAllCustomTaskBySiteId(siteId);
            BindDataDTO bindDataDTO;
            for (CustomTask customTask : allCustomTask){
                bindDataDTO = new BindDataDTO();
                bindDataDTO.setCode(customTask.getCode());
                bindDataDTO.setName(customTask.getName());
                resourceList.add(bindDataDTO);
            }
        }else if (type.contains(ParamType.SCOPE.toString())){

        }else {
            List<ResourceGroup> resourceGroupByType = resourceGroupService.getResourceGroupByType(siteId, type);
            BindDataDTO bindDataDTO;
            for (ResourceGroup resourceGroup : resourceGroupByType){
                if(!resourceGroup.isSystem()){
                    bindDataDTO = new BindDataDTO();
                    bindDataDTO.setCode(resourceGroup.getCode());
                    bindDataDTO.setName(resourceGroup.getGroupName());
                    resourceList.add(bindDataDTO);
                }
            }
        }
        return resourceList;
    }

    public List<BindDataDTO> getScopeBind(List<String> supportMapIds){
        List<BindDataDTO> resourceList = new ArrayList<>();
        if(!CollectionUtils.isEmpty(supportMapIds)){
            Map<String,BindDataDTO> bindDataDTOMap = new HashMap<>();
            for(String mapId : supportMapIds){
                MatrixMap matrixMap = matrixMapService.getMemoryMatrixMap(mapId);
                if(matrixMap != null){
                    for(ScopeInfo scope : matrixMap.getRouteMap().values()){
                        String key = scope.getId();
                        String name = matrixMap.getName()+"-"+scope.getName();
                        if(bindDataDTOMap.get(key) == null){
                            BindDataDTO bindDataDTO = new BindDataDTO();
                            bindDataDTO.setCode(key);
                            bindDataDTO.setName(name);
                            bindDataDTOMap.put(key,bindDataDTO);
                        }
                    }
                }
            }
        }
        return resourceList;
    }
}
