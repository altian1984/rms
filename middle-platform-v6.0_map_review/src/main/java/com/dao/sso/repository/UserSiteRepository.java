package com.dao.sso.repository;

import com.dao.sso.entity.UserSite;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-29 11:37
 */
public interface UserSiteRepository extends MongoRepository<UserSite,String> {

    List<UserSite> getUserSiteByUserId(String userId);

    List<UserSite> getUserSiteBySiteId(Integer siteId);
}
