package com.dao.resource.repository;

import com.dao.resource.entity.ResourceGroupBind;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ResourceGroupBindRepository extends MongoRepository<ResourceGroupBind, String> {

    /**
     * 根据siteId获取所有资源绑定关系
     * @param siteId
     * @return
     */
    List<ResourceGroupBind> findAllBySiteId(Integer siteId);

    /**
     * 根据绑定资源和被绑定的资源code查找
     * @param bindCode
     * @param resourceCode
     * @return
     */
    ResourceGroupBind findBySiteIdAndBindCodeAndResourceCode(Integer siteId,String bindCode, String resourceCode);

    void deleteBySiteIdAndBindCode(Integer siteId, String bindCode);

    void deleteBySiteIdAndResourceCode(Integer siteId, String resourceCode);
}
