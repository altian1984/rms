package com.dao.sso.repository;

import com.dao.sso.entity.Log;
import org.springframework.data.mongodb.repository.MongoRepository;


import java.util.Date;
import java.util.List;

public interface LogRepository extends MongoRepository<Log, String> {

    List<Log> findAllBySiteIdAndUpdatetimeBefore(Integer siteId, Date date);
}
