package com.dao.api;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@Slf4j
@RequestMapping("/dao/api")
public class DataApiController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private DataApiService dataApiService;

    /**
     * 批量删除自定义接口
     * @param ids
     * @return
     */
    @DeleteMapping("/batchDeleteDataApi")
    public ResponseEntity batchDeleteDataApi(@RequestBody List<String> ids){
        dataApiService.batchDeleteApi(ids);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 更新自定义接口
     * @param dataApi
     * @return
     */
    @PostMapping("/updateDataApi")
    public ResponseEntity updateDataApi(@RequestBody DataApi dataApi){
        dataApiService.saveDataApi(dataApi);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 保存自定义接口
     * @param dataApi
     * @return
     */
    @PostMapping("/saveDataApi")
    public ResponseEntity saveDataApi(@RequestBody DataApi dataApi){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        dataApi.setSiteId(siteId);
        dataApiService.saveDataApi(dataApi);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 批量保存自定义接口
     * @param dataApis
     * @return
     */
    @PostMapping("/batchSaveDataApi")
    public ResponseEntity batchSaveDataApi(@RequestBody List<DataApi> dataApis){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        for(DataApi dataApi : dataApis){
            dataApi.setSiteId(siteId);
            dataApiService.saveDataApi(dataApi);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取自定义请求接口记录
     * @return
     */
    @GetMapping("/getDataApi")
    public ResponseEntity<List<DataApi>> getDataApi(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkSiteIdIsValid(siteId,scene);
        return new ResponseEntity(dataApiService.getDataApi(siteId),HttpStatus.OK);
    }
}
