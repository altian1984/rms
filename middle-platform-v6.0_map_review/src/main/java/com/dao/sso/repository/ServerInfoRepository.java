package com.dao.sso.repository;

import com.dao.sso.entity.ServerInfo;
import org.springframework.data.mongodb.repository.MongoRepository;


public interface ServerInfoRepository extends MongoRepository<ServerInfo,String> {


}
