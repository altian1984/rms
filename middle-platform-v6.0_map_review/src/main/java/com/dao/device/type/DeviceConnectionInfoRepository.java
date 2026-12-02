package com.dao.device.type;

import com.dao.entity.device.connect.PLCConnectionInfo;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface DeviceConnectionInfoRepository extends MongoRepository<PLCConnectionInfo, String> {
    List<PLCConnectionInfo> findAllBySiteId(Integer siteId);
}
