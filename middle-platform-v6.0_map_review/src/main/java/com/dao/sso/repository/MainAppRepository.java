package com.dao.sso.repository;

import com.dao.sso.entity.MainApp;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/07/20
 */
public interface MainAppRepository extends MongoRepository<MainApp,String> {

    /**
     * 根据webAddress查询
     * @param webAddress
     * @return
     */
    MainApp getById(String id);

    /**
     * 根据查询
     * @param webAddress
     * @return
     */
    MainApp getByWebAddress(String webAddress);
}
