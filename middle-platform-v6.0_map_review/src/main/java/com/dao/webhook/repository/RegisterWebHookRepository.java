package com.dao.webhook.repository;

import com.dao.webhook.entity.RegisterMessage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RegisterWebHookRepository extends MongoRepository<RegisterMessage, String> {
    void deleteByTopic(String topic);

    List<RegisterMessage> getAllByTopic(String topic);

    List<RegisterMessage> getAllBySiteId(Integer siteId);

    RegisterMessage findOneById(String id);
}
