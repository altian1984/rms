package com.dao.task;


import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.task.entity.TaskHoursStrategy;
import com.dao.translate.MessageConstant;
import com.dao.util.AssertUtils;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;


/**
 * 任务策略
 */
@RestController
@Slf4j
@RequestMapping("/dao/taskHoursStrategy")
public class TaskHoursStrategyController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TaskStrategyService taskStrategyService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 保存任务策略
     * @param taskHoursStrategy
     * @return
     */
    @RequestMapping(value = "/saveTaskStrategy", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskHoursStrategy> saveTaskStrategy(@RequestBody TaskHoursStrategy taskHoursStrategy){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            taskHoursStrategy.setSiteId(siteId);
            TaskHoursStrategy saveResult = taskStrategyService.saveTaskHoursStrategy(taskHoursStrategy,siteId);
            return new ResponseEntity<>(saveResult, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "保存任务策略失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    @RequestMapping(value = "/activeTaskStrategy", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity activeTaskStrategy(@RequestBody TaskHoursStrategy taskHoursStrategy){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            taskHoursStrategy.setSiteId(siteId);
            taskStrategyService.activeTaskHoursStrategy(taskHoursStrategy,siteId);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "激活任务策略失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }


    /**
     * 查询任务策略
     * @param
     * @return
     */
    @RequestMapping(value = "/getAllTaskStrategy", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TaskHoursStrategy>> getAllTaskStrategy(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            return new ResponseEntity<>(taskStrategyService.getSiteTaskHoursStrategy(siteId), HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询任务策略失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }



    /**
     * 删除任务策略
     * @param
     * @return
     */
    @RequestMapping(value = "/deleteTaskStrategies", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteTaskStrategies(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            taskStrategyService.deleteTaskHoursStrategies(siteId,ids);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "删除任务策略失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 获取任务策略类型
     * @param
     * @return
     */
    @GetMapping(value = "/getTaskStrategyType")
    public ResponseEntity getTaskStrategyType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<String> types = new ArrayList<>();
        for(TaskHoursStrategy taskHoursStrategy : GlobalMemory.taskHoursStrategyMap.values()){
            if(taskHoursStrategy.getTaskBaseStrategyValue() != null && taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType() != null && !types.contains(taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType())){
                types.add(taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType());
            }
        }
        if(!types.contains(Constant.DEFAULT)){
            types.add(Constant.DEFAULT);
        }
        return new ResponseEntity<>(types,HttpStatus.OK);
    }
}