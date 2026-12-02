package com.dao.storage;


import com.dao.entity.storage.StorageModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface StorageModelRepository extends MongoRepository<StorageModel, String> {

    StorageModel findByCode(String code);

    void deleteByIdIn(List<String> ids);

    List<StorageModel> findAllByIdIn(List<String> ids);

}
