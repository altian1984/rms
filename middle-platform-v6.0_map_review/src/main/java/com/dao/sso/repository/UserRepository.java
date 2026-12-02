package com.dao.sso.repository;

import com.dao.sso.entity.User;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
public interface UserRepository extends MongoRepository<User,String> {

    User findByUsername(String username);

    User findUserById(String id);

}
