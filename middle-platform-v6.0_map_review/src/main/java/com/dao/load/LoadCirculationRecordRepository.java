package com.dao.load;


import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface LoadCirculationRecordRepository extends MongoRepository<LoadCirculationRecord, String> {
    void deleteByIdIn(List<String> ids);

    List<LoadCirculationRecord> findAllBySiteId(Integer siteId);

    List<LoadCirculationRecord> findAllBySiteIdAndTaskId(Integer siteId, String taskId);

    List<LoadCirculationRecord> findAllByIdIn(List<String> ids);

    LoadCirculationRecord findFirstBySiteIdAndLoadCodeAndTaskIdAndLoadTypeOrderByUpdateTimeDesc(Integer siteId, String loadId, String taskId, String loadType);

    List<LoadCirculationRecord> findAllBySiteIdAndTargetCodeIn(Integer siteId, List<String> loadCodes);

}
