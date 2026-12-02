package com.dao.device.type;

import com.dao.entity.device.DeviceEntity;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.memory.CommonSiteMemory;
import lombok.Data;

import java.util.concurrent.ExecutionException;

@Data
public abstract class DeviceType {

	//设备类型code
	public String code;
	//设备类型名称
	public String name;
	//描述
	public String desc;
	//设备关联adapter code
	public String deviceAdapterTypeCode;


	/**
	 * 处理设备动作
	 */
	public abstract void handle(CommonSiteMemory commonSiteMemory, DeviceEntity deviceEntity, String actionCode, VehicleAction vehicleAction, String taskId) throws ExecutionException, InterruptedException;

	public abstract void cancel(CommonSiteMemory commonSiteMemory, DeviceEntity deviceEntity, String actionCode, VehicleAction vehicleAction, String taskId) throws ExecutionException, InterruptedException;
}
