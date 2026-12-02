package com.dao.sysaction;

import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ParamType;
import com.dao.memory.CommonSiteMemory;
import com.dao.traffic.PathActionTask;
import com.dao.util.Constant;
import lombok.Data;

import java.util.*;

@Data
public abstract class SystemAction {


	String code;
	String name;
	Boolean isReadOnly =false; //用户是否只读
	Boolean isUserVisible =true;//用户是否可见
	String desc;
	String version;
	Boolean isAutoFinish;
	List<String> systemScene = Collections.singletonList(Constant.system_scene);//场景平台
	BlockingType blockingType;
	List<SystemActionParam> systemActionParamList = new ArrayList<>();


	/**
	 * 系统动作的参数
	 */
	@Data
	public class SystemActionParam {

		String code;
		String name;
		String desc;
		Boolean isOptional =true; //是否不是必填
		Boolean isSupportVariable = false; //是否支持变量
		ValueDataType type;// 参数的类型，目的是让前端约束输入
		//下拉框key是code或者id，value是name
		Map<String, String> options;
	}

	public abstract VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask);

	public abstract VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask);

	/**
	 * 处理系统动作
	 * @param vehicleAction 支持多个参数，无值为null
	 */
	public abstract void handler(Integer siteId, VehicleAction vehicleAction);

	/**
	 * 监听系统动作事件,等价于异步处理返回
	 * @param json payload为json的String
	 */
	public abstract void  eventHandler(Integer siteId, String json);
}

