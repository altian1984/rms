package com.dao.resource.service;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.storage.Storage;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.load.LoadRepository;
import com.dao.load.LoadService;
import com.dao.resource.dto.ResourceGroupDTO;
import com.dao.resource.dto.ResourceGroupResponseDTO;
import com.dao.resource.dto.ResourceTypeDTO;
import com.dao.entity.resource.ResourceGroup;
import com.dao.resource.repository.ResourceGroupBindRepository;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.storage.StorageRepository;
import com.dao.translate.I18nService;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import java.util.*;
import java.util.stream.Collectors;


@Component
@Slf4j
public class ResourceGroupService {
    @Autowired
    I18nService i18nService;

    @Autowired
    ResourceGroupRepository resourceGroupRepository;

    @Autowired
    StorageRepository storageRepository;

    @Autowired
    LoadRepository loadRepository;

    @Autowired
    ResourceGroupBindService resourceGroupBindService;

    @Autowired
    private ResourceGroupBindRepository resourceGroupBindRepository;

    @LazyInjectOnce
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private LoadService loadService;

    /**
     * 保存自定义资源组
     *
     * @param siteId
     * @param resourceGroups
     * @return
     */
    public ResourceGroupResponseDTO saveResourceGroup(Integer siteId, List<ResourceGroup> resourceGroups) {
        ResourceGroupResponseDTO resourceGroupResponseDTO = new ResourceGroupResponseDTO();
        List<ResourceGroup> canNotSaveResource = new ArrayList<>();
        List<ResourceGroup> canSaveResource = new ArrayList<>();
        for (ResourceGroup group : resourceGroups) {
            if (group.getCode() == null){
                canNotSaveResource.add(group);
                continue;
            }
            group.setId(Util.createId(siteId,group.getCode()));
            group.setSiteId(siteId);
            canSaveResource.add(group);
        }
        List<ResourceGroup> finalResource = resourceGroupRepository.saveAll(canSaveResource);
        if (!CollectionUtils.isEmpty(finalResource)) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for(ResourceGroup resourceGroup : finalResource){
                commonSiteMemory.saveResourceGroupMap(resourceGroup);
            }
        }
        resourceGroupResponseDTO.setCanNotSaveResource(canNotSaveResource);
        resourceGroupResponseDTO.setSavedSaveResource(finalResource);
        return resourceGroupResponseDTO;
    }

    /**
     * 根据mapId获取自定义资源组
     *
     * @param siteId
     */
    public List<ResourceGroup> getResourceGroupBySiteId(Integer siteId) {
        List<ResourceGroup> allLatentResourceGroup = resourceGroupRepository.findAllBySiteId(siteId);
        return allLatentResourceGroup;
    }

    /**
     * 根据mapId和id批量删除
     * @param siteId
     * @param resourceGroupCodes
     */
    public void batchDeleteResourceGroup(Integer siteId, List<String> resourceGroupCodes) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if(!CollectionUtils.isEmpty(resourceGroupCodes)){
            for (String code : resourceGroupCodes){
                resourceGroupRepository.deleteBySiteIdAndCode(siteId, code);
                siteMemory.deleteResourceGroupByCode(code);
                //删除资源组绑定的资源
                resourceGroupBindRepository.deleteBySiteIdAndBindCode(siteId, code);
                siteMemory.deleteResourceGroupBindByBindCode(code);
            }
        }
    }

    /**
     * 保存单条资源组
     *
     * @param resourceGroup
     * @return
     */
    public ResourceGroup saveOneResourceGroup(ResourceGroup resourceGroup, String code) {
        String id = Util.createId(resourceGroup.getSiteId(),code);
        ResourceGroup old = resourceGroupRepository.findById(id).orElse(null);
        if(old != null && !old.getGroupType().equals(resourceGroup.getGroupType())){
            throw new RMSException(ResultCode.FAILED.getCode(), "资源组code[{}]重复",code);
        }
        resourceGroup.setId(id);
        ResourceGroup saveResult = resourceGroupRepository.save(resourceGroup);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(saveResult.getSiteId());
        //TODO  保存组绑定修改
        commonSiteMemory.saveResourceGroupMap(saveResult);
        //todo 更新关联组
        updateMemberGroupInfo(resourceGroup,commonSiteMemory);
        return saveResult;
    }

    /**
     * 更新组code保存到载具信息中（前端展示用）
     * @param resourceGroup
     * @param commonSiteMemory
     */
    private void updateMemberGroupInfo(ResourceGroup resourceGroup,CommonSiteMemory commonSiteMemory){
        String groupType = resourceGroup.getGroupType();
        switch (groupType){
//            case "STORE":
//                updateStoreGroupInfo(resourceGroup,commonSiteMemory);
//                break;
            case "LOAD":
                updateLoadGroupInfo(resourceGroup,commonSiteMemory);
                break;

        }
    }

    private void updateStoreGroupInfo(ResourceGroup resourceGroup,CommonSiteMemory commonSiteMemory){
        List<String> members = resourceGroup.getMembers();
        if(!CollectionUtils.isEmpty(members)){
            List<Storage> saveList = new ArrayList<>();
            members.forEach(item->{
                Storage storage = commonSiteMemory.getStorageById(item);
                if(storage != null){
                    List<String> groups = storage.getGroups();
                    if(CollectionUtils.isEmpty(groups)){
                        groups = new ArrayList<>();
                        groups.add(resourceGroup.getCode());
                    }else{
                        if(!groups.contains(resourceGroup.getCode())){
                            groups.add(resourceGroup.getCode());
                        }
                    }
                    storage.setGroups(groups);
                    saveList.add(storage);
                }
            });
            storageRepository.saveAll(saveList);
        }
    }

    private void updateLoadGroupInfo(ResourceGroup resourceGroup,CommonSiteMemory commonSiteMemory){
        List<String> members = resourceGroup.getMembers();
        if(!CollectionUtils.isEmpty(members)){
            List<Load> saveList = new ArrayList<>();
            members.forEach(item->{
                Load load = commonSiteMemory.getLoadById(item);
                List<String> groups = load.getGroups();
                if(CollectionUtils.isEmpty(groups)){
                    groups = new ArrayList<>();
                    groups.add(resourceGroup.getCode());
                }else{
                    if(!groups.contains(resourceGroup.getCode())){
                        groups.add(resourceGroup.getCode());
                    }
                }
                load.setGroups(groups);
                saveList.add(load);
            });
            loadService.saveLoad(saveList,true,true,false,resourceGroup.getSiteId());
        }
    }

    /**
     * 获取
     */
    public List<ResourceTypeDTO> getResourceType() {
        //List<ParamType> paramTypes = Arrays.asList(ParamType.values());
        List<String> paramTypes = new ArrayList<>();
        paramTypes.add(ParamType.VEHICLE.toString());
        paramTypes.add(ParamType.VEHICLE.toString()+ Constant.UNDERLINE + ParamType.TYPE.toString());
        paramTypes.add(ParamType.LOAD.toString() + Constant.UNDERLINE + ParamType.TYPE.toString());
        paramTypes.add(ParamType.LOAD.toString());
        paramTypes.add(ParamType.CHARGER.toString());
        paramTypes.add(ParamType.SCOPE.toString());
        paramTypes.add(ParamType.ELEVATOR.toString());
        paramTypes.add(ParamType.CHARGE_STRATEGY.toString());
        paramTypes.add(ParamType.REST.toString());
        paramTypes.add(ParamType.SAFETY.toString());
        paramTypes.add(ParamType.TASK.toString());
        paramTypes.add(ParamType.STORE.toString());
        paramTypes.add(ParamType.STORE.toString() + Constant.UNDERLINE + ParamType.TYPE.toString());
        List<ResourceTypeDTO> resourceTypeDTOS = new ArrayList<>();
        ResourceTypeDTO resourceTypeDTO;
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        for (String paramType : paramTypes){
            String translateValue = i18nService.getValueFromI18nByLanguage(paramType.toString(),userLanguage);
            resourceTypeDTO = new ResourceTypeDTO();
            resourceTypeDTO.setResourceType(paramType);
            resourceTypeDTO.setName(translateValue);
            resourceTypeDTOS.add(resourceTypeDTO);
        }
        return resourceTypeDTOS;
    }

    public List<ResourceGroup> getAllResourceGroupBySiteIdAndCode(Integer siteId, List<String> codes){
        List<ResourceGroup> allBySiteIdAndCodeIn = resourceGroupRepository.findAllBySiteIdAndCodeIn(siteId, codes);
        return allBySiteIdAndCodeIn;
    }

    /**
     * 根据siteId和资源类型获取资源组
     * @param siteId
     * @param groupType
     */
    public List<ResourceGroup> getResourceGroupByType(Integer siteId, String groupType) {
        List<ResourceGroup> allBySiteIdAndGroupType = resourceGroupRepository.findAllBySiteIdAndGroupType(siteId, groupType);
//        ResourceGroup resourceGroup = new ResourceGroup();
//        resourceGroup.setGroupType(groupType);
//        resourceGroup.setDesc("GLOBAL");
//        resourceGroup.setGroupName("GLOBAL");
//        resourceGroup.setCode("GLOBAL");
//        resourceGroup.setSiteId(siteId);
//        allBySiteIdAndGroupType.add(resourceGroup);
        return allBySiteIdAndGroupType;
    }


    /**
     * 保存组内成员
     * @param siteId
     * @param resourceGroupDTO
     */
    public ResourceGroup addGroupMembers(Integer siteId, ResourceGroupDTO resourceGroupDTO) {
        String groupId = resourceGroupDTO.getGroupId();
        ResourceGroup resourceGroup = resourceGroupRepository.findById(groupId).orElse(null);
        if (resourceGroup != null){
            List<String> members = resourceGroup.getMembers();
            members.addAll(resourceGroupDTO.getMembers());
            resourceGroup.setMembers(members);
            ResourceGroup saveResult = resourceGroupRepository.save(resourceGroup);
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            siteMemory.saveResourceGroupMap(saveResult);
        }
        return null;
    }

    /**
     * 删除组内成员
     * @param memberIds
     */
    public void deleteGroupMembers(Integer siteId, List<String> memberIds,String groupType) {
        if(memberIds == null || groupType == null){
            return;
        }
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String,ResourceGroup> resourceGroupMap = new HashMap<>();
        for(String memberId : memberIds){
            List<ResourceGroup> resourceGroups = siteMemory.getResourceGroupMap().values().stream().filter(resourceGroup -> resourceGroup.getMembers() != null && resourceGroup.getMembers().contains(memberId) && groupType.equals(resourceGroup.getGroupType())).collect(Collectors.toList());
            for(ResourceGroup resourceGroup : resourceGroups){
                String code = resourceGroup.getCode();
                ResourceGroup result = resourceGroupMap.get(code);
                if(result == null){
                    result = resourceGroup;
                }
                result.getMembers().remove(memberId);
                resourceGroupMap.put(code,result);
            }
        }

        for (ResourceGroup resourceGroup : resourceGroupMap.values()){
            ResourceGroup saveResult = resourceGroupRepository.save(resourceGroup);
            siteMemory.saveResourceGroupMap(saveResult);
        }
    }

    /**
     * 通过单个组中对象code 获取所有绑定的资源组
     * @param code
     * @param siteId
     * @return
     */
    public List<ResourceGroup> getResourceGroupByCode(String groupType,String code,Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //List<ResourceGroup> resourceGroup = getResourceGroupByMapId(siteId, matrixMap.getId());
        Map<String,ResourceGroup> resourceGroup = commonSiteMemory.getResourceGroupMap();
        List<ResourceGroup> relationList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(resourceGroup)) {
            relationList = resourceGroup.values().stream().filter(item -> item.getGroupType().equals(groupType)
                    && !CollectionUtils.isEmpty(item.getMembers()) && item.getMembers().contains(code)).collect(Collectors.toList());
        }
        return relationList;
    }

    /**
     * 根据siteId和Code获取资源组
     * @param siteId
     * @param code
     * @return
     */
    public ResourceGroup findResourceGroupByCode(Integer siteId, String code){
        return resourceGroupRepository.findBySiteIdAndCode(siteId, code);

    }

    public void deleteResourceGroup(ResourceGroup resourceGroup){
        resourceGroupRepository.delete(resourceGroup);
    }

    /**
     * 根据当前需要删除绑定关系的资源 生成对应的 删除关联关系结构
     * @param allResource
     * @param resourceGroupDTs
     * @param currentId
     */
    public void dealRemoveResourceRelation(List<ResourceGroup> allResource,List<ResourceGroupDTO> resourceGroupDTs,String currentId){
        if(!CollectionUtils.isEmpty(allResource)){
            //筛选当前载具所在的绑定组
            List<ResourceGroup> bindGroups = allResource.stream().filter(x->!CollectionUtils.isEmpty(x.getMembers()) && x.getMembers().contains(currentId)).collect(Collectors.toList());
            if(!CollectionUtils.isEmpty(bindGroups)){
                bindGroups.forEach(group->{
                    //将载具所在绑定组 创建添加到 删除组绑定关键 参数
                    ResourceGroupDTO resourceGroupDTO;
                    if(CollectionUtils.isEmpty(resourceGroupDTs)){
                        resourceGroupDTO = new ResourceGroupDTO();
                        resourceGroupDTs.add(resourceGroupDTO);
                    }else {
                        List<ResourceGroupDTO> existList  = resourceGroupDTs.stream().filter(resource->resource.getGroupId().equals(group.getId())).collect(Collectors.toList());
                        if(CollectionUtils.isEmpty(existList)){
                            resourceGroupDTO = new ResourceGroupDTO();
                            resourceGroupDTs.add(resourceGroupDTO);
                        }else{
                            resourceGroupDTO = existList.get(0);
                        }
                    }
                    resourceGroupDTO.setGroupId(group.getId());
                    List<String> members;
                    if(CollectionUtils.isEmpty(resourceGroupDTO.getMembers())){
                        members = new ArrayList<>();
                    }else{
                        members = resourceGroupDTO.getMembers();
                    }
                    members.add(currentId);
                    resourceGroupDTO.setMembers(members);
                });
            }
        }
    }

}
