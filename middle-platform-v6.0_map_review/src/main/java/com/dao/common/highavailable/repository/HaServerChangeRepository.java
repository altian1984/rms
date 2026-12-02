package com.dao.common.highavailable.repository;

import com.dao.common.highavailable.HaServerChange;
import org.springframework.data.mongodb.repository.MongoRepository;


public interface HaServerChangeRepository extends MongoRepository<HaServerChange, String> {

}
