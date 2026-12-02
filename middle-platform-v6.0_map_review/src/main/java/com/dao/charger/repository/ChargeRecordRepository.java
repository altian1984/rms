package com.dao.charger.repository;

import com.dao.charger.entity.ChargeRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Date;
import java.util.List;

/**
 * Created by Theo Zhang on 2018/11/15.
 */
public interface ChargeRecordRepository extends MongoRepository<ChargeRecord,String> {

	List<ChargeRecord> findByTaskId(String taskId);

	/**
	 * 获取时间在此之前的所有数据
	 * @param date
	 * @return
	 */
	List<ChargeRecord> findAllBySiteIdAndUpdateTimeBefore(Integer siteId, Date date);
}
