package com.dao.sso.repository;

import com.dao.sso.entity.App;
import com.dao.sso.entity.AppCode;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
public interface AppRepository extends MongoRepository<App,String> {

    App getAppByAppCode(AppCode appCode);
}
