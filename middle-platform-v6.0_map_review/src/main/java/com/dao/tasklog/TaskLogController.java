package com.dao.tasklog;


import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author qianl
 * @description: 任务日志
 * @date 2022-05-19
 */
@RestController
@Slf4j
@RequestMapping("/dao/taskLog")
public class TaskLogController {

    private RMSLogService rmsLogService;

    @Autowired
    private void inLogService(RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TaskLogService taskLogService;

    /**
     * 获取任务日志
     *
     * @return
     */
    @RequestMapping(value = "/getTaskLog", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskLog> getTaskLog(TaskLogSearchParam vehicleTaskLogSearchParam) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        vehicleTaskLogSearchParam.setSiteId(siteId);
        try {
            PageResponseData<TaskLog> result = taskLogService.getTaskLogsByParams(vehicleTaskLogSearchParam);
            return new ResponseEntity(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, e.getMessage());
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

}
