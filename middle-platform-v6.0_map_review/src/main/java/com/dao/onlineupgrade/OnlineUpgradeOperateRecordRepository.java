package com.dao.onlineupgrade;


import com.dao.onlineupgrade.entity.OnlineUpgradeOperateRecord;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface OnlineUpgradeOperateRecordRepository extends MongoRepository<OnlineUpgradeOperateRecord, String> {

    List<OnlineUpgradeOperateRecord> findAllByFileNamesContains(String filename);
}
