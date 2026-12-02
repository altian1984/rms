package com.dao.traffic.cbs.model;

import lombok.Data;

import java.util.List;

/**
 * 死锁记录
 * @author Mireille
 * @date 2025 09
 */
@Data
public class DeadLockRecord {

    Integer siteId;

    String mapId;

    List<String> vehicleUniqueIds;

    /**
     * 创建时间
     */
    long createTime;

    /**
     * 最后处理时间
     */
    long lastHandleTime;

    /**
     * 是否处理完成
     */
    boolean isFinish;
}
