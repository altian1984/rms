package com.dao.charger.repository;

import com.dao.entity.charger.ChargerErrorRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * 充电桩错误记录
 *
 * @author wallen
 * @date 2022/8/31 17:06
 */
public interface ChargerErrorRecordRepository  extends MongoRepository<ChargerErrorRecord, String> {
}
