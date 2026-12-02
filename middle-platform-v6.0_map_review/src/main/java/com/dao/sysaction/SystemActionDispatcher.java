package com.dao.sysaction;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ExecuteParam;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ParamType;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.traffic.PathActionTask;
import com.dao.util.Constant;
import com.dao.util.ReplaceUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 系统动作分发器，分发到对应的实现类上
 */
@Slf4j
@Component
public class SystemActionDispatcher {


	@Autowired
	ApplicationContext context;

	private RMSLogService rmsLogService;

	@Autowired
	void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}

	@Autowired
	private CommonSiteMemoryManager commonSiteMemoryManager;

	public SystemAction getSystemActionByCode(String sysActionCode){

		//去掉前缀，获得 动作的类名
		String beanClassName = sysActionCode.replaceFirst(Constant.SYSTEM_ACTION_PREFIX, "");

		try {
			return (SystemAction)context.getBean(beanClassName);
		} catch (BeansException e){
			e.printStackTrace();
		}

		return null;
	}

	/**
	 * 系统动作 执行 分发
	 * @param siteId
	 * @param sysActionCode
	 * @param vehicleAction
	 */
	public void sysHandler(Integer siteId, String sysActionCode, VehicleAction vehicleAction){
		CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
		String key = Util.createSystemActionKey(siteId,vehicleAction);
		siteMemory.getSystemActionMap().put(key, vehicleAction);
		rmsLogService.debug(siteId,"收到动作[{}]",key);
//		SystemAction systemAction = getSystemActionByCode(sysActionCode);
//		if(systemAction!=null){
//			Thread thread = new Thread(){
//				@Override
//				public void run(){
//					systemAction.handler(siteId, vehicleAction);
//				}
//			};
//			thread.setName(sysActionCode+"-"+vehicleAction.getVehicleUniqueId());
//			thread.start();
//		}else{
//			//TODO warn 日志，systemAction没找到
//			rmsLogService.trace(siteId,"动作[{}]无法找到bean",sysActionCode);
//		}
	}

	/**
	 * build点动作
	 * @param orderNode
	 * @param vehicleAction
	 * @param commonSiteMemory
	 * @param pathActionTask
	 */
	public VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory,Map<String,Object> params, PathActionTask pathActionTask){
		SystemAction systemAction = getSystemActionByCode(vehicleAction.getActionType());
		//String uuid = UUID.randomUUID().toString().substring(0, 8);

		vehicleAction.setActionType(vehicleAction.getActionId() + "-"+ pathActionTask.getTaskId() + "-" + orderNode.getNodeId());
		rmsLogService.debug(pathActionTask.getSiteId(),"编入小车[{}]动作[{}],任务[{}]",pathActionTask.getVehicleUniqueId(),vehicleAction.getActionType(),pathActionTask.getTaskId());
		if(systemAction!=null){
			ExecuteParam executeParams = vehicleAction.getExecuteParams();
			boolean executeParam = Util.actionExecuteParam(executeParams, params, orderNode.getTaskId(), commonSiteMemory);
			if (!executeParam){
				return null;
			}
			//todo 实现build
			vehicleAction.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
			vehicleAction = systemAction.buildNodeAction(orderNode,vehicleAction,commonSiteMemory,pathActionTask);

		}
		return vehicleAction;
	}

	/**
	 * build线动作
	 * @param orderEdge
	 * @param vehicleAction
	 * @param commonSiteMemory
	 * @param pathActionTask
	 */
	public VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask){
		SystemAction systemAction = getSystemActionByCode(vehicleAction.getActionType());
		if(systemAction!=null){
			//todo 实现build
			vehicleAction.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
			vehicleAction = systemAction.buildEdgeAction(orderEdge, vehicleAction, commonSiteMemory, pathActionTask);
		}
		return vehicleAction;
	}

	public void sysEventHandler(Integer siteId,String sysActionCode,String json){
		SystemAction systemAction = getSystemActionByCode(sysActionCode);
		if(systemAction!=null){
			systemAction.eventHandler(siteId, json);
		}else{
			//TODO warn 日志，systemAction没找到
		}

	}

}
