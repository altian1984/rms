package com.dao.translate;

import com.dao.translate.entity.AppLanguage;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/13
 */
public interface AppLanguageRepository extends MongoRepository<AppLanguage, String> {

    /**
     * 根据appCode查询
     *
     * @param appCode
     * @return
     */
    AppLanguage getByAppCode(String appCode);

    /**
     * 根据id查询
     *
     * @param id
     * @return
     */
    AppLanguage getById(String id);
}
