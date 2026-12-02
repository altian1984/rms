package com.dao.resource.controller;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.resource.entity.CustomTaskTrigger;
import com.dao.resource.entity.TriggerObject;
import com.dao.resource.service.CustomTriggerService;
import com.dao.sso.entity.User;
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
import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/dao/customTrigger")
public class CustomTriggerController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CustomTriggerService customTriggerService;

    /**
     * 保存自定义任务触发器
     *
     * @param customTaskTriggers
     * @return
     */
    @RequestMapping(value = "/saveCustomTaskTrigger", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CustomTaskTrigger>> saveCustomTaskTrigger(@RequestBody List<CustomTaskTrigger> customTaskTriggers) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<CustomTaskTrigger> saveResults = customTriggerService.saveCustomTaskTrigger(customTaskTriggers, siteId);
            return new ResponseEntity<>(saveResults, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "保存自定义任务触发器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 获取所有的任务触发器
     *
     * @return
     */
    @RequestMapping(value = "/getAllCustomTaskTrigger", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllCustomTaskTrigger(@RequestParam(required = false) String status) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<CustomTaskTrigger> allCustomTaskTrigger = customTriggerService.getAllCustomTaskTrigger(status, siteId);
            return new ResponseEntity<>(allCustomTaskTrigger, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "获取触发器任务失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 根据id删除任务触发器
     *
     * @param ids
     * @return
     */
    @RequestMapping(value = "/deleteCustomTaskTriggerById", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteCustomTaskTriggerById(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(ids, "ids");
        try {
            customTriggerService.deleteCustomTaskTriggerById(ids, siteId);
            return new ResponseEntity<>(ResultCode.SUCCESS, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "根据id删除任务触发器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 自定义任务触发器开始，暂停，停止
     *
     * @param idsAndStatus
     * @return
     */
    @RequestMapping(value = "/customTrigger", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity customTrigger(@RequestBody Map<String, String> idsAndStatus) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            User user = UserThreadLocalManager.getUser();
            customTriggerService.customTrigger(idsAndStatus, siteId);
            return new ResponseEntity<>(idsAndStatus, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "自定义任务触发器开始，暂停，停止异常,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 自定义任务触发器开始，暂停，停止
     *
     * @param id
     * @return
     */
    @RequestMapping(value = "/customTriggerById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public void customTrigger(@RequestParam String id, @RequestParam(required = false) boolean isOpen) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            User user = UserThreadLocalManager.getUser();
            customTriggerService.customTrigger(id, siteId, isOpen, user);
        } catch (Exception e) {
            rmsLogService.error(siteId, "自定义任务触发器开始，暂停，停止异常,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }


    /**
     * 保存触发对象
     *
     * @return
     */
    @RequestMapping(value = "/saveTriggerObject", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveTriggerObject(@RequestBody List<TriggerObject> triggerObjects) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<TriggerObject> saveResults = customTriggerService.saveTriggerObject(triggerObjects);
            return new ResponseEntity<>(saveResults, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "保存自定义任务触发器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 获取所有的触发对象
     *
     * @return
     */
    @RequestMapping(value = "/getAllTriggerObject", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllTriggerObject() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<TriggerObject> allCustomTaskTrigger = customTriggerService.getAllTriggerObject();
            return new ResponseEntity<>(allCustomTaskTrigger, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "获取触发器任务失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 根据id删除任务触发器
     *
     * @param ids
     * @return
     */
    @RequestMapping(value = "/deleteTriggerObjectById", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteTriggerObjectById(@RequestBody List<String> ids) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(ids, "ids");
        try {
            customTriggerService.deleteTriggerObject(ids);
            return new ResponseEntity<>(ResultCode.SUCCESS, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "根据id删除任务触发器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }


}
