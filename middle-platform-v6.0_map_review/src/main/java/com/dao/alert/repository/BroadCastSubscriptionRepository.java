package com.dao.alert.repository;

import com.dao.alert.entity.BroadCastSubscription;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author qianl
 * @description: 记录警告播报配置
 * @date 2021-11-25
 */
public interface BroadCastSubscriptionRepository extends MongoRepository<BroadCastSubscription,String> {

    Integer deleteByIdIn(List<String> ids);

    List<BroadCastSubscription> findAllByUserId(String userId);

    List<BroadCastSubscription> findAllByBroadCastId(String broadCastId);

    List<BroadCastSubscription> findAllByBroadCastIdIn(List<String> ids);
}
