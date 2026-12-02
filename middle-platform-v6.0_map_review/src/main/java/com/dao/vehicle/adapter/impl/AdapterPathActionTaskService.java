package com.dao.vehicle.adapter.impl;

import com.dao.traffic.PathActionTask;

/**
 * @author wallen
 * @date 2024/7/26 14:21
 */
public interface AdapterPathActionTaskService {
    /**
     * 更新任务
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param pathActionTask
     */
    void handleVehiclePathActionTask(Integer siteId, String vehicleUniqueId, PathActionTask pathActionTask);

    /**
     * 获取任务预估剩余时间
     *  @param siteId
     * @param vehicleUniqueId
     * @param pathActionTask
     */
    void setTaskRemainTime(Integer siteId, String vehicleUniqueId, PathActionTask pathActionTask);

    /**
     * 通知小车有新任务生成
     * @param siteId
     * @param vehicleUniqueId
     */
    void noticeVehicleNewPathActionTask(Integer siteId, String vehicleUniqueId);
}
