package com.dao.sysaction.service;

import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.path.TaskStatus;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.memory.GlobalMemory;
import com.dao.sysaction.SystemAction;
import com.dao.sysaction.SystemActionDispatcher;
import com.dao.traffic.PathActionTask;
import com.dao.util.ReentrantLockUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class SystemActionService {

	private RMSLogService rmsLogService;

	@Autowired
	void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}

	@Autowired
	ApplicationContext context;
	
	@Autowired
	private CommonSiteMemoryManager commonSiteMemoryManager;

	@Autowired
	private SystemActionDispatcher systemActionDispatcher;

	@Autowired
	private CommonSiteMemoryService commonSiteMemoryService;

	/**
	 * 获取所有系统动作列表
	 * @return
	 */
	public List<SystemAction> findAllSystemAction(){
	 Map<String,SystemAction> stringSystemActionMap = context.getBeansOfType(SystemAction.class);
	 if(stringSystemActionMap!=null){
		return new ArrayList<>(stringSystemActionMap.values());
	 }
	 return null;
	}

	public void executeSystemAction(Integer siteId){
		if (commonSiteMemoryManager.isSystemLock()){
			try {
				CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
				List<String> keys = new ArrayList<>(commonSiteMemory.getSystemActionMap().keySet());
				for(String key : keys){
					if(commonSiteMemory.getSystemActionMap().get(key) != null){
						GlobalMemory.vertx.executeBlocking(f->executeAction(siteId,key),false);
					}
				}
			}catch (Exception exception){
				rmsLogService.error(siteId, "执行系统动作线程异常[{}]", Util.getExceptionInfo(exception));
			}
		}
	}

	public void executeAction(Integer siteId,String key){
		boolean flag = ReentrantLockUtil.tryLock(key);
		if(flag){
			try {
				CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
				VehicleAction vehicleAction = commonSiteMemory.getSystemActionMap().get(key);
				if(vehicleAction != null){
					if(vehicleAction.getStartTime() == 0){
						vehicleAction.setStartTime(System.currentTimeMillis());
					}
					if (vehicleAction.getVehicleUniqueId() != null){
						Map<String, PathActionTask> pathActionTaskMap = commonSiteMemory.getPathActionTaskMap();
						if (!CollectionUtils.isEmpty(pathActionTaskMap)){
							PathActionTask pathActionTask = pathActionTaskMap.get(vehicleAction.getVehicleUniqueId());
							//任务不存在了或者不是executing，删掉系统动作
							if (pathActionTask == null || (!TaskStatus.Executing.equals(pathActionTask.getTaskStatus()) && !TaskStatus.Pause.equals(pathActionTask.getTaskStatus()))){
								if(vehicleAction.getActionType().contains("Pause")){
									commonSiteMemoryService.deletePauseActionByVehicleUniqueId(vehicleAction.getVehicleUniqueId(), commonSiteMemory);
								}
								commonSiteMemory.getSystemActionMap().remove(key);
							}else {
//									rmsLogService.debug(siteId,"小车[{}]处理系统动作[{}]",vehicleAction.getVehicleUniqueId(),vehicleAction.getActionId());
								SystemAction systemAction = systemActionDispatcher.getSystemActionByCode(vehicleAction.getActionId());
								if(systemAction != null){
									systemAction.handler(siteId, vehicleAction);
								}else{
									rmsLogService.debug(siteId,"系统动作[{}]不存在",Util.GSON.toJson(vehicleAction));
								}
								try {
									if(ActionState.FINISHED.equals(vehicleAction.getActionState())){
										commonSiteMemory.getSystemActionMap().remove(key);
									}
								}catch (Exception e){
									rmsLogService.error(siteId,"动作完成清除内存异常:{}",Util.getExceptionInfo(e));
								}
							}
						}else {
							if(vehicleAction.getActionType().contains("Pause")){
								commonSiteMemoryService.deletePauseActionByVehicleUniqueId(vehicleAction.getVehicleUniqueId(),commonSiteMemory);
							}
							commonSiteMemory.getSystemActionMap().remove(key);
						}
					}else{
						SystemAction systemAction = systemActionDispatcher.getSystemActionByCode(vehicleAction.getActionId());
						systemAction.handler(siteId, vehicleAction);
						commonSiteMemory.getSystemActionMap().remove(key);
					}
				}
			}catch (Exception exception){
				rmsLogService.error(siteId, "处理系统动作异常[{}]", Util.getExceptionInfo(exception));
			}finally {
				ReentrantLockUtil.unLock(key);
			}
		}
	}
}
