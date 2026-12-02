package com.dao.device.action;

import com.dao.entity.device.action.DeviceAction;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface DeviceActionRepository extends MongoRepository<DeviceAction, String> {

    DeviceAction findFirstBySiteIdAndCodeAndDeviceId(Integer siteId, String code, String deviceId);

    List<DeviceAction> findAllBySiteId(Integer siteId);

    List<DeviceAction> findAllByCodeIn(List<String> codes);

    List<DeviceAction> findAllByDeviceId(String deviceId);

    void deleteAllBySiteIdAndDeviceId(Integer siteId, String deviceId);

}
