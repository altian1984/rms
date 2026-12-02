package com.dao.sso.service;

import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.GlobalMemory;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.entity.TimeZone;
import com.dao.sso.entity.Environment;
import com.dao.sso.entity.User;
import com.dao.sso.repository.EnvironmentRepository;
import com.dao.sso.repository.TimeZoneRepository;
import com.dao.util.PropertyUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author wangrifeng
 * @date 2019/08/01
 */
@Service
public class EnvironmentService {

    @Autowired
    private EnvironmentRepository environmentRepository;

    @Autowired
    MongoTemplate template;

    @Autowired
    private TimeZoneRepository timeZoneRepository;

    public final static String ONE = "1";

    public final static String ZERO = "0";

    /**
     * 新增自定义环境
     * @param environment
     * @return
     */
    public ResultDTO saveEnironment(Environment environment){
        ResultDTO result = new ResultDTO(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.FAILED));
        User user = UserThreadLocalManager.getUser();
        if (StringUtils.isEmpty(environment.getUserId())){
            environment.setUserId(user.getId());
        }
        if (StringUtils.isEmpty(environment.getUserName())){
            environment.setUserName(user.getUsername());
        }
        if (environment.getFlag().equals(ONE)){
            updateEnvFalgToZero(user.getId(),environment.getAppCode());
        }
        Environment tempEnvironment = environmentRepository.save(environment);
        if (null != tempEnvironment){
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        }
        return result;
    }

    /**
     * 根据id删除自定义环境
     * @param id
     * @return
     */
    public ResultDTO deleteEnironment(String id){
        environmentRepository.deleteById(id);
        ResultDTO result = new ResultDTO(StatusConstant.SUCCESS,PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }

    /**
     * 查询所有的自定义环境
     * @return
     */
    public List<Environment> getAllEnvironment(){
        User user = UserThreadLocalManager.getUser();
        List<Environment> environmentList = environmentRepository.getEnvironmentByUserId(user.getId());
        return environmentList;
    }

    /**
     * 更新自定义环境
     * @param newEnvironment
     * @return
     */
    public ResultDTO updateEnvironmen(Environment newEnvironment){
        ResultDTO result = new ResultDTO(StatusConstant.FAILED,PropertyUtil.getMessage(MessageConstant.FAILED));
        Environment oldEnvironment = environmentRepository.findById(newEnvironment.getId()).get();
        oldEnvTransitionNewEnv(oldEnvironment, newEnvironment);
        if (oldEnvironment.getFlag().equals(ONE)){
            updateEnvFalgToZero(oldEnvironment.getUserId(),newEnvironment.getAppId());
        }
        Environment tempEnvironment = environmentRepository.save(oldEnvironment);
        if (null != tempEnvironment){
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        }
        return result;
    }

    /**
     * 根据userId查询自定义环境
     * @param userId
     * @return
     */
    public List<Environment> getEnvironmentListByUser(String userId, String appCode){
        return environmentRepository.getEnvironmentByUserIdAndAndAppCode(userId, appCode);
    }


    /**
     * 修改默认标记
     */
    public ResultDTO updateEnvFlag(String id, String userId, String appCode){
        ResultDTO result = new ResultDTO(StatusConstant.FAILED,PropertyUtil.getMessage(MessageConstant.FAILED));
        if(StringUtils.isEmpty(id)){
            updateEnvFalgToZero(userId, appCode);
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        }else {
            updateEnvFalgToZero(userId, appCode);
            Environment environment = environmentRepository.findById(id).get();
            if (environment != null){
                environment.setFlag(ONE);
                environmentRepository.save(environment);
                result.setCode(StatusConstant.SUCCESS);
                result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
            }
        }
        return result;
    }

    /**
     * 修改flag（将默认的flag改为不默认）
     * @param userId
     * @param appCode
     */
    public void updateEnvFalgToZero(String userId, String appCode){
        Query searchQuery = new Query(Criteria.where("userId").is(userId));
        Update update = new Update();
        update.set("flag", ZERO);
        template.updateMulti(searchQuery, update, Environment.class);
        /*List<Environment> environmentList = environmentRepository.getEnvironmentByUserIdAndAndAppCode(userId, appCode);
        if (!StringUtils.isEmpty(environmentList)){
            for (Environment environment : environmentList){
                if (environment.getFlag().equals(ONE)){
                    environment.setFlag(ZERO);
                    environmentRepository.save(environment);
                }
            }
        }*/

    }

    public void oldEnvTransitionNewEnv(Environment oldEnvironment, Environment newEnvironment){
        if(!StringUtils.isEmpty(newEnvironment.getAppCode())){
            oldEnvironment.setAppCode(newEnvironment.getAppCode());
        }
        if (!StringUtils.isEmpty(newEnvironment.getAppId())){
            oldEnvironment.setAppId(newEnvironment.getAppId());
        }
        if (!StringUtils.isEmpty(newEnvironment.getEnvName())){
            oldEnvironment.setEnvName(newEnvironment.getEnvName());
        }
        if (!StringUtils.isEmpty(newEnvironment.getEnvUrl())){
            oldEnvironment.setEnvUrl(newEnvironment.getEnvUrl());
        }
        if (!StringUtils.isEmpty(newEnvironment.getFlag())){
            oldEnvironment.setFlag(newEnvironment.getFlag());
        }
        if (newEnvironment.getAdditionalInfos() != null){
            oldEnvironment.setAdditionalInfos(newEnvironment.getAdditionalInfos());
        }
    }

    /**
     * 获取系统时间，本地时间和用户时间的时区及时间
     * @return
     */
    public TimeZone getTimeZone() {
        TimeZone timeZone = new TimeZone();
        TimeZone systemTimeZone = timeZoneRepository.findById("system").orElse(null);
        if (systemTimeZone != null){
            timeZone.setSystemName(systemTimeZone.getSystemName());
            timeZone.setSystemTimeZone(systemTimeZone.getSystemTimeZone());
            timeZone.setSystemTime(LocalDateTime.now());
        }else {
            timeZone.setSystemName("system");
            timeZone.setSystemTimeZone(System.getProperty("user.timezone"));
            timeZone.setSystemTime(LocalDateTime.now());
        }
        timeZone.setLocalName("local");
        timeZone.setLocalTimeZone(System.getProperty("user.timezone"));

        timeZone.setLocalTime(LocalDateTime.now());

        User user = UserThreadLocalManager.getUser();
        String userTimeZone = user.getUserTimeZone();

        timeZone.setUserName("user");
        timeZone.setUserTimeZone(userTimeZone);
        timeZone.setUserTime(LocalDateTime.now());

        return timeZone;
    }

    /**
     * 设置系统时区
     * @param timeZone
     */
    public void setSystemTimeZone(String timeZone) {
        if (StringUtils.isEmpty(timeZone)){
            timeZone = System.getProperty("user.timezone");
        }
        TimeZone zone = new TimeZone();
        zone.setSystemName("system");
        zone.setSystemTimeZone(timeZone);
        GlobalMemory.timeZoneId = timeZone;
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(timeZone));
        timeZoneRepository.save(zone);
    }

    /**
     * 获取系统时区
     * @return
     */
    public TimeZone getSystemTimeZone() {
        TimeZone zone = timeZoneRepository.findById("system").orElse(null);
        if (zone == null){
            zone = new TimeZone();
            zone.setSystemName("system");
            zone.setSystemTimeZone(System.getProperty("user.timezone"));
            zone.setSystemTime(LocalDateTime.now());
        }
        return zone;
    }
}
