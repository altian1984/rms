package com.dao.charger.repository;

import com.dao.entity.charger.ChargingRecord;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Wallen
 * @date 2023/2/15 16:09
 */
@Component
public interface ChargingRecordRepository extends MongoRepository<ChargingRecord, String> {
    /**
     * 查询充电桩登陆时间之后所有充电记录
     *
     * @param chargerId
     * @param addTime
     * @return
     */
    List<ChargingRecord> findAllByChargerIdAndCreateTimeAfter(String chargerId, LocalDateTime addTime);
}
