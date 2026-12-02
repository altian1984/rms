package com.dao.entity.device.action;

import com.dao.dto.base.vda5050.BlockingType;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.common.BaseEntity;
import com.dao.entity.device.connect.PLCOperationInfo;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;


@Document(collection = "DaoDeviceAction")
@Data
@CompoundIndexes(
		{
				@CompoundIndex(name = "deviceActionSearch", def = "{code : 1 }")
		})
public  class DeviceAction extends BaseEntity {

	@Id
	String id;// deviceId + actionCode
	String code;
	String deviceId;
	String deviceTypeCode;
	Integer siteId;
	String name;
	String desc;
	String translateName;
	String translateDesc;
	Boolean isReadOnly =false; //用户是否只读
	Boolean isUserVisible =true;//用户是否可见
	String version;
	Boolean isAutoFinish;
	BlockingType blockingType; //动作执行模式
	Boolean isMonitor = false;
	boolean needSwitchLock = false;//是否需要切换锁格
	String arriveLogic;
	List<String> systemScene = Collections.singletonList("system-rmp");


	List<PLCOperationInfo> details;//动作绑定的ip 一般是一个。特殊情况一个动作需要操作多个ip的不同地址
	private List<DeviceActionFinishCondition> deviceActionFinishConditions;//判断当前动作是否可以完成 需读取的地址
	private List<VehicleAction> actionList; //调用其他动作

	private List<DeviceActionOperateFlow> operateFlow; //操作流程

	private Map<String,Object> params;
	private Boolean isStatusAction = false; //是否是状态动作 状态动作只用于获取当前状态 如 自动门 门状态，电梯楼层 等

	private float triggerInterval; //记录单位是秒 后台判断*1000
}
