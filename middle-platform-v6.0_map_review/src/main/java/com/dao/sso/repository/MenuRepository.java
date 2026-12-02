package com.dao.sso.repository;

import com.dao.sso.entity.Menu;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
public interface MenuRepository extends MongoRepository<Menu,String> {

   //List<Menu> selectMenuByAppId(String appId);

}