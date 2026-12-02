package com.dao.webhook.repository;

import com.dao.webhook.entity.WebHook;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface WebHookRepository extends MongoRepository<WebHook,String> {
    /**
     * 根据id查询
     * @param id
     * @return
     */
    WebHook findAllById(String id);

    void deleteByIdIn(List<String> ids);

    /**
     * 根据type查
     * @param type
     * @return
     */
    //List<webhook> findAllByWebHookType(String type);

    /**
     *
     * @param siteId
     * @return
     */
    List<WebHook> findAllBySiteId(Integer siteId);

    @Query(value = "{'urlMappingRelation.topic': ?0}")
    List<WebHook> getWebHooks(String topic);
}
