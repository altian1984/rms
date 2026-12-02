package com.dao.sso.repository;


import com.dao.sso.entity.Site;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 *  @author wangrifeng
 *  @date 2019-01-28 13:55
 */
public interface SiteRepository extends MongoRepository<Site, String> {

    Site findSiteBySiteId(Integer siteId);
}
