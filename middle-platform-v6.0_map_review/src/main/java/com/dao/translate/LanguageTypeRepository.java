package com.dao.translate;

import com.dao.translate.entity.LanguageType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/03/11
 */
public interface LanguageTypeRepository extends MongoRepository<LanguageType, String> {

    /**
     * 根据code值来查询语言种类
     *
     * @param code
     * @return
     */
    LanguageType getByCode(String code);

    /**
     * 根据id查询
     *
     * @param id
     * @return
     */
    LanguageType getById(String id);

    @Query(value = "{'code':{$in: ?0}}")
    List<LanguageType> findAllByCodes(List<String> codes);

    /**
     * 根据语言类型删除语种
     */
    void deleteByCode(String code);
}
