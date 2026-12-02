package com.dao.sysaction.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.ActionParameter;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.sysaction.NotifyAction;
import com.dao.sysaction.SystemActionDispatcher;
import com.dao.sysaction.service.SystemActionService;
import com.dao.util.Constant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 系统动作
 */
@RestController
@Slf4j
@RequestMapping("/dao/system-action")
public class SystemActionController {

	private RMSLogService rmsLogService;

	@Autowired
	void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}


	@Autowired
	private CommonSiteMemoryManager commonSiteMemoryManager;

	@Autowired
	private SystemActionDispatcher systemActionDispatcher;

	@Autowired
	private SystemActionService systemActionService;


	/**
	 *  系统动作回调事件监听
	 * @param event
	 * @param eventPayloadJson
	 * @return
	 */
	@RequestMapping(value = "/event/{event}", method = RequestMethod.POST,  produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity event(@PathVariable String event, @RequestBody String eventPayloadJson) {
		systemActionDispatcher.sysEventHandler(SiteIdThreadLocalManager.getSiteId(), event, eventPayloadJson);
		return new ResponseEntity(HttpStatus.OK);
	}

	/**
	 * 查询系统动作列表
	 * @return
	 */
	@RequestMapping(value = "/list", method = RequestMethod.GET,  produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity listAll() {
		VehicleAction vehicleAction = new VehicleAction();
		vehicleAction.setActionId(Constant.SYSTEM_ACTION_PREFIX + NotifyAction.class.getSimpleName());
		List<ActionParameter> actionParameters = new ArrayList<>();
		ActionParameter actionParameter = new ActionParameter();
		actionParameter.setKey("1");
		actionParameters.add(actionParameter);
		ActionParameter actionParameter1 = new ActionParameter();
		actionParameter1.setKey("222");
		actionParameters.add(actionParameter1);
		ActionParameter actionParameter2 = new ActionParameter();
		actionParameter2.setKey("0");
		actionParameters.add(actionParameter2);
		ActionParameter actionParameter3 = new ActionParameter();
		actionParameter3.setKey("3");
		actionParameters.add(actionParameter3);
		ActionParameter actionParameter4 = new ActionParameter();
		actionParameter4.setKey("2");
		actionParameters.add(actionParameter4);
		ActionParameter actionParameter5 = new ActionParameter();
		actionParameter5.setKey("88");
		actionParameters.add(actionParameter5);
		vehicleAction.setActionParameters(actionParameters);
		systemActionDispatcher.sysHandler(1, Constant.SYSTEM_ACTION_PREFIX +NotifyAction.class.getSimpleName(),vehicleAction);
		return new ResponseEntity(systemActionService.findAllSystemAction(),HttpStatus.OK);
	}





}

