package com.dao.orderpool;


import com.dao.entity.path.TaskStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface TaskOrderRepository extends MongoRepository<TaskOrder, String> {

    @Query(value = "{'siteId':?0, 'orderCode':?1, 'status':{$in: ?2}}")
    List<TaskOrder> getTaskOrders(Integer siteId,String orderCode, List<TaskStatus> taskStatusList);

    @Query(value = "{'siteId':?0, 'status':{$in: ?1}}")
    List<TaskOrder> getTaskOrdersByStatus(Integer siteId, List<TaskStatus> taskStatusList);

    @Query(value = "{'siteId':?0, 'orderCode':{$in: ?1}}")
    List<TaskOrder> getTaskOrdersByOrderCode(Integer siteId,List<String> orderCodes);

    List<TaskOrder> findBySiteIdAndOrderCode(Integer siteId, String orderCode);

}
