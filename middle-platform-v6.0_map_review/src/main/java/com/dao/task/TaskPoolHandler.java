package com.dao.task;


import com.dao.memory.CommonSiteMemory;
import com.dao.task.dto.PrepareResourceDTO;
import com.dao.task.dto.PrepareTaskDTO;
import com.dao.task.entity.VehicleTask;

import java.util.List;

public interface TaskPoolHandler {

    /**
     * 任务池
     * @param commonSiteMemory
     */
    void doPrepare(CommonSiteMemory commonSiteMemory);

    /**
     * 任务分配资源打分
     * @param vehicleTask
     * @param commonSiteMemory
     * @param prepareResourceDTO
     * @return
     */
    List<PrepareTaskDTO> createPrePareTask(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, PrepareResourceDTO prepareResourceDTO);

    /**
     * 任务小车排序
     * @param prepareTaskDTOS
     * @param commonSiteMemory
     * @return
     */
    List<PrepareTaskDTO> sortTask(List<PrepareTaskDTO> prepareTaskDTOS,CommonSiteMemory commonSiteMemory);

    /**
     * 任务执行及各事件处理
     * @param siteId
     * @param taskId
     * @param commonSiteMemory
     */
    void doExecute(Integer siteId, String taskId, CommonSiteMemory commonSiteMemory);

}
