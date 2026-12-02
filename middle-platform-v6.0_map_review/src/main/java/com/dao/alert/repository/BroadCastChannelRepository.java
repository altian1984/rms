package com.dao.alert.repository;

import com.dao.alert.entity.BroadCastChannel;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author qianl
 * @description: 记录警告播报配置
 * @date 2021-11-25
 */
public interface BroadCastChannelRepository extends MongoRepository<BroadCastChannel,String> {

    List<BroadCastChannel> findAllBySiteId(Integer siteId);

    Integer deleteByIdIn(List<String> ids);

}
