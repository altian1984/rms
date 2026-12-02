package com.dao.orderpool;



import com.dao.common.ResultCode;
import com.dao.common.Status;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.common.topic.WebHookTopic;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.*;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.station.StationProxy;
import com.dao.station.StationService;
import com.dao.station.StationTask;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskType;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.webhook.entity.WebHookMessage;
import com.dao.webhook.eventhanlder.RMSEventBus;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class AbstractTaskOrderHandler implements TaskOrderHandler {

	private RMSLogService rmsLogService;

	@Autowired
	private void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}

	@Autowired
	protected TaskOrderRepository taskOrderRepository;

	@Autowired
	protected TaskOrderDetailRepository taskOrderDetailRepository;

	@Autowired
	protected CommonSiteMemoryManager commonSiteMemoryManager;

	@Autowired
	protected FormTemplateService formTemplateService;

	@Autowired
	protected StationService stationService;

	@Autowired
	protected CustomTaskService customTaskService;

	@Autowired
	protected MatrixMapService matrixMapService;

	@Autowired
	protected RMSEventBus rmsEventBus;

	@Autowired
	protected TaskOrderHistoryRepository taskOrderHistoryRepository;

	@Autowired
	protected CommonSiteMemoryService commonSiteMemoryService;

	private static final String TASK_LOCKER_TASK = "TASK_ORDER_LOCKER";

	@Override
	public TaskOrder submit(TaskOrder taskOrder) {
		CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(taskOrder.getSiteId());
		String id = taskOrder.getId();
		if(StringUtils.isEmpty(id)){
			id = ObjectId.get().toString();
			taskOrder.setId(id);
		}
		//拆分订单
		//初始进入
		Integer siteId = commonSiteMemory.getSiteId();
		List<String> taskIds = new ArrayList<>();
		OrderDetailDTO orderDetailDTO = new OrderDetailDTO();
		orderDetailDTO.setTaskOrderId(taskOrder.getId());
		orderDetailDTO.setTaskOrderCode(taskOrder.getOrderCode());
		if(ParamType.GROUP.toString().equals(taskOrder.getSourceType()) || ParamType.GROUP.toString().equals(taskOrder.getTargetType())){
			//空跑等待
			if(ParamType.GROUP.toString().equals(taskOrder.getSourceType())){

			}
			//取完出来待命

		}else if(!ParamType.STATION.toString().equals(taskOrder.getSourceType()) && !ParamType.STATION.toString().equals(taskOrder.getTargetType())){
			//直接搬运
			//记录目标点
			createCustomTask(taskOrder,orderDetailDTO,siteId,taskIds);
		}else{
			//起点
			String stationCode = taskOrder.getSource();
			StationProxy stationProxy = stationService.getStationProxiesByStationCode(siteId,stationCode);
			String target = taskOrder.getTarget();
			String targetType = taskOrder.getTargetType();
			StationProxy targetStationProxy = stationService.getStationProxiesByStationCode(siteId,target);
			if(ParamType.STATION.toString().equals(taskOrder.getSourceType())){
				if(stationProxy != null){
					createOutStationTask(siteId,taskOrder,stationCode,orderDetailDTO,taskIds,target,targetType);
				}else if(!ParamType.STATION.toString().equals(taskOrder.getTargetType())){
					createCustomTask(taskOrder,orderDetailDTO,siteId,taskIds);
				}
			}

			if(ParamType.STATION.toString().equals(targetType)){
				if(targetStationProxy != null){
					createInStationTask(siteId,taskOrder,target,orderDetailDTO,taskIds);
				}else{
					boolean create = true;
					if(ParamType.STATION.toString().equals(taskOrder.getSourceType()) && stationProxy != null){
						create = false;
					}
					if(create){
						createCustomTask(taskOrder,orderDetailDTO,siteId,taskIds);
					}
				}
			}
		}
		taskOrder.setTaskIds(taskIds);
		taskOrder.setStatus(TaskStatus.New);
		taskOrderDetailRepository.save(orderDetailDTO);
		taskOrderRepository.save(taskOrder);
		commonSiteMemory.addOrderDetail(orderDetailDTO);
		commonSiteMemory.saveTaskOrder(taskOrder);
		sendOrderStatusChange(taskOrder,TaskStatus.New);
		return taskOrder;
	}

	@Override
	public boolean prepare(TaskOrder taskOrder) {
		Integer siteId = taskOrder.getSiteId();
		CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
		String taskOrderCode = taskOrder.getOrderCode();
		String loadCode = taskOrder.getLoadCode();
		String loadType = taskOrder.getLoadType();
		String loadId = Util.createId(siteId,loadType,loadCode);
		Load load = commonSiteMemory.getLoadById(loadId);
		boolean flag = false;
		if(load != null){
			flag = commonSiteMemoryService.canLockTaskOrderLoad(loadId,taskOrder.getId(),commonSiteMemory);
		}
		if(!flag){
			commonSiteMemoryService.unLockLoadByTaskOrderId(loadId,taskOrder.getId(),commonSiteMemory);
		}
		return flag;
	}

	@Override
	public void execute(TaskOrder taskOrder) {
		Integer siteId = taskOrder.getSiteId();

		try {
			CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
			Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
			if(layout == null){
				return;
			}
			//查看当前是否有正在执行的任务
			List<String> taskIds = taskOrder.getTaskIds();
			if(taskIds == null){
				taskIds = new ArrayList<>();
			}
			Integer currentStep = taskOrder.getCurrentStep();
			if(currentStep == null){
				currentStep = 0;
				taskOrder.setCurrentStep(currentStep);
			}
			String taskId = taskIds.get(currentStep);
			OrderDetailDTO orderDetailDTO = commonSiteMemory.getOrderDetailDTOMap().get(taskOrder.getId());
			buildStationTask(orderDetailDTO,taskOrder,taskId);
			buildCustomTask(orderDetailDTO,taskOrder,taskId);
		}catch (Exception e){
			rmsLogService.error(siteId,"执行订单[{}]异常[{}]!",taskOrder.getOrderCode(),Util.getExceptionInfo(e));
		}
	}

	@Override
	public void end(TaskOrder taskOrder) {
		Integer siteId = taskOrder.getSiteId();
		Integer step = taskOrder.getCurrentStep();
		List<String> taskIds = taskOrder.getTaskIds();
		if(CollectionUtils.isEmpty(taskIds)){
			return;
		}
		if(step != null && step>=taskIds.size()){
			CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
			taskOrder.setStatus(TaskStatus.Finished);
			saveTaskOrderHistory(taskOrder);
			deleteTaskOrder(taskOrder);
			taskOrderDetailRepository.deleteById(taskOrder.getId());
			commonSiteMemory.removeExecuteTaskOrder(taskOrder.getId());
			commonSiteMemory.removeOrderDetail(taskOrder.getId());
			commonSiteMemoryService.unLockLoadByTaskOrderId(null,taskOrder.getId(),commonSiteMemory);
			if(ParamType.STATION.toString().equals(taskOrder.getTargetType())){
				commonSiteMemory.unlockStation(taskOrder.getTarget(),taskOrder.getId());
				commonSiteMemory.unlockStationWaitOrder(taskOrder.getTarget(),taskOrder.getId());
			}
			sendOrderStatusChange(taskOrder,TaskStatus.Finished);
		}
	}

	@Override
	public void cancel(TaskOrder taskOrder) {

	}

	@Override
	public void transferToExecute(TaskOrder taskOrder) {
		sendOrderStatusChange(taskOrder,TaskStatus.Executing);
	}

	@Override
	public TaskStatus init(TaskOrder taskOrder) {
		return TaskStatus.Prepare;
	}


	/**
	 * 订单排序
	 * @param siteId
	 * @param taskOrders
	 * @return
	 */
	@Override
	public List<TaskOrder> sortTaskOrder(Integer siteId,List<TaskOrder> taskOrders){
		Long time = System.currentTimeMillis();
		computeTaskOrderScore(siteId, taskOrders, time);
		taskOrders = taskOrders.stream().sorted((t1,t2)->{
			//查看订单号
			//订单号相同查看批次号,批次号相同查看批次内部排序，批次内部排序相同查看截止日期，截止日期相同查看分数
			//订单号不同查看优先级，优先级相同查看截止日期，截止日期相同查看分数
			String order1 = t1.getOrderCode();
			String order2 = t2.getOrderCode();
			Long number1 = t1.getBatchNumber();
			Long number2 = t2.getBatchNumber();
			Long endTime1 = t1.getOrderEndTime();
			Long endTime2 = t2.getOrderEndTime();
			if(order1.equals(order2)){
				if(number1 != null && number2 != null){
					if(number1.equals(number2)){
						Long sortNumber1 = t1.getBatchSortNumber();
						Long sortNumber2 = t2.getBatchSortNumber();
						if(sortNumber1 != null){
							if(sortNumber2 != null){
								if(sortNumber1.equals(sortNumber2)){
									return getEndTimeSort(endTime1,endTime2,t1.getScore(),t2.getScore());
								}else{
									return (int) (sortNumber1-sortNumber2);
								}
							}else{
								return 1;
							}
						}else{
							if(sortNumber2 != null){
								return -1;
							}else{
								//看下站点顺序
								Integer arrivalSequence1 = t1.getArrivalSequence();
								Integer arrivalSequence2 = t2.getArrivalSequence();
								if(arrivalSequence1 != null){
									if(arrivalSequence2 != null){
										if(arrivalSequence1.equals(arrivalSequence2)){
											return getEndTimeSort(endTime1,endTime2,t1.getScore(),t2.getScore());
										}else{
											return arrivalSequence1-arrivalSequence2;
										}
									}else{
										return 1;
									}
								}else{
									if(arrivalSequence2 != null){
										return -1;
									}else{
										return getEndTimeSort(endTime1,endTime2,t1.getScore(),t2.getScore());
									}
								}
							}
						}
					}else {
						//看优先级
						return sortPriority(endTime1,endTime2,t1,t2);
					}
				}else if(number1 == null && number2 != null){
					return -1;
				}else{
					return sortPriority(endTime1,endTime2,t1,t2);
				}
			}else{
				return sortPriority(endTime1,endTime2,t1,t2);
			}
		}).collect(Collectors.toList());
		return taskOrders;
	}

	@Override
	public void doPrepareLoop(Integer siteId,CommonSiteMemory commonSiteMemory,List<TaskOrder> taskOrderList){
		Iterator<TaskOrder> taskOrderIterator = taskOrderList.iterator();

		List<String> prepareTaskOrder = new ArrayList<>();
		while (taskOrderIterator.hasNext()) {
			TaskOrder taskOrder = taskOrderIterator.next();
			try {
				if (skipTaskOrder(taskOrder)) {
					continue;
				}

				//订单是否是去站点
				//不是则严格顺序，前一个订单做完才做第二个
				//
				//是去站点则查看是否有排队区
				// 没有则严格顺序执行，有则查看订单是否需要按照某个排序顺序执行，
				// 不是则可以直接去站点，是则查看有没有超过排队区数量+1的订单在执行，没有则去进站口，有则继续等待

				//当前准备阶段判断是否已经有相同的最优订单需要执行
				if (prepareTaskOrder.contains(taskOrder.getOrderCode())) {
					taskOrder.setPrepareFailedKey("当前订单不是第一优先执行!");
					continue;
				}

				prepareTaskOrder.add(taskOrder.getOrderCode());

				//todo 可能出现需要强资源之类的操作或者其他操作
				//目前是载具订单池，需要先抢个载具
				boolean flag = prepare(taskOrder);
				if(flag){
					taskOrderIterator.remove();
					commonSiteMemory.removeTaskOrder(taskOrder.getId());
					taskOrder.setStatus(TaskStatus.Executing);
					commonSiteMemory.saveExecuteTaskOrder(taskOrder);
					taskOrderRepository.save(taskOrder);
					transferToExecute(taskOrder);
					taskOrderExecute(siteId,taskOrder,commonSiteMemory);
				}
			} catch (Exception e) {
				rmsLogService.error(siteId,"订单[{}]处理出现异常:{}",taskOrder.getOrderCode(),Util.getExceptionInfo(e));
			}
		}
	}

	@Override
	public void doExecuteLoop(Integer siteId, CommonSiteMemory commonSiteMemory, List<TaskOrder> taskOrders) {
		for (TaskOrder taskOrder : taskOrders) {
			taskOrderExecute(siteId, taskOrder, commonSiteMemory);
		}
	}

	@Override
	public List<TaskOrder> checkTaskOrder(CommonSiteMemory commonSiteMemory, LoadOrderDTO loadOrderDTO, List<LoadOrderDTO> loadOrderDTOS) {
		boolean flag = true;
		Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
		List<Object> loads = loadOrderDTO.getOrderLoads();
		List<TaskOrder> taskOrders = new ArrayList<>();
		List<Object> orderDTOS = new ArrayList<>();
		for (Object o : loads){
			OrderDTO orderDTO = Util.GSON.fromJson(Util.GSON.toJson(o),OrderDTO.class);
			if(!CollectionUtils.isEmpty(orderDTO.getLoads())){
				for (OrderLoad load : orderDTO.getLoads()){
					if(StringUtils.isEmpty(load.getLoadType())){
						loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERNOLOADTYPE);
						loadOrderDTOS.add(loadOrderDTO);
						flag = false;
					}
				}
			}
			if(StringUtils.isEmpty(orderDTO.getTarget().getLocationType())){
				loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERNOTARGETTYPE);
				loadOrderDTOS.add(loadOrderDTO);
				flag = false;
			}
			if(StringUtils.isEmpty(orderDTO.getTarget().getLocationCode())){
				loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERNOTARGET);
				loadOrderDTOS.add(loadOrderDTO);
				flag = false;
			}

			String targetCode = orderDTO.getTarget().getLocationCode();
			String targetType = orderDTO.getTarget().getLocationType();
			if(ParamType.STATION.toString().equals(targetType)){
				//找下站点是否存在，站点状态是否开启
				Station station = MatrixMapUtil.getStationByStationCode(layout,targetCode);
				if(station == null || !Status.START.equals(station.getStationStatus())){
					loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERSTATIONNOTEXIST,targetCode);
					loadOrderDTOS.add(loadOrderDTO);
					flag = false;
				}
			}else if(ParamType.CELL.toString().equals(targetType)){
				if(layout.getSysCellMap().get(targetCode) == null){
					loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERCELLNOTEXIST,targetCode);
					loadOrderDTOS.add(loadOrderDTO);
					flag = false;
				}
			}else if(ParamType.STORE.toString().equals(targetType)){
				Storage storage = commonSiteMemory.getStorageById(targetCode);
				if(storage == null){
					loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERSTORAGENOTEXIST,targetCode);
					loadOrderDTOS.add(loadOrderDTO);
					flag = false;
				}
			}else if(ParamType.CONTAINER.toString().equals(targetType)){
				String storageId = Util.createId(commonSiteMemory.getSiteId(), ParamType.CONTAINER.toString(), targetCode);
				Storage storage = commonSiteMemory.getStorageById(storageId);
				if(storage == null){
					loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERSTORAGENOTEXIST,targetCode);
					loadOrderDTOS.add(loadOrderDTO);
					flag = false;
				}
				orderDTO.getTarget().setLocationCode(storageId);
				orderDTO.getTarget().setLocationType(ParamType.STORE.toString());
			}else if(ParamType.GROUP.toString().equals(targetType)){
				ResourceGroup resourceGroup = commonSiteMemory.getCustomGroup(targetCode);
				if(resourceGroup == null){
					loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERGROUPNOTEXIST,targetCode);
					loadOrderDTOS.add(loadOrderDTO);
					flag = false;
				}else{
					if(!ParamType.STORE.toString().equals(resourceGroup.getGroupType()) && !ParamType.CELL.toString().equals(resourceGroup.getGroupType())){
						loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERGROUPNOTSUPPORT,targetCode,resourceGroup.getGroupType());
						loadOrderDTOS.add(loadOrderDTO);
						flag = false;
					}
				}
			}
			if(flag){
				if(!CollectionUtils.isEmpty(orderDTO.getLoads())){

					Location location = orderDTO.getTarget();
					if(ParamType.STATION.toString().equals(location.getLocationType())){
						for(OrderLoad orderLoad : orderDTO.getLoads()){
							Integer angle = convertLoadAngle(commonSiteMemory.getSiteId(),orderLoad.getLoadAngle(),location.getLocationCode());
							orderLoad.setLoadAngle(angle);
						}
					}

					for (OrderLoad load : orderDTO.getLoads()){
						TaskOrder taskOrder = new TaskOrder();
						taskOrder.setSiteId(commonSiteMemory.getSiteId());
						taskOrder.setId(ObjectId.get().toString());
						load.setOrderId(taskOrder.getId());
						taskOrder.setOrderCode(loadOrderDTO.getCustomOrderCode());
						taskOrder.setLoadCode(load.getLoadCode());
						taskOrder.setLoadAngle(load.getLoadAngle());
						taskOrder.setLoadType(load.getLoadType());
						taskOrder.setTarget(orderDTO.getTarget().getLocationCode());
						taskOrder.setTargetType(orderDTO.getTarget().getLocationType());
						if(orderDTO.getSource() != null){
							taskOrder.setSource(orderDTO.getSource().getLocationCode());
							taskOrder.setSourceType(orderDTO.getSource().getLocationType());
						}
						//搬运自定义任务
						taskOrder.setCustomTaskCode(loadOrderDTO.getCustomTaskCode());
						taskOrder.setBatchNumber(loadOrderDTO.getBatchNumber());
						taskOrder.setBatchSortNumber(loadOrderDTO.getBatchSortNumber());
						if (orderDTO.getTargetArrivalSequence() != null){
							taskOrder.setArrivalSequence(orderDTO.getTargetArrivalSequence().intValue());
						}
						taskOrder.setRelationBatchNumber(loadOrderDTO.getDepBatchNumber());
						taskOrder.setOrderEndTime(loadOrderDTO.getCutOffTime());
						taskOrder.setOrderItem("NORMAL");
						if (loadOrderDTO.getMode() != null) {
							taskOrder.setOrderItem(loadOrderDTO.getMode());
						}
						taskOrder.setStatus(TaskStatus.New);
						if(loadOrderDTO.getPriority() != null){
							taskOrder.setPriority(loadOrderDTO.getPriority());
						}else{
							taskOrder.setPriority(5);
						}
						taskOrder.setAppointVehicle(loadOrderDTO.getAppointVehicle());
						taskOrder.setRequestParams(loadOrderDTO.getRequestParam());
						taskOrders.add(taskOrder);

					}
				}else{

					TaskOrder taskOrder = new TaskOrder();
					taskOrder.setSiteId(commonSiteMemory.getSiteId());
					taskOrder.setId(ObjectId.get().toString());
					taskOrder.setOrderCode(loadOrderDTO.getCustomOrderCode());
					taskOrder.setTarget(orderDTO.getTarget().getLocationCode());
					taskOrder.setTargetType(orderDTO.getTarget().getLocationType());
					if(orderDTO.getSource() != null){
						taskOrder.setSource(orderDTO.getSource().getLocationCode());
						taskOrder.setSourceType(orderDTO.getSource().getLocationType());
					}
					//搬运自定义任务
					taskOrder.setCustomTaskCode(loadOrderDTO.getCustomTaskCode());
					taskOrder.setBatchNumber(loadOrderDTO.getBatchNumber());
					taskOrder.setBatchSortNumber(loadOrderDTO.getBatchSortNumber());
					if (orderDTO.getTargetArrivalSequence() != null){
						taskOrder.setArrivalSequence(orderDTO.getTargetArrivalSequence().intValue());
					}
					taskOrder.setRelationBatchNumber(loadOrderDTO.getDepBatchNumber());
					taskOrder.setOrderEndTime(loadOrderDTO.getCutOffTime());
					taskOrder.setOrderItem("NORMAL");
					if (loadOrderDTO.getMode() != null) {
						taskOrder.setOrderItem(loadOrderDTO.getMode());
					}
					taskOrder.setStatus(TaskStatus.New);
					if(loadOrderDTO.getPriority() != null){
						taskOrder.setPriority(loadOrderDTO.getPriority());
					}else{
						taskOrder.setPriority(5);
					}
					taskOrder.setAppointVehicle(loadOrderDTO.getAppointVehicle());
					taskOrder.setRequestParams(loadOrderDTO.getRequestParam());
					taskOrders.add(taskOrder);
					OrderLoad load = new OrderLoad();
					load.setOrderId(taskOrder.getId());
					orderDTO.setLoads(Arrays.asList(load));
				}
				orderDTOS.add(orderDTO);
			}
		}
		if(CollectionUtils.isEmpty(loadOrderDTOS)){
			loadOrderDTO.setOrderLoads(orderDTOS);
		}
		return taskOrders;
	}

	protected Integer convertLoadAngle(Integer siteId,Integer needAngle,String stationCode){
		Integer angle = null;
		Integer stationAngle = null;
		if(stationCode != null){
			Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
			Station station = MatrixMapUtil.getStationByStationCode(layout,stationCode);
			if(station != null){
				stationAngle = station.getAngle();
			}
		}
		if(needAngle != null){
			if(stationAngle != null){
				angle = stationAngle - needAngle;
				if(angle < 0){
					angle = 360 - angle;
				}
			}else{
				angle = needAngle;
			}
		}
		return angle;
	}

	/**
	 * 载具订单池
	 * @param siteId
	 */
	public void taskOrderExecute(Integer siteId,TaskOrder taskOrder,CommonSiteMemory commonSiteMemory){
		if (taskOrder == null) {
			return;
		}
		boolean flag = false;
		if(TaskStatus.Cancelling.equals(taskOrder.getStatus())
				|| TaskStatus.Cancelled.equals(taskOrder.getStatus())
				|| TaskStatus.Finished.equals(taskOrder.getStatus())){
			//当前订单可能被取消或完成了，直接跳过
			//todo 订单被取消尝试取消订单关联的任务
			flag = true;
		}
		if(commonSiteMemory.getCancelTaskOrderMap().containsKey(taskOrder.getId())){
			flag = true;
		}
		//todo 订单到达截止日期
		if(!CollectionUtils.isEmpty(taskOrder.getTaskIds())){
			Integer step = taskOrder.getCurrentStep();
			if(step == null){
				step = 0;
			}
			if(step < taskOrder.getTaskIds().size()){
				String taskId = taskOrder.getTaskIds().get(step);
				StationTask stationTask = commonSiteMemory.getStationTaskMap().get(taskId);
				if(stationTask != null){
					Station station = stationService.getStationByCode(commonSiteMemory.getSiteId(),stationTask.getStationCode());
					if(station != null && Status.STOP.equals(station.getStationStatus())){
						//检测站点任务是否被取消
						if(TaskStatus.Cancelling.equals(stationTask.getStatus()) || TaskStatus.Cancelled.equals(stationTask.getStatus())){
							commonSiteMemory.getCancelTaskOrderMap().putIfAbsent(taskOrder.getId(),taskOrder.getId());
							flag = true;
						}
					}
				}
			}
		}
		Integer step = taskOrder.getCurrentStep();
		List<String> taskIds = taskOrder.getTaskIds();
		if(taskIds != null && step != null && step >= taskIds.size()){
			flag = true;
		}
		if (!taskOrder.isExecute()){
			flag = true;
		}
		if(flag){
			GlobalMemory.vertx.executeBlocking(f->executeOrder(taskOrder.getId(),commonSiteMemory),false);
		}
	}

	public void executeOrder(String taskOrderCode,CommonSiteMemory commonSiteMemory){
		Integer siteId = commonSiteMemory.getSiteId();
		long timeCost = System.currentTimeMillis();
		TaskOrder taskOrder = null;
		boolean lockSuccess = ReentrantLockUtil.tryLock(TASK_LOCKER_TASK + taskOrderCode);
		if(lockSuccess){
			try {

				taskOrder = commonSiteMemory.getExecuteTaskOrder(taskOrderCode);
				if (taskOrder == null) {
					rmsLogService.debug(siteId, "载具订单[{}]已经不在执行队列", taskOrderCode);
					return;
				}

				if (skipTaskOrder(taskOrder)) {
					return;
				}
				end(taskOrder);
				taskOrder = commonSiteMemory.getExecuteTaskOrder(taskOrderCode);
				if(taskOrder == null){
					return;
				}
				if (taskOrder.isExecute()){
					return;
				}
				if(taskOrder.getStatus() == null || TaskStatus.New.equals(taskOrder.getStatus()) || TaskStatus.Executing.equals(taskOrder.getStatus())){
					execute(taskOrder);
				}
				taskOrderRepository.save(taskOrder);
				//rmsLogService.trace(vehicleTask.getSiteId(), "Execute开始执行任务[{}]", vehicleTask.getTaskId());
			} catch (RMSException rmsException) {

				rmsLogService.error(siteId, "执行任务[{}]阶段,执行失败[{}]", taskOrderCode, rmsException.getMessage());
			} finally {

				ReentrantLockUtil.unLock(TASK_LOCKER_TASK + taskOrderCode);
				long executeTime = System.currentTimeMillis() - timeCost;
				if(executeTime > 500){
					rmsLogService.trace(siteId, "Execute完成执行任务[{}],花费时间[{}]ms", taskOrderCode, System.currentTimeMillis() - timeCost);
				}
			}
		}
	}

	//是否跳过当前订单
	public boolean skipTaskOrder(TaskOrder taskOrder){
		if(taskOrder != null){
			if(TaskStatus.Cancelling.equals(taskOrder.getStatus())
					|| TaskStatus.Cancelled.equals(taskOrder.getStatus())
					|| TaskStatus.Finished.equals(taskOrder.getStatus())){
				//当前订单可能被取消或完成了，直接跳过
				//todo 订单被取消尝试取消订单关联的任务
				if(TaskStatus.Cancelling.equals(taskOrder.getStatus())){
					cancel(taskOrder);
				}
				return true;
			}
			CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(taskOrder.getSiteId());
			if(commonSiteMemory.getCancelTaskOrderMap().containsKey(taskOrder.getId())){
				cancel(taskOrder);
				return true;
			}
			//todo 订单到达截止日期
			if(!CollectionUtils.isEmpty(taskOrder.getTaskIds())){
				Integer step = taskOrder.getCurrentStep();
				if(step == null){
					step = 0;
				}
				if(step < taskOrder.getTaskIds().size()){
					String taskId = taskOrder.getTaskIds().get(step);
					StationTask stationTask = commonSiteMemory.getStationTaskMap().get(taskId);
					if(stationTask != null){
						Station station = stationService.getStationByCode(commonSiteMemory.getSiteId(),stationTask.getStationCode());
						if(station != null && Status.STOP.equals(station.getStationStatus())){
							//检测站点任务是否被取消
							if(TaskStatus.Cancelling.equals(stationTask.getStatus()) || TaskStatus.Cancelled.equals(stationTask.getStatus())){
								commonSiteMemory.getCancelTaskOrderMap().putIfAbsent(taskOrder.getId(),taskOrder.getId());
								return true;
							}
						}
					}
				}
			}
		}
		return false;
	}

	private int sortPriority(Long endTime1,Long endTime2,TaskOrder t1,TaskOrder t2){
		Integer priority1 = t1.getPriority();
		Integer priority2 = t2.getPriority();
		if(priority1 == null){
			priority1 = 5;
		}
		if(priority2 == null){
			priority2 = 5;
		}
		if(priority1.equals(priority2)){
			return getEndTimeSort(endTime1,endTime2,t1.getScore(),t2.getScore());
		}else{
			return priority2-priority1;
		}
	}

	/**
	 * 计算订单的分数
	 * @param siteId
	 * @param taskOrders
	 * @param currentMillis
	 */
	private void computeTaskOrderScore(Integer siteId,List<TaskOrder> taskOrders, Long currentMillis) {
		//wcsLogService.debug(vehicleTask.getSiteId(), "任务[{}]pod[{}]vehicle[{}]跳过并计算笛卡尔积!", vehicleTask.getTaskId(), podId, vehicleCode);
		Integer taskOrderPriorityCoefficient = formTemplateService.getParamValue(siteId, "All", "task_order_priority_coefficient", 1000000000);
		Integer taskOrderCreateTimeCoefficient = formTemplateService.getParamValue(siteId, "All", "task_order_create_time_coefficient", 1);
		Integer taskOrderEndTimeCoefficient = formTemplateService.getParamValue(siteId, "All", "task_order_End_time_coefficient", 1);

//        Integer taskOrderPriorityCoefficient = 1000000000;
//        Integer taskOrderCreateTimeCoefficient = 1;
//        Integer taskOrderEndTimeCoefficient = 1;

		for(TaskOrder taskOrder:taskOrders){
			BigDecimal score = new BigDecimal(taskOrderPriorityCoefficient).multiply(new BigDecimal(taskOrder.getPriority()))
					.add(new BigDecimal(taskOrderCreateTimeCoefficient).multiply(new BigDecimal(currentMillis - taskOrder.getCreateTime())));
			if(taskOrder.getOrderEndTime() != null){
				score = score.subtract(new BigDecimal(taskOrderEndTimeCoefficient).multiply(new BigDecimal(taskOrder.getOrderEndTime())));
			}
			taskOrder.setScore(score.longValue());
		}
	}

	private int getEndTimeSort(Long endTime1,Long endTime2,Long score1,Long score2){
		if(endTime1 != null){
			if(endTime2 != null){
				if(endTime1.equals(endTime2)){
					return getScoreSort(score1,score2);
				}else if(endTime1 < endTime2){
					return -1;
				}else{
					return 1;
				}
			}else{
				return 1;
			}
		}else{
			if(endTime2 != null){
				return -1;
			}else{
				return getScoreSort(score1,score2);
			}
		}
	}

	private int getScoreSort(Long score1,Long score2){
		long value = score2-score1;
		if(value > 0){
			return 1;
		}else if(value < 0){
			return -1;
		}else{
			return 0;
		}
	}

	/**
	 * 创建入库站点任务
	 * @param siteId
	 * @param taskOrder
	 * @param stationCode
	 * @param orderDetailDTO
	 * @param taskIds
	 */
	public void createInStationTask(Integer siteId,TaskOrder taskOrder,String stationCode,OrderDetailDTO orderDetailDTO,List<String> taskIds){
		String stationTaskId = ObjectId.get().toString();
		StationTask stationTask = new StationTask();
		stationTask.setId(stationTaskId);
		stationTask.setStationCode(stationCode);
		stationTask.setOrderId(taskOrder.getId());
		stationTask.setLoadCode(taskOrder.getLoadCode());
		stationTask.setLoadType(taskOrder.getLoadType());
		stationTask.setLoadAngle(taskOrder.getLoadAngle());
		stationTask.setPriority(taskOrder.getPriority());
		if(taskOrder.getSource() != null){
			stationTask.setSourceCode(Arrays.asList(taskOrder.getSource()));
			stationTask.setSourceType(taskOrder.getSourceType());
		}
		stationTask.setSiteId(siteId);
		Map<String,StationTask> stationTaskMap = orderDetailDTO.getStationTaskMap();
		if(stationTaskMap == null){
			stationTaskMap = new HashMap<>();
		}
		stationTaskMap.put(stationTaskId,stationTask);
		orderDetailDTO.setStationTaskMap(stationTaskMap);

		taskIds.add(stationTaskId);
	}

	/**
	 * 创建出库站点任务
	 * @param siteId
	 * @param taskOrder
	 * @param stationCode
	 * @param orderDetailDTO
	 * @param taskIds
	 */
	public void createOutStationTask(Integer siteId,TaskOrder taskOrder,String stationCode,OrderDetailDTO orderDetailDTO,List<String> taskIds,String target,String targetType){
		String stationTaskId = ObjectId.get().toString();
		StationTask stationTask = new StationTask();
		stationTask.setId(stationTaskId);
		stationTask.setSiteId(siteId);
		stationTask.setOrderId(taskOrder.getId());
		stationTask.setStationCode(stationCode);
		stationTask.setLoadCode(taskOrder.getLoadCode());
		stationTask.setLoadType(taskOrder.getLoadType());
		stationTask.setLoadAngle(taskOrder.getLoadAngle());
		stationTask.setSourceFromLoad(false);
		stationTask.setPriority(taskOrder.getPriority());
		if(taskOrder.getSource() != null){
			stationTask.setSourceCode(Arrays.asList(taskOrder.getSource()));
			stationTask.setSourceType(taskOrder.getSourceType());
		}
		stationTask.setTargetCode(Arrays.asList(target));
		stationTask.setTargetType(targetType);

		Map<String,StationTask> stationTaskMap = orderDetailDTO.getStationTaskMap();
		if(stationTaskMap == null){
			stationTaskMap = new HashMap<>();
		}
		stationTaskMap.put(stationTaskId,stationTask);
		orderDetailDTO.setStationTaskMap(stationTaskMap);

		taskIds.add(stationTaskId);
	}

	/**
	 * 创建任务
	 * @param taskOrder
	 * @param siteId
	 * @param taskIds
	 */
	public void createCustomTask(TaskOrder taskOrder,OrderDetailDTO orderDetailDTO,Integer siteId,List<String> taskIds){
		boolean createTask = true;
		AppointResource appointResource = null;
		if(ParamType.STATION.toString().equals(taskOrder.getTargetType())){
			String stationCode = taskOrder.getTarget();
			StationProxy stationProxy = stationService.getStationProxiesByStationCode(siteId,stationCode);
			if(stationProxy != null){
				createTask = false;
			}else{
				appointResource = new AppointResource();
				appointResource.setType(ParamType.STATION.toString());
				appointResource.setCode(Arrays.asList(stationCode));
			}
		}else{
			appointResource = new AppointResource();
			appointResource.setType(taskOrder.getTargetType());
			appointResource.setCode(Arrays.asList(taskOrder.getTarget()));
		}
		if(createTask){
			String taskId = ObjectId.get().toString();
			Map<String,AppointResource> customTaskMap = orderDetailDTO.getCustomTaskMap();
			if(customTaskMap == null){
				customTaskMap = new HashMap<>();
			}
			customTaskMap.put(taskId,appointResource);
			orderDetailDTO.setCustomTaskMap(customTaskMap);
			taskIds.add(taskId);
		}
	}


	/**
	 * 执行自定义任务
	 */
	protected void buildCustomTask(OrderDetailDTO orderDetailDTO,TaskOrder taskOrder,String taskId){
		if(orderDetailDTO != null){
			Map<String,AppointResource> resourceMap = orderDetailDTO.getCustomTaskMap();
			Integer siteId = taskOrder.getSiteId();
			if(resourceMap != null){
				AppointResource appointResource = resourceMap.get(taskId);
				if(appointResource != null){
					String customCode = taskOrder.getCustomTaskCode();
					if(customCode == null){
						if(appointResource.getParamType() != null){
							customCode = appointResource.getParamType();
						}
					}
					if(customCode == null){
						customCode = VehicleTaskType.CARRY_LOAD.toString();
					}

					Map<String,Object> param = new HashMap<>();
					CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId,customCode);
					if(taskOrder.getLoadCode() != null){
						if(customTask.getCustomActions() != null){
							for(CustomAction customAction : customTask.getCustomActions().values()){
								ReplaceUtil.buildTaskLoadParams(customAction,taskOrder.getLoadCode(),taskOrder.getLoadType(),param,null,siteId);
								ReplaceUtil.buildLoadAngle(customAction,taskOrder.getLoadAngle(),param);
							}
						}
						if(!CollectionUtils.isEmpty(customTask.getCustomPreActions())){
							for(CustomAction customAction : customTask.getCustomPreActions().values()){
								ReplaceUtil.buildTaskLoadParams(customAction,taskOrder.getLoadCode(),taskOrder.getLoadType(),param,null,siteId);
								ReplaceUtil.buildLoadAngle(customAction,taskOrder.getLoadAngle(),param);
							}
						}
						if(CollectionUtils.isEmpty(param)){
							//todo 当前自定义任务未能使用参数，自定义任务配置有问题!
							return;
						}
					}else if(taskOrder.getSource() != null && taskOrder.getSourceType() != null){
						String sourceType = taskOrder.getSourceType();
						String sourceCode = taskOrder.getSource();
						if(!CollectionUtils.isEmpty(customTask.getCustomActions())){
							boolean build = false;
							for(int i = 0;i < customTask.getCodes().size();i++){
								String actionCode = customTask.getCodes().get(i);
								CustomAction customAction = customTask.getCustomActions().get(actionCode);
								if(customAction == null){
									continue;
								}
								build = ReplaceUtil.buildTaskResourceParams(customAction,Arrays.asList(sourceCode), sourceType,param,null,siteId,build,true);
								ReplaceUtil.buildLoadAngle(customAction,taskOrder.getLoadAngle(),param);
								if(build){
									break;
								}
							}
							if(!build){
								//todo 当前自定义任务未能使用参数，自定义任务配置有问题!
								return;
							}
						}
					}
					if(!CollectionUtils.isEmpty(customTask.getCustomActions())){
						boolean build = false;
						for(int i = customTask.getCodes().size()-1; i >= 0;i--){
							String actionCode = customTask.getCodes().get(i);
							CustomAction customAction = customTask.getCustomActions().get(actionCode);
							if(customAction != null){
								build = ReplaceUtil.buildTaskResourceParams(customAction,appointResource.getCode(),appointResource.getType(),param,null,siteId,build,false);
								ReplaceUtil.buildLoadAngle(customAction,taskOrder.getLoadAngle(),param);
								if(build){
									break;
								}
							}
						}
						if(!build){
							//todo 当前自定义任务未能使用参数，自定义任务配置有问题!
							return;
						}
					}
					if(orderDetailDTO.getVehicleUniqueId() != null){
						AppointResource vehicleResource = customTask.getCustomStart().getVehicle();
						String paramType = vehicleResource.getParamType();
						CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
						VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(orderDetailDTO.getVehicleUniqueId());
						if(vehicleInfo != null){
							if(paramType == null || paramType.startsWith("@") || vehicleInfo.getVehicleType().equals(paramType)){
								for(String code : appointResource.getCode()){
									if(code.startsWith("@")){
										if(paramType == null){
											param.put(code.substring(1),vehicleInfo.getId());
										}else{
											param.put(code.substring(1),vehicleInfo.getVehicleCode());
											if(paramType.startsWith("@")){
												param.put(paramType.substring(1),vehicleInfo.getVehicleType());
											}
										}
										break;
									}
								}
							}
						}
					}
					CustomTaskDTO customTaskDTO = new CustomTaskDTO();
					customTaskDTO.setParams(param);
					customTaskDTO.setOrderId(taskOrder.getId());
					customTaskDTO.setSiteId(siteId);
					customTaskDTO.setCode(customCode);
					customTaskDTO.setTaskId(taskId);
					customTaskDTO.setPriority(taskOrder.getPriority());
					customTaskDTO.setCustomOrderCode(taskOrder.getOrderCode());
					VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
					if(vehicleTask != null){
						taskOrder.setExecute(true);
						taskOrder.setStatus(TaskStatus.Executing);
						taskOrderRepository.save(taskOrder);
					}
				}
			}
		}

	}

	/**
	 * build站点任务
	 * @param taskId
	 */
	protected void buildStationTask(OrderDetailDTO orderDetailDTO,TaskOrder taskOrder,String taskId){
		if(orderDetailDTO != null){
			Map<String,StationTask> stationTaskMap = orderDetailDTO.getStationTaskMap();
			if(stationTaskMap != null){
				StationTask stationTask = stationTaskMap.get(taskId);
				if(stationTask != null){
					StationTask executeStationTask = stationService.buildLoadStationTask(taskOrder.getSiteId(),stationTask);
					if(!CollectionUtils.isEmpty(executeStationTask.getParams())){
						executeStationTask.setCustomOrderCode(taskOrder.getOrderCode());
						executeStationTask.setPriority(taskOrder.getPriority());
						executeStationTask = stationService.saveStationTask(executeStationTask);
						if(executeStationTask != null){
							taskOrder.setExecute(true);
							taskOrder.setStatus(TaskStatus.Executing);
							taskOrderRepository.save(taskOrder);
						}
					}else{
						stationTask.setBuildFlag(false);
					}
				}
			}
		}

	}

	/**
	 * 推送任务状态改变
	 *
	 * @param taskOrder
	 */
	public void sendOrderStatusChange(TaskOrder taskOrder, TaskStatus taskStatus) {
		Integer siteId = null;
		String orderId = null;
		String orderCode = null;
		try {
			if (taskOrder == null) {
				rmsLogService.error(siteId, "taskOrder均为空,taskStatus{}", taskStatus);
				return;
			}
			siteId = taskOrder.getSiteId();
			orderId = taskOrder.getId();
			orderCode = taskOrder.getOrderCode();


			OrderStatusChangeDTO taskStatusChangeDTO = new OrderStatusChangeDTO();
			taskStatusChangeDTO.setSiteId(siteId);
			taskStatusChangeDTO.setOrderId(orderId);
			taskStatusChangeDTO.setCustomOrderCode(orderCode);
			taskStatusChangeDTO.setOrderStatus(taskStatus.toString());
			taskStatusChangeDTO.setLoadCode(taskOrder.getLoadCode());
			if(ParamType.STATION.toString().equals(taskOrder.getTargetType())){
				taskStatusChangeDTO.setStationCode(taskOrder.getTarget());
			}

			String message = Util.GSON.toJson(taskStatusChangeDTO);
			rmsLogService.debug(siteId, "发送了订单状态改变通知{}", message);

			//发送webHook
			rmsEventBus.pubEvent(siteId, WebHookTopic.PLATFORM_ORDER_STATUS_CHANGE.toString(), new WebHookMessage(taskStatusChangeDTO),
					null, null, null, null);
		} catch (Exception e) {
			rmsLogService.warn(siteId, "订单状态消息推送发生异常,orderCode:{},异常信息:{}", orderCode, Util.getExceptionInfo(e));
		}
	}

	public void saveTaskOrderHistory(TaskOrder taskOrder){
		if(taskOrder != null){
			TaskOrderHistory taskOrderHistory = Util.GSON.fromJson(Util.GSON.toJson(taskOrder),TaskOrderHistory.class);
			taskOrderHistoryRepository.save(taskOrderHistory);
		}
	}

	public void deleteTaskOrder(TaskOrder taskOrder){
		if(taskOrder != null){
			taskOrderRepository.delete(taskOrder);
		}
	}
}
