package com.dao.sso.repository;

import com.dao.sso.entity.UserRole;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author zhuyc
 * @description: 用户角色操作repository
 * @date 2019-09-25 15:00
 */
public interface UserRoleRepository extends MongoRepository<UserRole, String> {

    /**
     * 根据用户id获取用户角色
     *
     * @param userId
     * @return
     */
    UserRole findUserRoleByUserId(String userId);



    /**
     * 根据用户id删除相关的所有用户角色
     *
     * @param userId
     */
    void deleteAllByUserId(String userId);
}
