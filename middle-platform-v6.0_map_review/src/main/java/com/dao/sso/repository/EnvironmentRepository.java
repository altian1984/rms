package com.dao.sso.repository;

import com.dao.sso.entity.Environment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author wangrifeng
 * @date 2019/08/01
 */
public interface EnvironmentRepository extends MongoRepository<Environment,String> {


    List<Environment> getEnvironmentByUserId(String userId);

    List<Environment> getEnvironmentByUserIdAndAndAppCode(String userId, String appCode);

}
