package com.dao.scene.custom;


import com.dao.scene.custom.entity.CustomTask;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CustomTaskRepository extends MongoRepository<CustomTask, String> {
    /**
     * 根据siteId查询自定义任务
     * @param siteId
     * @return
     */
    List<CustomTask> findAllBySiteId(Integer siteId);

    void deleteAllByIdIn(List<String> ids);

    CustomTask findBySiteIdAndCode(Integer siteId, String code);

    /**
     * 多个code查询任务
     * @param siteId
     * @param codes
     * @return
     */
    List<CustomTask> findBySiteIdAndCodeIn(Integer siteId, List<String> codes);

}
