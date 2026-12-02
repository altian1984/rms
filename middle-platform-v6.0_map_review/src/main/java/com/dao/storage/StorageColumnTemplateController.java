package com.dao.storage;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.entity.storage.StorageColumnTemplate;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 料箱储位模板
 */
@RestController
@Slf4j
@RequestMapping("/dao/storageColumnTemplate")
public class StorageColumnTemplateController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private StorageColumnTemplateService storageColumnTemplateService;

    /**
     * 新增料箱储位模板
     * @param storageColumnTemplate
     * @return
     */
    @PostMapping(value = "/saveStorageColumnTemplate", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StorageColumnTemplate> saveStorageColumnTemplate(@RequestBody StorageColumnTemplate storageColumnTemplate){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        storageColumnTemplate.setSiteId(siteId);
        StorageColumnTemplate result = storageColumnTemplateService.saveStorageColumnTemplate(storageColumnTemplate);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     * 获取所有的料箱储位模板
     * @return
     */
    @GetMapping(value = "/getAllStorageColumnTemplate", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<StorageColumnTemplate>> getAllStorageColumnTemplate(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<StorageColumnTemplate> result = storageColumnTemplateService.getAllStorageColumnTemplate(siteId);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     *  根据id查料箱储位模板
     * @return
     */
    @GetMapping(value = "/getStorageColumnTemplateById", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StorageColumnTemplate> getStorageColumnTemplateById(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        StorageColumnTemplate result = storageColumnTemplateService.getStorageColumnTemplateById(id);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     * 根据id删除料箱储位模板
     * @param id
     * @return
     */
    @GetMapping(value = "/deleteStorageColumnTemplateById", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteStorageColumnTemplateById(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        storageColumnTemplateService.deleteStorageColumnTemplateById(id);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 根据id删除料箱储位模板
     * @param id
     * @return
     */
    @PostMapping(value = "/deleteStorageColumnTemplateByIds", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteStorageColumnTemplateByIds(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        if(!CollectionUtils.isEmpty(ids)){
            for(String id : ids){
                storageColumnTemplateService.deleteStorageColumnTemplateById(id);
            }
        }
        return new ResponseEntity(HttpStatus.OK);
    }
}
