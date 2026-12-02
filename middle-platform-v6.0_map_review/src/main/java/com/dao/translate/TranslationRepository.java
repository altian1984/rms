package com.dao.translate;

import com.dao.translate.entity.Translation;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/11
 */
public interface TranslationRepository extends MongoRepository<Translation, String> {

    /**
     * 根据id进行查询
     *
     * @param id
     * @return
     */
    Translation getById(String id);

    /**
     * 根据appCode来删除全部
     *
     * @param appCode
     * @return
     */
    Integer deleteAllByAppCode(String appCode);

    /**
     * 根据appCode和LanguageKey进行删除
     *
     * @param appCode
     * @param languageKey
     * @return
     */
    Integer deleteByAppCodeAndLanguageKey(String appCode, String languageKey);

    /**
     * 根据appCode和LanguageKey进行查询
     *
     * @param appCode
     * @return
     */
    List<Translation> getAllByAppCode(String appCode);

    /**
     * 根据appCode和LanguageKey进行查询
     *
     * @param appCode
     * @param languageKey
     * @return
     */
    Translation getByAppCodeAndLanguageKey(String appCode, String languageKey);

    /**
     * 根据appCode和LanguageKeys进行查询
     *
     * @param appCode
     * @param languageKeys
     * @return
     */
    List<Translation> getByAppCodeAndLanguageKeyIn(String appCode, List<String> languageKeys);
}
