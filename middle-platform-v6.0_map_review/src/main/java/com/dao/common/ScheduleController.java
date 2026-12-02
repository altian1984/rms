package com.dao.common;



import com.dao.common.log.RMSLogService;
import com.dao.sso.entity.Log;
import com.dao.task.entity.VehicleTaskDataHistory;
import com.dao.traffic.PathActionTask;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@RestController
@Slf4j
@RequestMapping("/dao/schedule")
public class ScheduleController {

    private static final int HEAVYDRIVEPATH = 1;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private MongoTemplate mongoTemplate;

    /**
     * 数据归档删除
     * @return
     */
    @GetMapping("/scheduleInfo")
    public void getActionExecuteParam(@RequestParam Integer date){
        Calendar start = Calendar.getInstance();
        start.add(Calendar.DAY_OF_MONTH, -date);
        Date time = start.getTime();
        Criteria criteria = Criteria.where("updatetime").lte(time);
        Query query = new Query(criteria);
        try {
            mongoTemplate.remove(query, Log.class);
        }catch (Exception e){
            rmsLogService.error(null,"手动删除任务数据失败;{}", Util.getExceptionInfo(e));
        }


        Instant instant = time.toInstant();
        ZoneId zoneId = ZoneId.systemDefault();
        LocalDateTime localDateTime = instant.atZone(zoneId).toLocalDateTime();

        Criteria criteria1 = Criteria.where("updateTime").lte(localDateTime);
        Query query1 = new Query(criteria1);
        try {
            mongoTemplate.remove(query1, VehicleTaskDataHistory.class);
            mongoTemplate.remove(query1, PathActionTask.class);
        }catch (Exception e){
            rmsLogService.error(null,"手动删除任务历史记录失败:{}",Util.getExceptionInfo(e));
        }

    }

}
