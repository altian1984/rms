package com.dao.traffic;


import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.task.TaskStrategyService;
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
 * 锁格策略
 */
@RestController
@Slf4j
@RequestMapping("/dao/trafficStrategy")
public class TrafficStrategyController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TrafficStrategyService trafficStrategyService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 保存锁格策略
     * @param trafficStrategy
     * @return
     */
    @RequestMapping(value = "/saveTrafficStrategy", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TrafficStrategy> saveTrafficStrategy(@RequestBody TrafficStrategy trafficStrategy){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            trafficStrategy.setSiteId(siteId);
            TrafficStrategy saveResult = trafficStrategyService.saveTrafficStrategy(trafficStrategy,siteId);
            return new ResponseEntity<>(saveResult, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "保存锁格策略失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 查询锁格策略
     * @param
     * @return
     */
    @RequestMapping(value = "/getAllTrafficStrategy", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TrafficStrategy>> getAllTrafficStrategy(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<TrafficStrategy> result = trafficStrategyService.getSiteTrafficStrategy(siteId);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "查询锁格策略失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }



    /**
     * 删除任务策略
     * @param
     * @return
     */
    @RequestMapping(value = "/deleteTrafficStrategies", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteTrafficStrategies(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            trafficStrategyService.deleteTrafficStrategies(siteId,ids);
            return new ResponseEntity<>(HttpStatus.OK);
        } catch (Exception e) {
            rmsLogService.error(siteId, "删除锁格策略失败,错误原因:{}", Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_EXCEPTION_API_ERROR);
        }
    }

    /**
     * 获取锁格策略类型
     * @param
     * @return
     */
    @GetMapping(value = "/getTrafficStrategyType")
    public ResponseEntity getTrafficStrategyType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<String> types = new ArrayList<>();
        for(TrafficStrategy trafficStrategy : GlobalMemory.trafficStrategyMap.values()){
            if(trafficStrategy.getTrafficStrategyType() != null && !types.contains(trafficStrategy.getTrafficStrategyType())){
                types.add(trafficStrategy.getTrafficStrategyType());
            }
        }
        if(!types.contains(Constant.DEFAULT)){
            types.add(Constant.DEFAULT);
        }
        return new ResponseEntity<>(types,HttpStatus.OK);
    }
}

