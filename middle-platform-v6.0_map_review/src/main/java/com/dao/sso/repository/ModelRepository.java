package com.dao.sso.repository;

import com.dao.sso.entity.Module;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/08/07
 */
public interface ModelRepository extends MongoRepository<Module, String> {

    /**
     * 根据appCode查询
     * @param appCode
     * @return
     */
    List<Module> findAllByAppCodeIn(List<String> appCode);

}
