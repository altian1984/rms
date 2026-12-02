package com.dao.resource.controller;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.interceptor.PassToken;
import com.dao.resource.entity.ResourceImportRecord;
import com.dao.resource.entity.ResourceExportType;
import com.dao.resource.service.ResourceExportService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

/**
 * 资源导入导出
 */
@RestController
@Slf4j
@RequestMapping("/dao/resource")
public class ResourceExportController {

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ResourceExportService resourceExportService;

    /**
     * 按siteId导出对应资源
     * @param classNames
     * @return
     */

    @RequestMapping(value = "/resourceExport", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public void resourceExport(@RequestBody List<String> classNames, HttpServletRequest request, HttpServletResponse response){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Integer returnMessage = resourceExportService.resourceExport(classNames, siteId, request, response);
        if (returnMessage == -1){
            throw new RMSException(ResultCode.FAILED.getCode(), "platform.resource.canNotFoundClass");
        }
    }

    /**
     * 导入资源
     * @param importFile 上传文件
     * @return
     */
    @RequestMapping(value = "/resourceImport", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> resourceImport(MultipartFile importFile, HttpServletRequest request){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(importFile);
//        MultiValueMap<String, MultipartFile> multiFileMap = mportFileRequest.getMultiFileMap();
//        List<MultipartFile> files = importFileRequest.getFiles("file");
//        if (CollectionUtils.isEmpty(files)){
//            throw new RMSException(ResultCode.FAILED.getCode(), "");
//        }
        Integer returnMessage = resourceExportService.resourceImport(importFile, siteId, request);
        if (0 == returnMessage){
            return new ResponseEntity<>(HttpStatus.OK);
        }else {
            throw new RMSException(ResultCode.FAILED.getCode(), "platform.resource.canNotFoundClass");
        }
    }

    /**
     * 检查要导入的资源是否已经存在过
     * @param importJson
     * @return
     */
    @RequestMapping(value = "/checkResourceIsRepeat", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> checkResourceIsRepeat(@RequestBody String importJson){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(importJson);
        Integer returnMessage = resourceExportService.checkResourceIsRepeat(importJson, siteId);
        if (0 == returnMessage){
            return new ResponseEntity<>(HttpStatus.OK);
        }else {
            throw new RMSException(ResultCode.FAILED.getCode(), "platform.resource.existSameResource");
        }
    }

    /**
     * 获取需要导出的资源
     * @return
     */
    @RequestMapping(value = "/getExportResource", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<ResourceExportType, String>> getExportResource(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<ResourceExportType, String> exportResource = resourceExportService.getExportResource();
        return new ResponseEntity(exportResource,HttpStatus.OK);
    }

    /**
     * 查询导入记录
     * @return
     */
    @RequestMapping(value = "/getImportResourceRecord", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ResourceImportRecord>> getImportResourceRecord(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<ResourceImportRecord> exportResourceRecord = resourceExportService.getImportResourceRecord(siteId);
        return new ResponseEntity(exportResourceRecord,HttpStatus.OK);
    }
}
