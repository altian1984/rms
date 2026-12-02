package com.dao.load;



import com.dao.entity.load.LoadType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface LoadTypeRepository extends MongoRepository<LoadType, String> {

    List<LoadType> findAllBySiteId(Integer siteId);

    List<LoadType> findByIdIn(List<String> ids);
}
