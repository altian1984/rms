package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.traffic.PathActionTask;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component("RecordTimeAction")
public class RecordTimeAction extends SystemAction{
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private CommonSiteMemoryService commonSiteMemoryService;


    public RecordTimeAction(){
        code = Constant.SYSTEM_ACTION_PREFIX+ RecordTimeAction.class.getSimpleName();
        name = "自定义计时";//TODO 国际化
        desc = MessageConstant.PLATFORM_SYSTEM_ACTION_RECORD_TIME_DESC;//TODO 国际化
        version = "1.0";
        isAutoFinish = false;
        blockingType = BlockingType.NONE;

        SystemActionParam type = new SystemActionParam();
        type.setCode(ParamType.TYPE.toString());
        type.setDesc("计时");
        type.setName("计时");
        type.setType(ValueDataType.SELECT);
        type.setIsOptional(false);

        systemActionParamList.add(type);

        SystemActionParam code = new SystemActionParam();
        code.setCode(ParamType.CODE.toString());
        code.setDesc("计时编号");
        code.setName("计时编号");
        code.setType(ValueDataType.STRING);
        code.setIsOptional(false);

        systemActionParamList.add(code);

        SystemActionParam name = new SystemActionParam();
        name.setCode(ParamType.NAME.toString());
        name.setDesc("计时名称");
        name.setName("计时名称");
        name.setType(ValueDataType.STRING);
        name.setIsOptional(false);

        systemActionParamList.add(name);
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
        if (vehicleAction != null){
            vehicleAction.setActionState(ActionState.FINISHED);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            commonSiteMemoryService.deleteSystemAction(vehicleAction, commonSiteMemory);
            vehicleAction.setFinishTime(System.currentTimeMillis());
        }
    }

    @Override
    public void eventHandler(Integer siteId, String json) {

    }
}
