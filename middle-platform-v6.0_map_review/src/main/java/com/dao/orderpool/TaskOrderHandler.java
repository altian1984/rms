package com.dao.orderpool;


import com.dao.entity.path.TaskStatus;
import com.dao.memory.CommonSiteMemory;

import java.util.List;

public interface TaskOrderHandler {

    TaskOrder submit(TaskOrder taskOrder);

    boolean prepare(TaskOrder taskOrder);

    void execute(TaskOrder taskOrder);

    void end(TaskOrder taskOrder);

    void cancel(TaskOrder taskOrder);

    void transferToExecute(TaskOrder taskOrder);

    TaskStatus init(TaskOrder taskOrder);

    List<TaskOrder> sortTaskOrder(Integer siteId,List<TaskOrder> taskOrders);

    void doPrepareLoop(Integer siteId, CommonSiteMemory commonSiteMemory, List<TaskOrder> taskOrders);

    void doExecuteLoop(Integer siteId,CommonSiteMemory commonSiteMemory, List<TaskOrder> taskOrders);

    List<TaskOrder> checkTaskOrder(CommonSiteMemory commonSiteMemory,LoadOrderDTO loadOrderDTO,List<LoadOrderDTO> loadOrderDTOS);
}