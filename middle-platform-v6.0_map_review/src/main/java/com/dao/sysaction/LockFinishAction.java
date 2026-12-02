package com.dao.sysaction;


import com.dao.dto.base.vda5050.*;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
@Slf4j
@Component("LockFinishAction")
public class LockFinishAction extends SystemAction{

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;

    public LockFinishAction(){
        code = Constant.SYSTEM_ACTION_PREFIX+ LockFinishAction.class.getSimpleName();
        name = "检测当前点是否可以锁中或在上一个点完成";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_LOCK_FINISH_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.HARD;
    }


    @Override
    public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask) {
        return vehicleAction;
    }

    @Override
    public void handler(Integer siteId, VehicleAction vehicleAction) {
        vehicleAction.setActionState(ActionState.FINISHED);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemoryService.deleteSystemAction(vehicleAction, commonSiteMemory);
        vehicleAction.setFinishTime(System.currentTimeMillis());
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
