package com.dao.vehicle.adapter;

import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.adapter.AdapterType;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.memory.CommonSiteMemory;

import java.util.Map;

public interface AdapterInfoInter {

    void initAdapter();

    /**
     * 适配器注册(注册适配器和车型)
     * @return
     */
    AdapterType registeredAdapter();

    /**
     * 获取动作结构
     * @param vehicleModel
     * @param action
     * @return
     */
    VehicleAction getActionByActionId(VehicleAction action, VehicleModel vehicleModel);
}
