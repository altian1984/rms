package com.dao.resource.controller;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.resource.dto.ResourceGroupDTO;
import com.dao.resource.dto.ResourceGroupResponseDTO;
import com.dao.resource.dto.ResourceTypeDTO;
import com.dao.entity.resource.ResourceGroup;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.resource.service.ResourceGroupService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.translate.MessageConstant;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 资源组接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/resource")
public class ResourceGroupController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 保存自定义任务资源组
     * @param resourceGroup
     * @return
     */
    @RequestMapping(value = "/saveResourceGroup", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResourceGroupResponseDTO> saveResourceGroup(@RequestBody List<ResourceGroup> resourceGroup){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        try {
            ResourceGroupResponseDTO resourceGroupResponseDTO = resourceGroupService.saveResourceGroup(siteId, resourceGroup);
            return new ResponseEntity<>(resourceGroupResponseDTO, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "保存自定义任务资源组,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 根据mapId查询所有自定义任务资源组
     * @return
     */
    @RequestMapping(value = "/getResourceGroup", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ResourceGroup>> getResourceGroup(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        try {
            List<ResourceGroup> allLatentResourceGroup = resourceGroupService.getResourceGroupBySiteId(siteId);
            return new ResponseEntity<>(allLatentResourceGroup, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询自定义任务资源组,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 根据id批量删除
     * @param resourceGroupCodes
     * @return
     */
    @RequestMapping(value = "/batchDeleteResourceGroup", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity batchDeleteResourceGroup(@RequestBody List<String> resourceGroupCodes){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        try {
            resourceGroupService.batchDeleteResourceGroup(siteId, resourceGroupCodes);
            return new ResponseEntity<>(ResultCode.SUCCESS, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "删除自定义任务资源组,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 保存单条资源组
     * @param resourceGroup
     * @return
     */
    @RequestMapping(value = "/saveOneResourceGroup", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResourceGroup> saveOneResourceGroup(@RequestBody ResourceGroup resourceGroup){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        String code = resourceGroup.getCode();
        AssertUtils.checkMandatoryFailed(code, "key");
        resourceGroup.setSiteId(siteId);
        try {
            if (resourceGroup.getCode() != null){
                ResourceGroup saveResult = resourceGroupService.saveOneResourceGroup(resourceGroup, code);
                if(saveResult != null){
                    return new ResponseEntity<>(saveResult, HttpStatus.OK);
                }else{
                    throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.keyHasExisted");
                }
            }else{
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RESOURCE_CODENOTEXIST);
            }
        } catch (RMSException e) {
            rmsLogService.error(siteId, "查询自定义任务资源组,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 获取资源组类型
     * @return
     */
    @RequestMapping(value = "/getResourceType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ResourceTypeDTO>> getResourceType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        List<ResourceTypeDTO> resourceTypes = resourceGroupService.getResourceType();
        return new ResponseEntity<>(resourceTypes, HttpStatus.OK);
    }

    /**
     * 根据组类型获取资源组
     * @param groupType
     * @return
     */
    @RequestMapping(value = "/getResourceGroupByType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ResourceGroup>> getResourceGroupByType(@RequestParam String groupType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        List<ResourceGroup> resourceGroupByType = resourceGroupService.getResourceGroupByType(siteId, groupType);
        return new ResponseEntity(resourceGroupByType, HttpStatus.OK);
    }

    /**
     * 添加组内成员
     * @param resourceGroupDTO
     * @return
     */
    @RequestMapping(value = "/addGroupMembers", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ResourceGroup> addGroupMembers(@RequestBody ResourceGroupDTO resourceGroupDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        ResourceGroup resourceGroup = resourceGroupService.addGroupMembers(siteId, resourceGroupDTO);
        return new ResponseEntity<>(resourceGroup, HttpStatus.OK);
    }

    /**
     * 删除组内成员
     * @param resourceGroupDTOs
     */
    @RequestMapping(value = "/deleteGroupMembers", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteGroupMembers(@RequestBody List<ResourceGroupDTO> resourceGroupDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        for(ResourceGroupDTO resourceGroupDTO : resourceGroupDTOs){
            ResourceGroup resourceGroup = resourceGroupRepository.findById(resourceGroupDTO.getGroupId()).orElse(null);
            if(resourceGroup != null && resourceGroup.getMembers() != null && resourceGroupDTO.getMembers() != null){
                for(String memberId : resourceGroupDTO.getMembers()){
                    resourceGroup.getMembers().remove(memberId);
                }
                resourceGroupService.saveOneResourceGroup(resourceGroup,resourceGroup.getCode());
            }
        }

        return new ResponseEntity<>(ResultCode.SUCCESS, HttpStatus.OK);
    }

}
