package com.dao.init;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface DaoLockRepository extends MongoRepository<DaoLock,String> {

}
