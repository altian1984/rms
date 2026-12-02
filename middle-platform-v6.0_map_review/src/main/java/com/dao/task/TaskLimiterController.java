package com.dao.task;



import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.dto.CustomTargetParamDTO;
import com.dao.task.dto.TaskLimitStatusDTO;
import com.dao.task.dto.TaskUseParamDTO;
import com.dao.task.entity.TaskLimiter;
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
 * 任务限流器
 */
@RestController
@Slf4j
@RequestMapping("/dao/taskLimiter")
public class TaskLimiterController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TaskLimiterService taskLimiterService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 保存限流器
     * @param taskLimiter
     * @return
     */
    @RequestMapping(value = "/saveTaskLimit", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskLimiter> saveTaskLimit(@RequestBody TaskLimiter taskLimiter){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            taskLimiter.setSiteId(siteId);
            TaskLimiter saveResult = taskLimiterService.saveTaskLimit(siteId, taskLimiter);
            return new ResponseEntity<>(saveResult, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "保存限流器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 查询限流器
     * @param
     * @return
     */
    @RequestMapping(value = "/getAllTaskLimit", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TaskLimiter>> getAllTaskLimit(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<TaskLimiter> result = taskLimiterService.getTaskLimitBySiteId(siteId);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询限流器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 查询任务使用情况
     * @param
     * @return
     */
    @RequestMapping(value = "/getTaskUseParams", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskUseParamDTO> getTaskUseParams(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            TaskUseParamDTO taskUseParamDTO = new TaskUseParamDTO();
            taskUseParamDTO.setPipelineParamsCount(commonSiteMemory.getPipelineParamsCount());
            taskUseParamDTO.setExecuteParamsCount(commonSiteMemory.getExecuteParamsCount());
            taskUseParamDTO.setPipelineResourceCount(taskLimiterService.totalCount(commonSiteMemory.getPipelineParamsCount(),commonSiteMemory));
            taskUseParamDTO.setExecuteResourceCount(taskLimiterService.totalCount(commonSiteMemory.getExecuteParamsCount(),commonSiteMemory));
            return new ResponseEntity<>(taskUseParamDTO, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询限流器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 查询限流资源
     * @param
     * @return
     */
    @RequestMapping(value = "/getTaskLimitResource", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CustomTargetParamDTO>> getTaskLimitResource(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<CustomTargetParamDTO> result = taskLimiterService.getTaskLimitResource(siteId);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询限流器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 删除限流器
     * @param
     * @return
     */
    @RequestMapping(value = "/deleteTaskLimits", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteTaskLimits(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            taskLimiterService.deleteTaskLimitById(siteId,ids);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询限流器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 改变限流器状态
     * @param
     * @return
     */
    @RequestMapping(value = "/changeTaskLimitStatus", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity changeTaskLimitStatus(@RequestBody TaskLimitStatusDTO taskLimitStatusDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            taskLimiterService.changeTaskLimitStatus(siteId,taskLimitStatusDTO);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询限流器失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }
}

