package com.dao.device.entity;

import com.dao.entity.device.DeviceEntity;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface DeviceEntityRepository extends MongoRepository<DeviceEntity, String> {

    List<DeviceEntity> findAllBySiteId(Integer siteId);

    List<DeviceEntity> findAllBySiteIdAndDeviceTypeCode(Integer siteId, String code);

}
