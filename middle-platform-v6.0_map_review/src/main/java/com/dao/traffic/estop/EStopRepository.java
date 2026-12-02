package com.dao.traffic.estop;

import com.dao.traffic.estop.entity.EStop;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;


public interface EStopRepository extends MongoRepository<EStop, String> {

    /**
     * 根据mapId查找
     * @param mapId
     * @return
     */
    List<EStop> findAllByMapId(String mapId);
}
