package com.dao.resource.controller;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.resource.dto.ResourceTypeDTO;
import com.dao.resource.entity.ResourceGroupBind;
import com.dao.resource.service.ResourceGroupBindService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 资源组绑定接口
 */
@Slf4j
@RestController
@RequestMapping("/dao/bind")
public class ResourceGroupBindController {
    @Autowired
    private ResourceGroupBindService resourceGroupBindService;

    /**
     * 保存
     * @param resourceGroupBinds
     * @return
     */
    @RequestMapping(value = "/saveBindResourceGroup", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ResourceGroupBind>> saveBindResourceGroup(@RequestBody List<ResourceGroupBind> resourceGroupBinds){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        for (ResourceGroupBind resourceGroupBind : resourceGroupBinds){
            resourceGroupBind.setSiteId(siteId);
        }
        List<ResourceGroupBind> result = resourceGroupBindService.saveBindResourceGroup(siteId, resourceGroupBinds);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     * 根据绑定的Id删除绑定关系
     * @return
     */
    @RequestMapping(value = "/deleteBindResourceById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteBindResourceById(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        resourceGroupBindService.deleteBindResourceById(siteId, id);
        return new ResponseEntity(ResultCode.SUCCESS, HttpStatus.OK);
    }

    /**
     * 查询所有的绑定资源
     * @return
     */
    @RequestMapping(value = "/getAllResourceGroupBind", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ResourceGroupBind>> getAllResourceGroupBind(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        List<ResourceGroupBind> allResourceGroupBind = resourceGroupBindService.getAllResourceGroupBind(siteId);
        return new ResponseEntity<>(allResourceGroupBind,HttpStatus.OK);
    }

    /**
     * 获取绑定组和被绑定组关系
     * @return
     */
    @RequestMapping(value = "/getResourceBindMapping", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ResourceTypeDTO>> getResourceBindMapping(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        List<ResourceTypeDTO> resourceBindMapping = resourceGroupBindService.getResourceBindMapping(siteId);
        return new ResponseEntity(resourceBindMapping, HttpStatus.OK);
    }


}
