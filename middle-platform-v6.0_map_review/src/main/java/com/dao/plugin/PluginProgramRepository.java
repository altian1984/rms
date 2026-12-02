package com.dao.plugin;



import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PluginProgramRepository extends MongoRepository<PluginProgram, String> {

    List<PluginProgram> findBySiteId(Integer siteId);

    List<PluginProgram> findBySiteIdAndDisabled(Integer siteId, Boolean disabled);
}
