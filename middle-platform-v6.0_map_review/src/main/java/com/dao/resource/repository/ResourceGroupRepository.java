package com.dao.resource.repository;

import com.dao.entity.action.ParamType;
import com.dao.entity.resource.ResourceGroup;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ResourceGroupRepository extends MongoRepository<ResourceGroup, String> {

    /**
     * 根据key查找
     * @param code
     * @return
     */
    int countByCodeAndSiteId(String code, Integer siteId);

    /**
     * 根据siteId和code查资源自
     * @return
     */
    List<ResourceGroup> findAllBySiteIdAndCodeIn(Integer siteId, List<String> codes);

    /**
     * 根据siteId和type获取资源
     * @param siteId
     * @param groupType
     * @return
     */
    List<ResourceGroup> findAllBySiteIdAndGroupType(Integer siteId, String groupType);

    /**
     * 根据siteId获取所有资源
     * @param siteId
     * @return
     */
    List<ResourceGroup> findAllBySiteId(Integer siteId);
    
    /**
     *
     * @param siteId
     * @param code
     * @return
     */
    ResourceGroup findBySiteIdAndCode(Integer siteId, String code);

    /**
     * 根据siteId和code删除
     * @param siteId
     * @param code
     */
    void deleteBySiteIdAndCode(Integer siteId, String code);

    List<ResourceGroup> findAllByIdIn(List<String> ids);
}
