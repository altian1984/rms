package com.dao.sso.repository;

import com.dao.sso.entity.UserLoginHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author altian
 * @date 2020-08-06 20:41
 */
public interface UserLoginHistoryRepository extends MongoRepository<UserLoginHistory, String> {

    List<UserLoginHistory> findByUsername(String username);

}
