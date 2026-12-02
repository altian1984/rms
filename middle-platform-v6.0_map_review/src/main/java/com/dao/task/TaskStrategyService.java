package com.dao.task;


import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.task.entity.TaskBaseStrategyValue;
import com.dao.task.entity.TaskHoursStrategy;
import com.dao.util.Constant;
import com.dao.util.StrategyUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class TaskStrategyService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TaskHoursStrategyRepository taskHoursStrategyRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    /**
     * 获取当前的充电策略类型
     *
     * @param siteId
     * @return
     */
    public void refreshTaskStrategyType(Integer siteId) {

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<TaskHoursStrategy> taskHoursStrategies = taskHoursStrategyRepository.findBySiteIdAndDisabled(siteId,false);
        boolean useDefault = true;
        if(!CollectionUtils.isEmpty(taskHoursStrategies)){
            for(TaskHoursStrategy hoursStrategy : taskHoursStrategies){
                if(StrategyUtil.useTaskHoursStrategy(commonSiteMemory,hoursStrategy)){
                    useDefault = false;
                    commonSiteMemory.setCurrentTaskStrategy(hoursStrategy);
                    break;
                }
            }
        }
        if(useDefault){
            TaskHoursStrategy taskHoursStrategy = null;
            if (!CollectionUtils.isEmpty(GlobalMemory.taskHoursStrategyMap)) {
                for(TaskHoursStrategy hoursStrategy : GlobalMemory.taskHoursStrategyMap.values()){
                    if(!hoursStrategy.isDisabled()){
                        taskHoursStrategy = hoursStrategy;
                        break;
                    }
                }
            }
            if(taskHoursStrategy == null){
                taskHoursStrategy = new TaskHoursStrategy();
                taskHoursStrategy.setId(Constant.DEFAULT);
                taskHoursStrategy.setSiteId(siteId);
                TaskBaseStrategyValue taskStrategyValue = new TaskBaseStrategyValue();
                taskHoursStrategy.setTaskBaseStrategyValue(taskStrategyValue);

            }
            commonSiteMemory.setCurrentTaskStrategy(taskHoursStrategy);
        }
    }

    public List<TaskHoursStrategy> getSiteTaskHoursStrategy(Integer siteId){
        List<TaskHoursStrategy> taskHoursStrategies = taskHoursStrategyRepository.findBySiteId(siteId);
        boolean flag = false;
        List<String> types = new ArrayList<>();
        for(TaskHoursStrategy taskHoursStrategy : taskHoursStrategies){
            if(!taskHoursStrategy.isDisabled()){
                flag = true;
            }
            types.add(taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType());
        }
        for(TaskHoursStrategy taskHoursStrategy : GlobalMemory.taskHoursStrategyMap.values()){
            if(!types.contains(taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType())){
                TaskHoursStrategy clone = Util.GSON.fromJson(Util.GSON.toJson(taskHoursStrategy),TaskHoursStrategy.class);
                if(flag){
                    clone.setDisabled(true);
                }
                taskHoursStrategies.add(clone);
            }
        }
        return taskHoursStrategies;
    }

    public TaskHoursStrategy saveTaskHoursStrategy(TaskHoursStrategy taskHoursStrategy,Integer siteId){
        if(siteId != null && taskHoursStrategy.getTaskBaseStrategyValue() != null && taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType() != null){
            String id = Util.createId(siteId,taskHoursStrategy.getTaskBaseStrategyValue().getTaskStrategyType());
            taskHoursStrategy.setSiteId(siteId);
            taskHoursStrategy.setId(id);
            TaskHoursStrategy result = taskHoursStrategyRepository.save(taskHoursStrategy);
            if(!taskHoursStrategy.isDisabled()){
                activeTaskHoursStrategy(taskHoursStrategy,siteId);
            }else{
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                TaskHoursStrategy currentStrategy = commonSiteMemory.getCurrentTaskStrategy();
                if(currentStrategy != null && id.equals(currentStrategy.getId())){
                    refreshTaskStrategyType(siteId);
                }
            }
            return result;
        }
        return null;
    }

    public void activeTaskHoursStrategy(TaskHoursStrategy taskHoursStrategy,Integer siteId){
        taskHoursStrategy.setDisabled(false);
        taskHoursStrategy.setSiteId(siteId);
        Query searchQuery = new Query(Criteria.where("siteId").is(siteId));
        Update update = new Update();
        update.set("disabled", true);
        update.set("updatedByUser", UserThreadLocalManager.getUserName());
        update.set("updateTime", LocalDateTime.now());
        mongoTemplate.updateMulti(searchQuery, update, TaskHoursStrategy.class);
        Query searchQuery2 = new Query(Criteria.where("id").is(taskHoursStrategy.getId()));
        Update update2 = new Update();
        update2.set("disabled", false);
        update2.set("updatedByUser", UserThreadLocalManager.getUserName());
        update2.set("updateTime", LocalDateTime.now());
        mongoTemplate.updateMulti(searchQuery2, update2, TaskHoursStrategy.class);
        refreshTaskStrategyType(siteId);
    }

    public void deleteTaskHoursStrategies(Integer siteId,List<String> ids){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for(String id : ids){
            TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
            taskHoursStrategyRepository.deleteById(id);
            if(taskHoursStrategy != null && id.equals(taskHoursStrategy.getId())){
                refreshTaskStrategyType(siteId);
            }
        }
    }
}
