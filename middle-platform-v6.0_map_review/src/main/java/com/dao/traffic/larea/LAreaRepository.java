package com.dao.traffic.larea;

import com.dao.traffic.area.entity.LArea;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;


public interface LAreaRepository extends MongoRepository<LArea, String> {

    /**
     * 根据mapId查找
     * @param mapId
     * @return
     */
    List<LArea> findAllByMapId(String mapId);
}
