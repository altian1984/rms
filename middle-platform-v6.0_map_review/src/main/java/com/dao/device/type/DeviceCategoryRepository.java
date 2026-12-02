package com.dao.device.type;

import com.dao.entity.device.DeviceCategory;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface DeviceCategoryRepository extends MongoRepository<DeviceCategory, String> {
    List<DeviceCategory> findAllBySiteId(Integer siteId);

    DeviceCategory findByCodeAndDeviceAdapterType(String code,String deviceAdapterType);

    DeviceCategory findByCode(String code);

    Integer deleteByIdIn(List<String> ids);

    List<DeviceCategory> findAllByDeviceAdapterType(String deviceAdapterType);
}
