package com.dao.traffic;

import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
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
import java.util.List;


@Slf4j
@Service
public class TrafficStrategyService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TrafficStrategyRepository trafficStrategyRepository;

    @Autowired
    private MongoTemplate mongoTemplate;


    public void refreshTrafficStrategyType(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<TrafficStrategy> trafficStrategies = trafficStrategyRepository.findBySiteIdAndDisabled(siteId,false);
        boolean useDefault = true;
        if(!CollectionUtils.isEmpty(trafficStrategies)){
            for(TrafficStrategy hoursStrategy : trafficStrategies){
                if(StrategyUtil.useTaskHoursStrategy(commonSiteMemory,hoursStrategy)){
                    useDefault = false;
                    commonSiteMemory.setCurrentTrafficStrategy(hoursStrategy);
                    break;
                }
            }
        }
        if(useDefault){
            TrafficStrategy trafficStrategy = null;
            if (!CollectionUtils.isEmpty(GlobalMemory.trafficStrategyMap)) {
                for(TrafficStrategy hoursStrategy : GlobalMemory.trafficStrategyMap.values()){
                    if(!hoursStrategy.isDisabled()){
                        trafficStrategy = hoursStrategy;
                        break;
                    }
                }
            }
            if(trafficStrategy == null){
                trafficStrategy = new TrafficStrategy();
                trafficStrategy.setTrafficStrategyType(Constant.DEFAULT);
                trafficStrategy.setName(Constant.DEFAULT);
                trafficStrategy.setId(Constant.DEFAULT);

            }
            commonSiteMemory.setCurrentTrafficStrategy(trafficStrategy);
        }
    }

    public List<TrafficStrategy> getSiteTrafficStrategy(Integer siteId){
        List<TrafficStrategy> trafficStrategies = trafficStrategyRepository.findBySiteId(siteId);
        boolean flag = false;
        List<String> types = new ArrayList<>();
        for(TrafficStrategy trafficStrategy : trafficStrategies){
            if(!trafficStrategy.isDisabled()){
                flag = true;
            }
            types.add(trafficStrategy.getTrafficStrategyType());
        }
        for(TrafficStrategy trafficStrategy : GlobalMemory.trafficStrategyMap.values()){
            if(!types.contains(trafficStrategy.getTrafficStrategyType())){
                TrafficStrategy clone = Util.GSON.fromJson(Util.GSON.toJson(trafficStrategy),TrafficStrategy.class);
                if(flag){
                    clone.setDisabled(true);
                }
                trafficStrategies.add(clone);
            }
        }
        return trafficStrategies;
    }

    public TrafficStrategy saveTrafficStrategy(TrafficStrategy trafficStrategy,Integer siteId){
        if(siteId != null && trafficStrategy.getTrafficStrategyType() != null){
            String id = Util.createId(siteId,trafficStrategy.getTrafficStrategyType());
            trafficStrategy.setSiteId(siteId);
            trafficStrategy.setId(id);
            TrafficStrategy result = trafficStrategyRepository.save(trafficStrategy);
            if(!trafficStrategy.isDisabled()){
                activeTrafficStrategy(trafficStrategy,siteId);
            }else{
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                TaskHoursStrategy currentStrategy = commonSiteMemory.getCurrentTaskStrategy();
                if(currentStrategy != null && id.equals(currentStrategy.getId())){
                    refreshTrafficStrategyType(siteId);
                }
            }
            return result;
        }
        return null;
    }

    public void activeTrafficStrategy(TrafficStrategy trafficStrategy,Integer siteId){
        trafficStrategy.setDisabled(false);
        trafficStrategy.setSiteId(siteId);
        Query searchQuery = new Query(Criteria.where("siteId").is(siteId));
        Update update = new Update();
        update.set("disabled", true);
        update.set("updatedByUser", UserThreadLocalManager.getUserName());
        update.set("updateTime", LocalDateTime.now());
        mongoTemplate.updateMulti(searchQuery, update, TrafficStrategy.class);
        Query searchQuery2 = new Query(Criteria.where("id").is(trafficStrategy.getId()));
        Update update2 = new Update();
        update2.set("disabled", false);
        update2.set("updatedByUser", UserThreadLocalManager.getUserName());
        update2.set("updateTime", LocalDateTime.now());
        mongoTemplate.updateMulti(searchQuery2, update2, TrafficStrategy.class);
        refreshTrafficStrategyType(siteId);
    }

    public void deleteTrafficStrategies(Integer siteId,List<String> ids){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for(String id : ids){
            TrafficStrategy trafficStrategy = commonSiteMemory.getCurrentTrafficStrategy();
            trafficStrategyRepository.deleteById(id);
            if(trafficStrategy != null && id.equals(trafficStrategy.getId())){
                refreshTrafficStrategyType(siteId);
            }
        }
    }
}
