package com.dao.sso.controller.system;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.sso.dto.LogSearchParam;
import com.dao.sso.service.LogService;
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
 * @author：wangrifeng
 * @date: 2020/8/4
 */
@RestController
@Slf4j
@RequestMapping("/dao/apiLog")
public class LogController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private LogService logService;

    @RequestMapping(value = "/getApiLogs", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getApiLogs(@RequestBody LogSearchParam logSearchParam){
        try {
            Integer siteId = SiteIdThreadLocalManager.getSiteId();
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            logSearchParam.setSiteId(siteId);
            return new ResponseEntity<>(logService.getLogs(logSearchParam), HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(logSearchParam.getSiteId(), e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        }
    }

    @RequestMapping(value = "/getModules", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public List<String> getModules(){
        return logService.getModules();
    }

    @RequestMapping(value = "/getResponseText", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public String getResponseText(@RequestParam String id){
        return logService.getResponseText(id);
    }
}
