package com.dao.sso.repository;

import com.dao.sso.entity.AuthorityMenu;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author zhuyc
 * @description: app权限操作repository
 * @date 2019-09-23 15:00
 */
public interface AuthorityMenuRepository extends MongoRepository<AuthorityMenu, String> {

    /**
     * 根据id获取权限菜单
     *
     * @param id
     * @return
     */
    AuthorityMenu findAuthorityMenuById(String id);

    /**
     * 根据appCode获取权限菜单
     *
     * @param appCode
     * @return
     */
    AuthorityMenu getAuthorityMenuByModelCode(String modelCode);
}
