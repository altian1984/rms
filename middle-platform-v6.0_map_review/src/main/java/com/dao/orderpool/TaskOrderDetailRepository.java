package com.dao.orderpool;



import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

@Component
public interface TaskOrderDetailRepository extends MongoRepository<OrderDetailDTO, String> {

}
