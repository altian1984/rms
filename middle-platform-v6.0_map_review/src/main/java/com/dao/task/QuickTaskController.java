package com.dao.task;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.task.dto.QuickTaskQuantityDTO;
import com.dao.task.entity.QuickTask;
import com.dao.task.entity.QuickTaskGroup;
import com.dao.task.entity.QuickTaskType;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 快捷任务接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/quickTask")
public class QuickTaskController {

    private RMSLogService rmsLogService;

    @Autowired
    private void inLogService(RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private QuickTaskService quickTaskService;

    /**
     * 保存快捷任务
     * @param quickTask
     * @return
     */
    @RequestMapping(value = "/saveQuickTask", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveQuickTask(@RequestBody QuickTask quickTask) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        quickTask.setSiteId(siteId);
        String userName = UserThreadLocalManager.getUserName();
        quickTask.setCreatedByUser(userName);
        quickTask.setUpdatedByUser(userName);
        if(quickTask.getId() != null){
            quickTask.setUpdateTime(LocalDateTime.now());
        }
        try {
            String result = quickTaskService.saveQuickTask(quickTask);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 添加收藏的快捷任务
     */
    @RequestMapping(value = "/addFavoriteQuickTask", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity addFavoriteQuickTask(@RequestBody List<String> ids) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userName = UserThreadLocalManager.getUserName();
        try {
            quickTaskService.addFavoriteQuickTask(ids,userName);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 取消收藏的快捷任务
     */
    @RequestMapping(value = "/deleteFavoriteQuickTask", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteFavoriteQuickTask(@RequestBody List<String> ids) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userName = UserThreadLocalManager.getUserName();
        try {
            quickTaskService.deleteFavoriteQuickTask(ids,userName);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存复制的快捷任务
     * @param quickTask
     * @return
     */
    @RequestMapping(value = "/saveCopyQuickTask", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveCopyQuickTask(@RequestBody QuickTask quickTask) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        quickTask.setSiteId(siteId);
        String userName = UserThreadLocalManager.getUserName();
        quickTask.setCreatedByUser(userName);
        quickTask.setUpdatedByUser(userName);
        quickTask.setUpdateTime(LocalDateTime.now());
        quickTask.setCreateTime(LocalDateTime.now());
        try {
            String result = quickTaskService.saveQuickTask(quickTask);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取当前用户可见的快捷任务
     * @return
     */
    @RequestMapping(value = "/getUserQuickTasks", method = RequestMethod.GET,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<QuickTask> getUserQuickTasks() {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userName = UserThreadLocalManager.getUserName();
        String userId = UserThreadLocalManager.getUser().getId();
        try {
            Map<QuickTaskType,List<QuickTask>> result = quickTaskService.getUserQuickTasks(userName,userId,siteId);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据id获取快捷任务
     * @return
     */
    @RequestMapping(value = "/getQuickTaskById", method = RequestMethod.GET,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<QuickTask> getQuickTaskById(@RequestParam String id) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            QuickTask result = quickTaskService.getQuickTaskById(id);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据组id获取快捷任务
     * @return
     */
    @RequestMapping(value = "/getQuickTaskByGroupId", method = RequestMethod.GET,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<QuickTask> getQuickTaskByGroupId(@RequestParam String id) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<QuickTask> result = quickTaskService.getQuickTaskByGroupId(id,siteId);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除快捷任务
     * @return
     */
    @RequestMapping(value = "/deleteQuickTask", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteQuickTask(@RequestBody List<String> ids) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            quickTaskService.deleteQuickTask(ids);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 保存快捷任务组
     * @param quickTaskGroup
     * @return
     */
    @RequestMapping(value = "/saveQuickTaskGroup", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveQuickTaskGroup(@RequestBody QuickTaskGroup quickTaskGroup) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        quickTaskGroup.setSiteId(siteId);
        try {
            String result = quickTaskService.saveQuickTaskGroup(quickTaskGroup);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有快捷任务组
     * @return
     */
    @RequestMapping(value = "/getQuickTaskGroups", method = RequestMethod.GET,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<QuickTaskGroup> getQuickTaskGroups() {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<QuickTaskGroup> result = quickTaskService.getQuickTaskGroups(siteId);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除快捷任务组
     * @return
     */
    @RequestMapping(value = "/deleteQuickTaskGroup", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteQuickTaskGroup(@RequestBody List<String> ids) {

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            quickTaskService.deleteQuickTaskGroup(ids);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据快捷任务id查询已下发任务的数量
     * @param quickTaskId
     * @return
     */
    @RequestMapping(value = "/countQuickTaskNum", method = RequestMethod.GET,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<QuickTaskQuantityDTO> countQuickTaskNum(@RequestParam String quickTaskId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        QuickTaskQuantityDTO quickTaskQuantityDTO = quickTaskService.countQuickTaskNumById(quickTaskId, siteId);
        return new ResponseEntity(quickTaskQuantityDTO, HttpStatus.OK);
    }

    /**
     * 查询所有的快捷任务的下发数量
     * key-快捷任务id
     * @return
     */
    @RequestMapping(value = "/countAllQuickTask", method = RequestMethod.GET,  produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, QuickTaskQuantityDTO>> countAllQuickTask(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        String userName = UserThreadLocalManager.getUserName();
        String userId = UserThreadLocalManager.getUser().getId();
        Map<String, QuickTaskQuantityDTO> quickTaskQuantityDTOMap = quickTaskService.countAllQuickTask(userName, userId,siteId);
        return new ResponseEntity(quickTaskQuantityDTOMap, HttpStatus.OK);
    }

}
