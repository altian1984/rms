package com.dao.task;





import com.dao.charger.entity.ChargeRecord;
import com.dao.common.ResultCode;
import com.dao.common.SortType;
import com.dao.common.exception.RMSException;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Container;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemoryService;
import com.dao.orderpool.TaskOrder;
import com.dao.resource.service.StorageLockService;
import com.dao.resource.service.TargetLocationLockService;
import com.dao.scene.charger.VehicleChargeService;
import com.dao.scene.custom.*;
import com.dao.station.StationProxy;
import com.dao.station.StationProxyTask;
import com.dao.station.StationService;
import com.dao.station.StationTask;
import com.dao.task.dto.*;
import com.dao.tasklog.*;
import com.dao.traffic.PathActionTaskRepository;
import com.dao.vehicle.adapter.AdapterVehicleService;
import com.dao.vehicle.repository.VehicleInfoRepository;
import com.dao.vertx.VerticleService;
import com.dao.webhook.eventhanlder.RMSEventBus;
import com.dao.webhook.service.WebHookPushService;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.entity.ChargingStrategyValue;
import com.dao.charger.repository.ChargeRecordRepository;
import com.dao.charger.service.ChargeRecordService;
import com.dao.charger.service.ChargerService;
import com.dao.charger.service.ChargingStrategyService;
import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.common.ChargerStatusEnum;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.load.Load;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.*;
import com.dao.traffic.TrafficLockService;
import com.dao.translate.MessageConstant;
import com.dao.util.*;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleStatusService;
import com.dao.common.lock.LockChargerValue;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.entity.path.TaskStatus;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.entity.resource.ResourceGroup;
import com.dao.task.entity.*;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.PathActionTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
public class AbstractTaskHandler implements TaskHandlerBase {

	private RMSLogService rmsLogService;

	@Autowired
	private void initLog(RMSLogService rmsLogService) {
		rmsLogService.setLog(log);
		this.rmsLogService = rmsLogService;
	}

	@Autowired
	protected TaskRepository taskRepository;

	@Autowired
	protected TaskDataHistoryRepository taskDataHistoryRepository;

	@Autowired
	protected TaskLogRepository taskLogRepository;

	@Autowired
	protected MatrixMapService mapService;

	@Autowired
	protected TaskPathService pathService;

	@Autowired
	protected FormTemplateService formTemplateService;

	@Autowired
	protected MessagePub messagePub;

	@Autowired
	protected TrafficLockService trafficLockService;

	@Autowired
	protected ChargeRecordService chargeRecordService;

	@Autowired
	protected ChargerService chargerService;

	@Autowired
	protected ChargeRecordRepository chargeRecordRepository;

	@Autowired
	protected ChargingStrategyService chargingStrategyService;

	@Autowired
	protected TaskService taskService;

	@Autowired
	protected IdleHoursStrategyService idleHoursStrategyService;

	@Autowired
	protected WebHookPushService webHookPushService;

	@LazyInjectOnce
	protected CustomTaskService customTaskService;

	@Autowired
	protected RMSEventBus rmsEventBus;

	@LazyInjectOnce
	protected StationService stationService;

	@Autowired
	protected TaskFailedReasonService taskFailedReasonService;

	@Autowired
	protected TaskLimiterService taskLimiterService;

	@Autowired
	protected CustomTaskDispatcher customTaskDispatcher;

	@Autowired
	protected TaskLogService taskLogService;

	@Autowired
	protected TaskBuildService taskBuildService;

	@Autowired
	protected AdapterVehicleService adapterVehicleService;

	@Autowired
	protected AbstractStepTaskHandler abstractStepTaskHandler;

	@Autowired
	protected TargetLocationLockService targetLocationLockService;

	@Autowired
	protected StorageLockService storageLockService;

	@Autowired
	protected PathActionTaskRepository pathActionTaskRepository;

	@Autowired
	protected CommonSiteMemoryService commonSiteMemoryService;

	@Autowired
	protected VehicleInfoRepository vehicleInfoRepository;

	@Autowired
	protected VerticleService verticleService;

	@Override
	public VehicleTask submit(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {
		return null;
	}

	@Override
	public ResultDTO<VehicleTaskPrepare> prepare(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, MemoryNeedLockDTO memoryNeedLockDTO) {
		ResultDTO<VehicleTaskPrepare> resultDTO = new ResultDTO<>();
		resultDTO.setCode("0");
		return resultDTO;
	}

	public StepTaskHandler stepTaskHandler(String stepActionItem){
		StepTaskHandler stepTaskHandler = null;
		try {
			if(stepActionItem != null){
				//stepTaskHandler = SpringUtil.getBean(Constant.VEHICLE_STEP_TASK+ BasicConstant.AMR_SIMULATOR,StepTaskHandler.class);
				stepTaskHandler = SpringUtil.getBean(Constant.VEHICLE_STEP_TASK+stepActionItem,StepTaskHandler.class);
			}else{
				stepTaskHandler = abstractStepTaskHandler;
			}
		}catch (Exception e){
			stepTaskHandler = abstractStepTaskHandler;
		}
		if(stepTaskHandler == null){
			stepTaskHandler = abstractStepTaskHandler;
		}
		return stepTaskHandler;
	}

	/**
	 * prepare 失败解锁
	 *
	 * @param vehicleTask
	 */
	protected void undoPrepare(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {

		if((vehicleTask.getCurrentStepId() == null || vehicleTask.getCurrentStepId() == 0) && TaskStatus.New.equals(vehicleTask.getTaskStatus())){
			//rmsLogService.trace(vehicleTask.getSiteId(),"任务[{}]无法执行,解除任务锁中资源!",vehicleTask.getTaskId());
			commonSiteMemoryService.unBindVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),vehicleTask.getTaskId(),commonSiteMemory);
			targetLocationLockService.unlockTargetLocationLockedByTask(commonSiteMemory.getSiteId(),vehicleTask.getTaskId(),null);
			commonSiteMemoryService.unLockLoadsByTaskId(vehicleTask.getTaskId(),commonSiteMemory);
			storageLockService.unlockStoreCellsByTaskId(commonSiteMemory.getSiteId(),vehicleTask.getTaskId());
			if(VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())){
				commonSiteMemoryService.unlockChargerByVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),vehicleTask.getTaskId(), commonSiteMemory);
			}
			vehicleTask.setCurrentVehicleCode(null);
			vehicleTask.setVehicleType(null);
			vehicleTask.setVehicleModel(null);
			vehicleTask.setLoads(null);
			vehicleTask.setStation(null);
		}
	}

	@Override
	public TaskLimiter taskPrepareLimit(VehicleTask vehicleTask,String code,String type,List<TaskLimiter> taskLimits, CommonSiteMemory commonSiteMemory) {

		return taskLimiterService.taskIsLimit(taskLimits,code,type,vehicleTask,commonSiteMemory,false,false);
	}

	/**
	 * 任务限流-是否接收当前任务
	 * @param vehicleTask
	 * @return
	 */
	public TaskLimiter checkTaskLimit(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory){
		List<TaskLimiter> taskLimits = commonSiteMemory.getAllTaskLimit(TaskLimitTime.beforePrepare);
		if(!CollectionUtils.isEmpty(taskLimits)){
			return taskLimiterService.taskIsLimit(taskLimits,null,null,vehicleTask,commonSiteMemory,true,false);
		}
		return null;
	}

	/**
	 * preprocessTask
	 *
	 * @param vehicleTask
	 * @return
	 */
	public void preprocessTask(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {
		if (null == vehicleTask.getJobPriority()) {
			vehicleTask.setJobPriority(JobPriority.DEFAULT.getValue());
		}
	}

	@Override
	public PathActionTask execute(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {
		return null;
	}

	@Override
	public PathActionTask getStepTaskTargetLocation(String vehicleId,String currentLocationId,Integer currentAngle,CommonSiteMemory commonSiteMemory) {
		return null;
	}

	@Override
	public void buildStepTaskPath(PathActionTask pathActionTask, AStarPathDTO aStarPathDTO, String vehicleId, CommonSiteMemory commonSiteMemory) {

	}

	@Override
	public void release(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {

	}

	@Override
	public void end(VehicleTask vehicleTask, Integer currentStepId, CommonSiteMemory commonSiteMemory) {
		if(!currentStepId.equals(vehicleTask.getCurrentStepId())){
			return;
		}
		String vehicleCode = vehicleTask.getCurrentVehicleCode();
		VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleTask.getVehicleModel());
		Map<Integer,Map<String,PathTaskDTO>> agvStepTasks = vehicleTask.getVehicleStepTasks();
		Map<String,PathTaskDTO> pathActionTaskMap = agvStepTasks.get(currentStepId);
		PathTaskDTO pathActionTask = pathActionTaskMap.get(vehicleTask.getCurrentActionCode());
		pathActionTask.setTaskStatus(TaskStatus.Finished);
		pathActionTask.setEndTime(System.currentTimeMillis());
		pathActionTask.setUpdateTime(LocalDateTime.now());
		pathActionTaskMap.put(vehicleTask.getCurrentActionCode(),pathActionTask);
		agvStepTasks.put(currentStepId, pathActionTaskMap);
		vehicleTask.setVehicleStepTasks(agvStepTasks);
		rmsLogService.info(vehicleTask.getSiteId(), "任务end:[{}]", vehicleTask.getTaskId());
		if (currentStepId + 1 == vehicleTask.getVehicleStepTasks().size()) {
			vehicleTask.setTaskStatus(TaskStatus.Finished);
			sendTaskStatusChange(vehicleTask, TaskStatus.Finished);
		} else {
			int nextStepId = currentStepId + 1;
			vehicleTask.setCurrentStepId(nextStepId);
			vehicleTask.resetPart();
			commonSiteMemory.fastSaveTaskToExecute(vehicleTask);
		}
		taskService.saveTask(vehicleTask);
		targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(),vehicleInfo);
		if (TaskStatus.Finished.equals(vehicleTask.getTaskStatus())) {
			commonSiteMemoryService.unBindVehicle(vehicleCode,vehicleTask.getVehicleModel(),vehicleTask.getTaskId(),commonSiteMemory);
			targetLocationLockService.unlockTargetLocationLockedByTask(commonSiteMemory.getSiteId(),vehicleTask.getTaskId(),null);
			commonSiteMemoryService.unLockLoadsByTaskId(vehicleTask.getTaskId(),commonSiteMemory);
			storageLockService.unlockStoreCellsByTaskId(commonSiteMemory.getSiteId(),vehicleTask.getTaskId());
			if(vehicleTask.getIsBackToRest() != null && vehicleTask.getIsBackToRest()){
				commonSiteMemoryService.addLeaveVehicle(vehicleCode,vehicleTask.getVehicleModel(),vehicleTask.getItem(),new ArrayList<>(vehicleTask.getBackZone()),commonSiteMemory);
			}
			rmsLogService.info(vehicleTask.getSiteId(),"准备删除任务:[{}]", vehicleTask.getTaskId());
			commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
			trafficLockService.deleteTask(vehicleTask.getSiteId(),vehicleInfo.getId(),vehicleTask.getTaskId());
		}
	}

	@Override
	public void cancel(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, boolean isForce) {
		if (vehicleTask != null) {
			vehicleTask.setUpdatedByUser(UserThreadLocalManager.getUserName());
			vehicleTask.setUpdateTime(LocalDateTime.now());
			rmsLogService.info(vehicleTask.getSiteId(), "小车[{}] 任务[{}] 要求被取消,是否强制执行[{}]", vehicleTask.getCurrentVehicleCode(), vehicleTask.getTaskId(),isForce);
			VehicleTask pipelineTask = commonSiteMemory.getTaskFromPipelineByTaskId(vehicleTask.getTaskId());
			if(pipelineTask != null){
				taskCanceled(pipelineTask, null,commonSiteMemory);
				commonSiteMemory.fastRemoveTaskFormPipeline(vehicleTask.getTaskId());
			}
			PathActionTask currentPathTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
			if(currentPathTask != null
					&& (TaskStatus.ReLoad.equals(currentPathTask.getTaskStatus())
					|| TaskStatus.Cancelling.equals(currentPathTask.getTaskStatus())
					|| TaskStatus.Cancel.equals(currentPathTask.getTaskStatus())
					|| TaskStatus.Cancelled.equals(currentPathTask.getTaskStatus()))){
				rmsLogService.debug(vehicleTask.getSiteId(),"小车[{}]任务[{}][{}]取消已下发，等待取消完成!",vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId(),currentPathTask.getTaskStatus());
				return;
			}
			if(!isForce && currentPathTask != null && vehicleTask.getTaskId().equals(currentPathTask.getTaskId()) && (TaskStatus.ReLoad.equals(currentPathTask.getTaskStatus()) || TaskStatus.ReLoading.equals(currentPathTask.getTaskStatus()))){
				return;
			}
			boolean cancelFlag = false;
			if(currentPathTask != null){
				VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()));
				if(!isForce && vehicleTask.getFinishWaitTaskId() != null && taskService.checkVehicleCanInterrupter(true,vehicleInfo,commonSiteMemory)){
					//切换回休息区的任务
					boolean changeRest = true;
//				if(vehicleInfo != null && vehicleTask.getSwitchTaskLocation() != null && vehicleTask.getSwitchTaskLocation().equals(vehicleInfo.getCurrentLocationId())){
//					changeRest = false;
//				}
					if(changeRest){
						if(vehicleInfo != null){
							vehicleTask.setSwitchTaskLocation(vehicleInfo.getCurrentLocationId());
						}
						cancelFlag = trafficLockService.changeRestTask(vehicleTask.getSiteId(),Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()),vehicleTask.getTaskId());
					}
				}else{
					cancelFlag = trafficLockService.cancelTask(vehicleTask.getSiteId(),Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleTask.getCurrentVehicleCode()),vehicleTask.getTaskId(),isForce);
				}
			}else{
				cancelFlag = true;
			}

			VehicleTask executeTask = commonSiteMemory.fastGetTaskFromExecute(vehicleTask.getTaskId());
			/*//强制取消任务
			//需要等小车反馈取消成功
			//但是小车当时正在处理其他任务
			if(isForce || cancelFlag){
				if(executeTask != null){
					taskCanceled(executeTask,commonSiteMemory);
					commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
				}
			}*/
			if(cancelFlag && executeTask != null){
				if(currentPathTask == null){
					//没有锁格任务时主动变成idle状态
					VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(executeTask.getVehicleModel());
					Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(executeTask.getCurrentVehicleCode(),executeTask.getVehicleModel());
					vehicleStatusService(vehicleModel.getAdapterType(vehicle)).goIntoVehicleStatusIdle(executeTask.getSiteId(),executeTask.getCurrentVehicleCode(),executeTask.getVehicleModel());
				}
				taskCanceled(executeTask, commonSiteMemory.getTrafficCancelled(vehicleTask.getTaskId()), commonSiteMemory);
				commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
			}
			if(pipelineTask == null && executeTask == null){
				commonSiteMemory.removePipelineTaskParams(vehicleTask.getTaskId());
				commonSiteMemory.removeExecuteTaskParams(vehicleTask.getTaskId());
				vehicleTask.setTaskStatus(TaskStatus.Cancelled);
				taskService.saveTaskHistory(vehicleTask);
				taskRepository.delete(vehicleTask);
			}
//            vehicleTaskLogService.saveVehicleTaskLog(vehicleTask.getTaskId(),vehicleTask.getSiteId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getPodId(), LogType.SYSTEM,"wcs.vehicleErrorOnly.title.taskCancel",null,"执行cancel操作", AlertItemLevel.INFO,null,null);
			//清除内存中alertcenter信息
			//alertCenterService.deleteTaskAlert(vehicleTask.getSiteId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getTaskId());
		}
	}

	@Override
	public void taskCanceled(VehicleTask vehicleTask, PathActionTask pathActionTask, CommonSiteMemory commonSiteMemory){
		boolean finish = false;
		if(vehicleTask.getFinishWaitTaskId() != null){
			VehicleTask finishWaitTask = commonSiteMemory.getTaskFromPipelineByTaskId(vehicleTask.getFinishWaitTaskId());
			if(finishWaitTask == null){
				finishWaitTask = commonSiteMemory.getTaskFromExecute(vehicleTask.getFinishWaitTaskId());
			}
			if(finishWaitTask != null && finishWaitTask.getSwitchTaskId().equals(vehicleTask.getTaskId())){
				finish = true;
			}
		}
		if(TaskStatus.Finished.equals(vehicleTask.getTaskStatus())){
			finish = true;
		}
		if(finish){
			if(pathActionTask != null){
				pathActionTask.setTaskStatus(TaskStatus.Finished);
				pathActionTask.setUpdateTime(LocalDateTime.now());
				pathActionTask.setEndTime(System.currentTimeMillis());
				pathActionTaskRepository.save(pathActionTask);
				taskService.taskStatistic(vehicleTask,pathActionTask);
			}
			finishTask(vehicleTask,commonSiteMemory,commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId()));
			commonSiteMemory.trafficCancelledRemove(vehicleTask.getTaskId());
		}else {
			try {
				VehicleInfo vehicleInfo = null;
				String vehicleUniqueId = null;
				if(vehicleTask.getCurrentVehicleCode() != null){
					vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
				}
				Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
				VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleTask.getVehicleModel());

				if (vehicleInfo != null) {
					targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(),vehicleInfo);
					vehicleUniqueId = vehicleInfo.getId();
				}
				if (vehicleTask.getChargerCode() != null) {
					VehicleChargeService vehicleAbstractChargeService = adapterVehicleService.getVehicleChargeService(vehicleModel.getAdapterType(vehicle));
					if(vehicleAbstractChargeService != null){
						try {
							chargeRecordService.recordChargeFinish(vehicleTask.getSiteId(),vehicleTask.getTaskId(), MessageConstant.PLATFORM_CHARGERECORD_FINISHREASON_TASKCANCEL, vehicleInfo);
							boolean flag = vehicleAbstractChargeService.interruptChargerTask(commonSiteMemory.getSiteId(), vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel(), vehicleTask.getChargerId(), null);
							rmsLogService.info(vehicleTask.getSiteId(), "vehicle:[{}]充电任务:[{}]被取消!", vehicleTask.getCurrentVehicleCode(), vehicleTask.getTaskId());
						}catch (Exception e){
							rmsLogService.error(vehicleTask.getSiteId(),"打断充电任务[{}]异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
						}
					}
				}
				commonSiteMemory.unlockAreaByTask(vehicleTask.getTaskId(),vehicleUniqueId);
				targetLocationLockService.unlockTargetLocationLockedByTask(commonSiteMemory.getSiteId(),vehicleTask.getTaskId(),null);
				commonSiteMemoryService.unlockCharger(vehicleTask.getChargerCode(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),commonSiteMemory);
				chargerService.updateChargerStatus(vehicleTask.getChargerCode(), ChargerStatusEnum.AVAILABLE);
				commonSiteMemoryService.unLockLoadsByTaskId(vehicleTask.getTaskId(),commonSiteMemory);
				storageLockService.unlockStoreCellsByTaskId(commonSiteMemory.getSiteId(),vehicleTask.getTaskId());
				commonSiteMemory.unlockStationArriveByTaskId(vehicleUniqueId);
				if(vehicleInfo != null){
					VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
					if(vehicleWorkStatusDTO != null && VehicleStatus.Working.equals(vehicleWorkStatusDTO.getVehicleStatus())){
						vehicleStatusService(vehicleModel.getAdapterType(vehicle)).goIntoVehicleStatusIdle(vehicleInfo.getSiteId(),vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
					}
				}
				String lockVehicleUniqueId = commonSiteMemory.getTaskCurrentVehicle(vehicleTask.getTaskId());
				if(lockVehicleUniqueId != null){
					commonSiteMemoryService.unBindVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(), vehicleTask.getTaskId(),commonSiteMemory);
				}
				Map<Integer,Map<String,PathTaskDTO>> stepTaskList = vehicleTask.getVehicleStepTasks();
				if (stepTaskList != null && vehicleTask.getCurrentStepId() != null && stepTaskList.containsKey(vehicleTask.getCurrentStepId())) {
					Map<String,PathTaskDTO> pathActionTaskMap = stepTaskList.get(vehicleTask.getCurrentStepId());
					if(pathActionTaskMap != null && pathActionTaskMap.containsKey(vehicleTask.getCurrentActionCode())){
						PathTaskDTO pathTaskDTO = pathActionTaskMap.get(vehicleTask.getCurrentActionCode());
						if (pathTaskDTO != null && !TaskStatus.Finished.equals(pathTaskDTO.getTaskStatus())) {
							pathTaskDTO.setTaskStatus(TaskStatus.Cancelled);
						}
					}
				}
				vehicleTask.setTaskStatus(TaskStatus.Cancelled);
				vehicleTask.setUpdateTime(LocalDateTime.now());
				sendTaskStatusChange(vehicleTask, TaskStatus.Cancelled);
				//如果有设备 关联则清除电梯任务池相关任务
				GlobalMemory.deleteDeviceTaskByTaskId(vehicleTask.getTaskId());
				//通过webHook推送别人信息
				//webHookPushService.pushTaskStatusChange(vehicleTask, TaskStatus.Cancelled);
				verticleService.removeVerticle(vehicleTask.getSiteId(),vehicleTask.getTaskId());
				commonSiteMemory.fastRemoveTaskFormPipeline(vehicleTask.getTaskId());
				commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
				commonSiteMemory.removeTaskCancelInfo(vehicleTask.getTaskId());
				commonSiteMemory.removePipelineTaskParams(vehicleTask.getTaskId());
				commonSiteMemory.removeExecuteTaskParams(vehicleTask.getTaskId());
				CustomTask customTask = commonSiteMemory.removeVehicleCustomTask(vehicleTask.getTaskId());
				if(customTask != null){
					CustomEnd customEnd = customTask.getCustomEnd();
					if(customEnd != null){
						if(vehicleInfo != null){
							long count = vehicleInfo.getContainers().stream().filter(container -> !StringUtils.isEmpty(container.getLoadUniqueId())).count();
							List<AppointResource> backZone = customEnd.getBackZone();
							if(!CollectionUtils.isEmpty(backZone) && count <= 0){
								List<String> appointCodes = getBackCells(backZone,vehicleTask,commonSiteMemory);
								commonSiteMemoryService.addLeaveVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),vehicleTask.getItem(),appointCodes,commonSiteMemory);
							}
							if(count > 0 && !CollectionUtils.isEmpty(customEnd.getHeavyBackZone())){
								List<String> appointCodes = getBackCells(customEnd.getHeavyBackZone(),vehicleTask,commonSiteMemory);
								Map<String,Object> additional = vehicleInfo.getAdditional();
								if(additional == null){
									additional = new HashMap<>();
								}
								ResourceLeave resourceLeave = new ResourceLeave();
								resourceLeave.setItem(vehicleTask.getItem());
								resourceLeave.setBackZones(appointCodes);
								additional.put("leaveLoad",resourceLeave);
								vehicleInfo.setAdditional(additional);
								vehicleInfoRepository.save(vehicleInfo);
								commonSiteMemory.addLeaveLoad(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel(),vehicleTask.getItem(),appointCodes);
							}
						}
					}
				}
				if(vehicleTask.isRestAfterCancel()){
					commonSiteMemoryService.addLeaveVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),vehicleTask.getItem(),null,commonSiteMemory);
				}
				if(pathActionTask != null){
					pathActionTask.setTaskStatus(TaskStatus.Cancelled);
					pathActionTaskRepository.save(pathActionTask);
					taskService.taskStatistic(vehicleTask,pathActionTask);
				}
				taskService.saveTaskHistory(vehicleTask);
				taskRepository.delete(vehicleTask);
				//saveTaskPathHistory(pathActionTask,vehicleTask.getCurrentActionCode(),null,vehicleTask.getTaskId(),vehicleTask.getSiteId(), vehicleTask.getCurrentStepId(), true);
				commonSiteMemory.trafficCancelledRemove(vehicleTask.getTaskId());
			}catch (Exception e){
				rmsLogService.error(vehicleTask.getSiteId(),"取消任务[{}]异常:{}",vehicleTask.getTaskId(),Util.getExceptionInfo(e));
			}
		}
	}

	@Override
	public void reTry(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {

	}

	@Override
	public void reExecute(VehicleTask vehicleTask, VehicleNoChangeDTO vehicleNoChangeDTO, CommonSiteMemory commonSiteMemory) {
		if(vehicleNoChangeDTO != null && vehicleNoChangeDTO.getVehicleCode() != null){
			commonSiteMemory.saveToVehicleNextCellNoChange(vehicleNoChangeDTO);
		}
		rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]准备重算!");
		GlobalMemory.vertx.executeBlocking(f->{
			List<Object> arguments = new ArrayList<>();
			arguments.add(vehicleTask.getCurrentStepId());
			arguments.add(vehicleTask.getCurrentActionCode());
			taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),vehicleTask.getSiteId(), TaskProcess.REEXECUTED.toString(),TaskProcess.REEXECUTED.getName(), TaskProcess.REEXECUTED.getDesc(),arguments);
		},false);
		vehicleTask.resetPart();
		vehicleTask.setTaskStatus(TaskStatus.Executing);
		commonSiteMemory.fastSaveTaskToExecute(vehicleTask);
	}

	@Override
	public void error(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {
		rmsLogService.vehicleErrorNotification(vehicleTask.getSiteId(), vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),
				vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),MessageConstant.PLATFORM_ERRORNOTIFICATION_TITLE_TASK_TASKERROR, MessageConstant.PLATFORM_ERRORNOTIFICATION_DETAIL_TASK_TASKERRORTRYMANY);
	}

	@Override
	public void pause(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory) {

	}


	/**
	 * 查看是否可以使用小车
	 * @param siteId
	 * @param vehicleTask
	 * @param canUseVehicle
	 * @param appointVehicle
	 * @param commonSiteMemory
	 * @param waitVehicleOutTime
	 * @return
	 */
	@Override
	public ResultDTO<VehicleTaskPrepare> checkCanUseVehicle(Integer siteId, VehicleTask vehicleTask, String canUseVehicle, String appointVehicle, CommonSiteMemory commonSiteMemory, boolean useWorkVehicle, boolean useRestVehicle, Long waitVehicleOutTime, boolean workingVehicle, VehicleWorkStatusDTO vehicleWorkStatusDTO){
		//rmsLogService.trace(siteId,"任务[{}]小车[{}]开始check是否可用!",vehicleTask.getTaskId(),canUseVehicle);
		long time = System.currentTimeMillis();
		ResultDTO<VehicleTaskPrepare> resultDTO = new ResultDTO<>();
		resultDTO.setCode("-1");
		String currentTaskId = vehicleTask.getTaskId();
		VehicleTaskPrepare vehicleTaskPrepare = new VehicleTaskPrepare();
		vehicleTaskPrepare.setVehicleUniqueId(canUseVehicle);
		resultDTO.setData(vehicleTaskPrepare);
		Vehicle vehicle = commonSiteMemory.getVehicleMap().get(canUseVehicle);
		VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(canUseVehicle);
		if(vehicle == null || vehicleInfo == null){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleIsNotLogin,MessageConstant.platform_task_failed_useVehicleIsNotLogin,canUseVehicle);
			return resultDTO;
		}
		vehicleTaskPrepare.setVehicleCode(vehicleInfo.getVehicleCode());
		vehicleTaskPrepare.setVehicleType(vehicleInfo.getVehicleType());
		vehicleTaskPrepare.setVehicleModel(vehicle.getVehicleModel());
		//小车在未注册，不会被分车
		if(vehicle.getRegister() == null || !vehicle.getRegister()){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleIsNotRegister,MessageConstant.platform_task_failed_useVehicleIsNotRegister,canUseVehicle);
			return resultDTO;
		}

//		if(vehicleInfo.getCurrentCellId() == null){
//			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleCellIsNull,MessageConstant.platform_task_failed_useVehicleCellIsNull,canUseVehicle);
//			return resultDTO;
//		}
		if(vehicleInfo.isEmergencyStop()){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleIsEmergencyStop,MessageConstant.platform_task_failed_useVehicleIsEmergencyStop,canUseVehicle);
			return resultDTO;
		}
		VehicleType vehicleType = commonSiteMemory.getVehicleType(vehicleInfo.getVehicleType());
		//场景过滤
		if(vehicle.getVehicleType() == null || vehicleType == null) {
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleTypeNotExist,MessageConstant.platform_task_failed_useVehicleTypeNotExist,canUseVehicle,vehicleInfo.getVehicleType());
			return resultDTO;
		}

		VehicleModel vehicleModel = commonSiteMemory.getVehicleModelByVehicleUniqueId(canUseVehicle);
		//场景过滤
		if(vehicleModel == null) {
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleTypeNotExist,MessageConstant.platform_task_failed_useVehicleTypeNotExist,canUseVehicle,vehicleInfo.getVehicleType());
			return resultDTO;
		}

		if(CollectionUtils.isEmpty(vehicleModel.getSupportMapIds())){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleNoSupportMap,MessageConstant.platform_task_failed_vehicleNoSupportMap);
			return resultDTO;
		}

		if(!taskBuildService.checkAdapterIsExist(siteId, vehicleModel.getAdapterType(vehicle))){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useAdapterNotExist,MessageConstant.platform_task_failed_useAdapterNotExist,canUseVehicle,vehicleModel.getAdapterType(vehicle));
			return resultDTO;
		}

		if(!taskBuildService.checkCanUseVehicle(vehicleInfo,vehicleTask,commonSiteMemory.getVehicleCustomTask(currentTaskId))){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleHasLoad,MessageConstant.platform_task_failed_vehicleHasLoad,canUseVehicle,vehicleInfo.getVehicleModel());
			return resultDTO;
		}

		if(!CollectionUtils.isEmpty(vehicleInfo.getContainers())){
			for(Container container : vehicleInfo.getContainers()){
				String loadUniqueId = container.getLoadUniqueId();
				String loadType = container.getLoadType();
				if(loadUniqueId == null && container.getLoadCode() != null && !container.getLoadCode().equals("0")){
					String loadId = container.getLoadCode();
					List<String> supportTypeCode = vehicleModel.getSupportLoadTypes();
					if(!CollectionUtils.isEmpty(supportTypeCode)){
						for(String loadTypeCode : supportTypeCode){
							if(loadType == null || loadTypeCode.equals(loadType)){
								String id = Util.createId(vehicleInfo.getSiteId(),loadTypeCode,loadId);
								Load load = commonSiteMemory.getLoadById(id);
								if(load != null){
									loadUniqueId = id;
									if(loadType == null){
										loadType = loadTypeCode;
									}
									break;
								}
							}
						}
					}
					if(loadUniqueId == null ){
						vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleHasLoad,MessageConstant.platform_task_failed_vehicleHasLoad,canUseVehicle,vehicleInfo.getVehicleModel());
						return resultDTO;
					}
				}
			}
		}

		if(vehicleWorkStatusDTO == null){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleWorkStatusIsNull,MessageConstant.platform_task_failed_useVehicleWorkStatusIsNull,canUseVehicle);
			return resultDTO;
		}
		VehicleStatus vehicleStatus = vehicleWorkStatusDTO.getVehicleStatus();
		String vehicleUniqueId = commonSiteMemory.getTaskCurrentVehicle(currentTaskId);
		CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
		CustomStart customStart = customTask.getCustomStart();
		CustomLimit customLimit = customStart.getCustomLimit();
		if (vehicleUniqueId == null) {
			if(customLimit != null && customLimit.getVehicleBatteryLimit() != null && vehicleInfo.getBattery().intValue() < customLimit.getVehicleBatteryLimit().intValue()){
				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleBatteryIsLimit,MessageConstant.platform_task_failed_vehicleBatteryIsLimit,canUseVehicle);
				return resultDTO;
			}
			if(customLimit != null && customLimit.getCanUseContainerCountLimit() != null){
				long count = vehicleInfo.getContainers().stream().filter(container -> StringUtils.isEmpty(container.getLoadUniqueId())).count();
				if(customLimit.getCanUseContainerCountLimit() > count){
					vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleCanUseContainerIsLimit,MessageConstant.platform_task_failed_vehicleCanUseContainerIsLimit,canUseVehicle);
					return resultDTO;
				}
			}
			if(customLimit != null && !CollectionUtils.isEmpty(customLimit.getCanUseContainerTypeLimit()) && !CollectionUtils.isEmpty(vehicleModel.getSupportLoadModels()) && !customLimit.getCanUseContainerTypeLimit().containsAll(vehicleModel.getSupportLoadModels())){
				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleCanUseContainerTypeIsLimit,MessageConstant.platform_task_failed_vehicleCanUseContainerTypeIsLimit,canUseVehicle);
				return resultDTO;
			}
//			if(customLimit != null && customLimit.getCanUseWorkLimit() != null && !customLimit.getCanUseWorkLimit() && VehicleStatus.Working.equals(vehicleStatus)){
//				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseWorkVehicle,MessageConstant.platform_task_failed_canNotUseWorkVehicle,vehicleTask.getTaskId(),canUseVehicle);
//				return resultDTO;
//			}
			if ((vehicle.getMaintain() == null || vehicle.getMaintain()) && customLimit != null && !customLimit.getCanUseMaintainVehicle()) {
				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleIsMaintain,MessageConstant.platform_task_failed_useVehicleIsMaintain,canUseVehicle);
				return resultDTO;
			}
			//任务未有小车绑定,需要进行下面条件检测
			if ((vehicle.getMaintain() == null || vehicle.getMaintain()) && (appointVehicle == null || !appointVehicle.equals(vehicleInfo.getId()))) {
				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_useVehicleIsMaintain,MessageConstant.platform_task_failed_useVehicleIsMaintain,canUseVehicle);
				return resultDTO;
			}
			//当小车处于非空闲，充电，工作，等待时跳过
			if(!VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())){
				if(VehicleStatus.Connecting.equals(vehicleStatus) || VehicleStatus.Error.equals(vehicleStatus)){
					if(!vehicle.getIsHighTemperature()){
						vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleStatusCanNotUse,MessageConstant.platform_task_failed_vehicleStatusCanNotUse,canUseVehicle,vehicleStatus.toString());
						return resultDTO;
					}
				}
			}
			//当未开启可以使用工作小车，但小车为工作中则跳过
			if(!useWorkVehicle && workingVehicle){
				//看下小车正在做的任务是不是回休息区任务
				boolean flag = false;
				if(taskService.checkVehicleCanInterrupter(useRestVehicle,vehicleInfo,commonSiteMemory)){
					flag = true;
				}
				if(!flag){
					vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseWorkVehicle,MessageConstant.platform_task_failed_canNotUseWorkVehicle,currentTaskId,canUseVehicle);
					rmsLogService.trace(siteId,"任务[{}]小车[{}]check耗时:{}!",vehicleTask.getTaskId(),canUseVehicle,System.currentTimeMillis()-time);
					return resultDTO;
				}
			}
			//当小车为等待时,但当前任务未指定小车或指定的小车不是当前小车则跳过
			if(VehicleStatus.StandBy.equals(vehicleStatus)){
				boolean finishWait = checkCanUseWaitVehicle(vehicleWorkStatusDTO,vehicleInfo,commonSiteMemory,siteId,vehicleTask);
				if(!finishWait){
					vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseWaitVehicle,MessageConstant.platform_task_failed_canNotUseWaitVehicle,canUseVehicle);
					return resultDTO;
				}
			}
			boolean isAutoCharge = (vehicle.getAutoCharge() != null && vehicle.getAutoCharge());
			//当前充电小车未满足可以打断充电接受任务
			if(isAutoCharge){
				if(VehicleStatus.Charging.equals(vehicleStatus)){
					String taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicle.getVehicleCode(),vehicle.getVehicleModel());
					VehicleTask chargeTask = commonSiteMemory.getTaskFromExecute(taskId);
					if(chargeTask == null){
						chargeTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
					}
					String chargingStrategyId = null;
					if(chargeTask != null){
						chargingStrategyId = chargeTask.getChargingStrategyId();
					}
					if(chargingStrategyId == null){
						chargingStrategyId = Util.createId(siteId, "GLOBAL");
					}
					ChargingStrategy chargingStrategy = commonSiteMemory.getChargingStrategyById(chargingStrategyId);
					if(chargingStrategy != null){
						ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategyId);
						ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategyType);
						ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,taskId);
						boolean chargeTimeIsArrived = true;
						if(chargeRecord == null){
							chargeTimeIsArrived = false;
						}else{
							chargeTimeIsArrived = chargeRecord.getStartChargingTime() != null && Duration.between(chargeRecord.getStartChargingTime(), LocalDateTime.now()).getSeconds() > chargingStrategyValue.getVehicleMinChargingTime();
						}
						if(!chargeTimeIsArrived){
							rmsLogService.trace(siteId,"小车[{}]充电未达到[{}]s，不能使用小车!", vehicle.getVehicleCode(), chargingStrategyValue.getVehicleMinChargingTime());
						}
						if (vehicleInfo.getBattery() < chargingStrategyValue.getVehicleCancelChargerAndReceiveTaskBattery() || !chargeTimeIsArrived){
							//continue;
							if (vehicleInfo.getBattery() < chargingStrategyValue.getVehicleCancelChargerAndReceiveTaskBattery()) {
								vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseChargerVehicle_receiveTaskBattery,MessageConstant.platform_task_failed_canNotUseChargerVehicle_receiveTaskBattery,canUseVehicle,String.valueOf(vehicleInfo.getBattery()),String.valueOf(chargingStrategyValue.getVehicleCancelChargerAndReceiveTaskBattery()));
							}
							if (!chargeTimeIsArrived) {
								vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseChargerVehicle_limitChargeTime,MessageConstant.platform_task_failed_canNotUseChargerVehicle_limitChargeTime,canUseVehicle,String.valueOf(chargingStrategyValue.getVehicleMinChargingTime()));
							}
							return resultDTO;
						}
					}
					//小车达到可接任务电量了
					//看下小车当前有没有跑完
					String chargingTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
					VehicleTask chargingTask = null;
					if (currentTaskId != null) {
						chargingTask = commonSiteMemory.getTaskFromExecute(chargingTaskId);
						if(chargingTask == null){
							chargingTask = taskService.getTaskById(currentTaskId);
						}
					}
					if (chargingTask == null || !VehicleTaskType.CHARGE_RUN.toString().equals(chargingTask.getVehicleTaskType())) {
						//rmsLogService.agvErrorOnly(siteId, vehicleCode, currentTaskId, "wcs.agvErrorOnly.title.changeStatusNotHasTask", "wcs.agvErrorOnly.detail.changeStatusNotHasTask", vehicleCode);
						vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseChargerVehicle_notChargingTask,MessageConstant.platform_task_failed_canNotUseChargerVehicle_notChargingTask,canUseVehicle,chargingTaskId);
						return resultDTO;
					}
					if(CollectionUtils.isEmpty(chargingTask.getVehicleStepTasks()) || CollectionUtils.isEmpty(chargingTask.getVehicleStepTasks().get(chargingTask.getCurrentStepId()))){
						vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseChargerVehicle_isRunning,MessageConstant.platform_task_failed_canNotUseChargerVehicle_isRunning,canUseVehicle);
						return resultDTO;
					}
					if (chargingTask.getIsFullCharge() != null && chargingTask.getIsFullCharge()){
						if(chargingStrategy != null){
							ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategyId);
							ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategyType);
							if(chargingStrategyValue.getCanInteruptFullCharing() != null && !chargingStrategyValue.getCanInteruptFullCharing()){
								vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseChargerVehicle_fullChargingCanNotInterrupt,MessageConstant.platform_task_failed_canNotUseChargerVehicle_fullChargingCanNotInterrupt,canUseVehicle);
								return resultDTO;
							}
						}
					}
				}

				//小车电量无法满足接受任务的电量,指定了小车的任务除外
				// 小于可以接任务电量，或者小于可以接任务电压，才不能接任务。等于还是可以做任务
				boolean needCharge = true;
				if(!vehicleModel.needCheckCharge()){
					needCharge = false;
				}else if(VehicleStatus.StandBy.equals(vehicleStatus)){
//					//看下当前待命是否是退出待命去充电的
//					VehicleWaitTask vehicleWaitTask = vehicleWorkStatusDTO.getVehicleWaitTask();
//					if(vehicleWaitTask != null && vehicleWaitTask.getVehicleCanCharge() != null && !vehicleWaitTask.getVehicleCanCharge()){
//						//待命小车不自动退出充电，那么暂时不要看电量
//						needCharge = false;
//					}
					needCharge = false;
				}else if(vehicleInfo.getId().equals(vehicleTask.getAppointedVehicleUniqueId())){
					needCharge = false;
				}
				if(!VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType()) && needCharge){ //不是充电任务并且不是待命
					List<ChargingStrategy> chargingStrategyList = chargingStrategyService.getChargingStrategysByVehicleUniqueId(vehicleInfo.getId(), siteId, vehicleInfo.getVehicleType());
					if (!CollectionUtils.isEmpty(chargingStrategyList)){
						for (ChargingStrategy vehicleChargingStrategy : chargingStrategyList){
							//电量不足且当前vehicle没有货架
							//wcsLogService.debug(siteId,"任务[{}]指定小车[{}],使用小车[{}]货架[{}]执行任务!当前小车电量[{}]电压[{}],可接任务电量[{}]电压[{}]", currentTaskId, vehicleTask.getAppointedvehicleCode(), canUseVehicle, rcsTaskStatusDTO.getPodId(), rcsTaskStatusDTO.getBattery(), rcsTaskStatusDTO.getBatteryVoltage(), acceptTaskBattery, acceptTaskVoltage);
							//rmsLogService.trace(siteId,"任务[{}]选车时使用充电策略[{}]准备判断小车[{}]的电量是否不满足继续使用，当前电量[{}]电压[{}]", currentTaskId, vehicleChargingStrategy.getCode(),canUseVehicle, vehicleInfo.getBattery(), vehicleInfo.getBatteryVoltage());
							ChargingStrategyValue chargingStrategyValue = vehicleChargingStrategy.getStrategyValue().get(ChargingStrategyType.Normal);
							Integer acceptTaskBattery = chargingStrategyValue.getVehicleTaskAcceptableBatteryMinValue();
							Float acceptTaskVoltage = chargingStrategyValue.getVehicleTaskAcceptableVoltageMinValue();
							boolean notReceiveTask = (vehicleInfo.getBatteryVoltage() == null || vehicleInfo.getBattery() == null || vehicleInfo.getBatteryVoltage() < acceptTaskVoltage || vehicleInfo.getBattery() < acceptTaskBattery);
							if (VehicleStatus.Charging.equals(vehicleWorkStatusDTO.getVehicleStatus())){
								ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,commonSiteMemory.getVehicleCurrentTaskId(vehicle.getVehicleCode(),vehicle.getVehicleModel()));
								notReceiveTask = chargeRecord == null || (notReceiveTask && (chargeRecord.getStartChargingTime() != null && Duration.between(chargeRecord.getStartChargingTime(), LocalDateTime.now()).getSeconds() > chargingStrategyValue.getVehicleMinChargingTime()));
							}

							if (notReceiveTask && (vehicleTask.getAppointedVehicleUniqueId() == null || !vehicleTask.getAppointedVehicleUniqueId().equals(vehicleInfo.getId()))) {
								vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_vehicleBatteryCanNotExecute,MessageConstant.platform_task_failed_vehicleBatteryCanNotExecute,canUseVehicle,String.valueOf(acceptTaskBattery),String.valueOf(acceptTaskVoltage),String.valueOf(vehicleInfo.getBattery()),String.valueOf(vehicleInfo.getBatteryVoltage()));
								return resultDTO;
							}
						}
					}
				}
			}

			//任务等待工作小车已经超过等待时间了
			if(workingVehicle && useWorkVehicle){
				String executeTask = commonSiteMemory.getVehicleCurrentTaskId(vehicleInfo.getVehicleCode(),vehicleInfo.getVehicleModel());
				if(executeTask == null || !executeTask.equals(vehicleTask.getTaskId())){
					VehicleTask rest = commonSiteMemory.getTaskFromExecute(executeTask);
					if(taskService.checkVehicleCanInterrupter(useRestVehicle,vehicleInfo,commonSiteMemory)){

					}else{
						if(executeTask != null){
							//查看任务是不是自定义任务的最后节点
							CustomTask restCustom = commonSiteMemory.getVehicleCustomTask(executeTask);
							if(restCustom != null && restCustom.getActionCodes() != null){
								VehicleTask workingTask = commonSiteMemory.getTaskFromExecute(executeTask);
								if(workingTask == null
										|| workingTask.getCurrentStepId() == null
										|| workingTask.getCurrentStepId() < customTask.getActionCodes().size()-1){
									vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseWorkVehicle,MessageConstant.platform_task_failed_canNotUseWorkVehicle,currentTaskId,canUseVehicle);
									return resultDTO;
								}
							}
						}
						if(waitVehicleOutTime == null || (vehicleTask.getStartWaitVehicleTimeStamp() != null && (System.currentTimeMillis() - vehicleTask.getStartWaitVehicleTimeStamp() > waitVehicleOutTime))){
							vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseWorkVehicle,MessageConstant.platform_task_failed_canNotUseWorkVehicle,currentTaskId,canUseVehicle);
							return resultDTO;
						}
					}
				}
			}

			//自定义任务limit限制
		}else if(!vehicleUniqueId.equals(canUseVehicle)){
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_waitWorkingVehicle,MessageConstant.platform_task_failed_waitWorkingVehicle,vehicleUniqueId);
			return resultDTO;
		}
		resultDTO.setCode("0");
		rmsLogService.trace(siteId,"任务[{}]小车[{}]check耗时:{}!",vehicleTask.getTaskId(),canUseVehicle,System.currentTimeMillis()-time);
		return resultDTO;
	}

	@Override
	public boolean skipTask(String currentTaskId, CommonSiteMemory commonSiteMemory) {
		VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(currentTaskId);
		if(vehicleTask == null){
			vehicleTask = commonSiteMemory.getTaskFromExecute(currentTaskId);
		}
		if(vehicleTask != null){
			Boolean isForce = commonSiteMemory.checkTaskNeedCancel(currentTaskId);
			if (isForce != null) {
				//查询任务是否要取消
				if(!TaskStatus.Finished.equals(vehicleTask.getTaskStatus())
						&& !TaskStatus.Cancelled.equals(vehicleTask.getTaskStatus())){
					if(!TaskStatus.Cancelling.equals(vehicleTask.getTaskStatus())){
						List<Object> arguments = new ArrayList<>();
						arguments.add(vehicleTask.getCurrentStepId());
						arguments.add(vehicleTask.getCurrentActionCode());
						taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),vehicleTask.getSiteId(),TaskProcess.CANCELLING.toString(),TaskProcess.CANCELLING.getName(), TaskProcess.CANCELLING.getDesc(),arguments);
					}
					rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}][{}]需要取消!",currentTaskId,vehicleTask.getTaskStatus());
					vehicleTask.setTaskStatus(TaskStatus.Cancelling);
					VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleTask.getVehicleModel());
					if (isForce && vehicleModel != null && vehicleTask.getCurrentVehicleCode() != null) {
						VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
						if(vehicleWorkStatusDTO != null && VehicleStatus.Working.equals(vehicleWorkStatusDTO.getVehicleStatus())){
							//车辆如果在working就转为connecting
							Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
							VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
							vehicleStatusService.goIntoVehicleStatusConnecting(vehicleTask.getSiteId(), vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel());
						}
					}
					cancel(vehicleTask, commonSiteMemory, isForce);
				}else{
					PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
					if(pathActionTask != null && !pathActionTask.getTaskId().equals(vehicleTask.getTaskId())){
						pathActionTask = null;
					}
					taskCanceled(vehicleTask,pathActionTask,commonSiteMemory);
				}
				return true;
			}



			//取消过期将任务
			if (TaskStatus.New.equals(vehicleTask.getTaskStatus()) && vehicleTask.getExpiredTimestamp() != null && System.currentTimeMillis() > vehicleTask.getExpiredTimestamp()) {
				rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}]已过期,取消当前任务!",currentTaskId);
				vehicleTask.setTaskStatus(TaskStatus.Cancelling);
				List<Object> arguments = new ArrayList<>();
				arguments.add(vehicleTask.getCurrentStepId());
				arguments.add(vehicleTask.getCurrentActionCode());
				taskService.formatTaskLog(vehicleTask.getTaskId(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleType(),vehicleTask.getVehicleModel(),vehicleTask.getSiteId(),TaskProcess.CANCELLING.toString(),TaskProcess.CANCELLING.getName(), TaskProcess.CANCELLING.getDesc(),arguments);
				cancel(vehicleTask, commonSiteMemory,false);
				return true;
			}

			if(!StringUtils.isEmpty(vehicleTask.getSwitchTaskId())){
				//当前任务是从其他任务切换而来，看下那个任务还在不在任务池中
				VehicleTask switchTask = commonSiteMemory.getTaskFromExecute(vehicleTask.getSwitchTaskId());
				if(switchTask != null){
					rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}]等待切换任务[{}]结束!",currentTaskId,switchTask.getTaskId());
					return true;
				}
			}

			if(vehicleTask.getRelationTaskId() != null && commonSiteMemory.getTaskFromPipelineByTaskId(vehicleTask.getRelationTaskId()) != null){
				rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}]等待依赖任务[{}]开始执行!",currentTaskId,vehicleTask.getRelationTaskId());
				return true;
			}

			if(vehicleTask.getRelationFinishTaskId() != null){
				VehicleTask relationTask = commonSiteMemory.getTaskFromPipelineByTaskId(vehicleTask.getRelationFinishTaskId());
				if(relationTask == null){
					relationTask = commonSiteMemory.getTaskFromExecute(vehicleTask.getRelationFinishTaskId());
				}
				if(relationTask != null && !TaskStatus.Finished.equals(relationTask.getTaskStatus()) && !TaskStatus.Cancelled.equals(relationTask.getTaskStatus())){
					if(vehicleTask.getRelationTaskStep() == null){
						rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}]等待依赖任务[{}]完成!",currentTaskId,vehicleTask.getRelationFinishTaskId());
						return true;
					}else{
						Integer currentStep = relationTask.getCurrentStepId();
						Integer relationStep = vehicleTask.getRelationTaskStep();
						if(currentStep == null){
							currentStep = 0;
						}
						if(currentStep <= relationStep){
							rmsLogService.debug(commonSiteMemory.getSiteId(),"任务[{}]等待依赖任务[{}][{}]完成!",currentTaskId,vehicleTask.getRelationFinishTaskId(),relationStep);
							return true;
						}
					}
				}
			}
		}

		return false;
	}

	@Override
	public void finishTask(VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, CustomTask customTask) {
		Integer siteId = commonSiteMemory.getSiteId();
		String vehicleCode = vehicleTask.getCurrentVehicleCode();
		VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(Util.createId(vehicleTask.getSiteId(),vehicleTask.getVehicleModel(),vehicleCode));
		vehicleTask.setTaskStatus(TaskStatus.Finished);
		taskService.saveTaskHistory(vehicleTask);
		taskService.deleteTask(vehicleTask);

		commonSiteMemory.removeExecuteTaskParams(vehicleTask.getTaskId());
		targetLocationLockService.forceLockTargetCellUsingVehicle(vehicleInfo.getCurrentLocationId(),vehicleInfo);
		VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleTask.getVehicleModel());
		Vehicle vehicle = commonSiteMemory.getVehicleMap().get(vehicleInfo.getId());
		VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
		vehicleStatusService.goIntoVehicleStatusIdle(siteId,vehicleCode,vehicleInfo.getVehicleModel());
		//重车选择
		CustomEnd customEnd = customTask.getCustomEnd();
		commonSiteMemory.unlockStationArriveByTaskId(vehicleInfo.getId());
		commonSiteMemoryService.unLockLoadsByTaskId(vehicleTask.getTaskId(),commonSiteMemory);
		storageLockService.unlockStoreCellsByTaskId(siteId,vehicleTask.getTaskId());
		commonSiteMemoryService.unBindVehicle(vehicleCode,vehicleTask.getVehicleModel(),vehicleTask.getTaskId(),commonSiteMemory);
		commonSiteMemoryService.unlockCharger(vehicleTask.getChargerCode(),vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel(),commonSiteMemory);
		commonSiteMemory.unlockAreaByTask(vehicleTask.getTaskId(),vehicleInfo.getId());
		chargerService.updateChargerStatus(vehicleTask.getChargerCode(), ChargerStatusEnum.AVAILABLE);
		targetLocationLockService.unlockTargetLocationLockedByTask(siteId,vehicleTask.getTaskId(),null);
		trafficLockService.deleteTask(vehicleTask.getSiteId(),vehicleInfo.getId(),vehicleTask.getTaskId());
		verticleService.removeVerticle(siteId,vehicleTask.getTaskId());
		commonSiteMemory.fastRemoveTaskFormExecute(vehicleTask.getTaskId());
		commonSiteMemory.removeVehicleCustomTask(vehicleTask.getTaskId());
		commonSiteMemory.removeTaskCancelInfo(vehicleTask.getTaskId());
		sendTaskStatusChange(vehicleTask,TaskStatus.Finished);
		sendTaskEnd(vehicleTask.getTaskId(),vehicleTask.getOrderId(),commonSiteMemory);
		boolean isEmpty = vehicleStatusService.vehicleIsEmpty(siteId,vehicleCode,vehicleInfo.getVehicleModel());
		if(!isEmpty && !CollectionUtils.isEmpty(customEnd.getHeavyBackZone())){
			List<String> appointCodes = getBackCells(customEnd.getHeavyBackZone(),vehicleTask,commonSiteMemory);
			Map<String,Object> additional = vehicleInfo.getAdditional();
			if(additional == null){
				additional = new HashMap<>();
			}
			ResourceLeave resourceLeave = new ResourceLeave();
			resourceLeave.setItem(vehicleTask.getItem());
			resourceLeave.setBackZones(appointCodes);
			additional.put("leaveLoad",resourceLeave);
			vehicleInfo.setAdditional(additional);
			vehicleInfoRepository.save(vehicleInfo);
			commonSiteMemory.addLeaveLoad(vehicleCode,vehicleTask.getVehicleModel(),vehicleTask.getItem(),appointCodes);
		}else if(isEmpty){
			List<AppointResource> backZone = customEnd.getBackZone();
			if(!CollectionUtils.isEmpty(backZone)){
				List<String> appointCodes = getBackCells(backZone,vehicleTask,commonSiteMemory);
				commonSiteMemoryService.addLeaveVehicle(vehicleCode,vehicleTask.getVehicleModel(),vehicleTask.getItem(),appointCodes,commonSiteMemory);
			}
		}
		rmsLogService.debug(siteId,"任务[{}]结束,清除内存,当前内存数据是否已清除[{}]!",vehicleTask.getTaskId(),commonSiteMemory.getTaskFromExecute(vehicleTask.getTaskId()) == null);
	}

	@Override
	public List<String> getBackCells(List<AppointResource> backZone,VehicleTask vehicleTask,CommonSiteMemory commonSiteMemory){
		List<String> appointCodes = new ArrayList<>();
		for(AppointResource appointResource : backZone){
			if(appointResource != null && !CollectionUtils.isEmpty(appointResource.getCode())){
				String type = ReplaceUtil.getResourceType(appointResource,null,null,null,vehicleTask.getRequestParams(),vehicleTask.getActualTarget());
				if(type == null){
					continue;
				}
				List<String> codes = appointResource.getCode();
				if(codes != null){
					appointCodes.addAll(codes);
				}
			}
		}

		return appointCodes;
	}

	//任务变为wait
	@Override
	public void taskChangeWait(VehicleTask vehicleTask,Integer currentStepId,CustomWaitAction customWaitAction,CommonSiteMemory commonSiteMemory){
		//当前节点是等待节点完成
		VehicleWaitTask vehicleWaitTask = null;
		if(customWaitAction != null){
			vehicleWaitTask = customWaitAction.getVehicleWaitTask();
			if(vehicleWaitTask.getWaitTime() == null){
				vehicleWaitTask.setWaitTime((double)-1);
			}
		}
		Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleTask.getCurrentVehicleCode(),vehicleTask.getVehicleModel());
		VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(vehicleTask.getVehicleModel());
		VehicleStatusService vehicleStatusService = adapterVehicleService.getVehicleStatusService(vehicleModel.getAdapterType(vehicle));
		vehicleStatusService.goIntoVehicleStatusStandBy(vehicleTask.getSiteId(), vehicleTask.getCurrentVehicleCode(), vehicleTask.getVehicleModel(),vehicleWaitTask);
		vehicleTask.setCurrentStepId(currentStepId);
		vehicleTask.setTaskStatus(TaskStatus.Wait);
		vehicleTask.setVehicleWaitTask(vehicleWaitTask);
		taskService.saveTask(vehicleTask);
		sendTaskEnd(vehicleTask.getTaskId(),vehicleTask.getOrderId(),commonSiteMemory);
	}

	/**
	 * 查看是否可以使用小车
	 * @param siteId
	 * @param vehicleTask
	 * @param canUseVehicle
	 * @param appointVehicle
	 * @param commonSiteMemory
	 * @return
	 */
	protected ResultDTO checkCanUseVehicle(Integer siteId,VehicleTask vehicleTask,String canUseVehicle,String appointVehicle,CommonSiteMemory commonSiteMemory,boolean useWorkVehicle,Long waitVehicleOutTime,boolean workingVehicle,VehicleWorkStatusDTO vehicleWorkStatusDTO){
		return checkCanUseVehicle(siteId, vehicleTask, canUseVehicle, appointVehicle, commonSiteMemory, useWorkVehicle,false, waitVehicleOutTime,workingVehicle,vehicleWorkStatusDTO);
	}

	protected boolean checkCanUseWaitVehicle(VehicleWorkStatusDTO vehicleWorkStatusDTO, VehicleInfo vehicleInfo, CommonSiteMemory commonSiteMemory, Integer siteId, VehicleTask vehicleTask){
		boolean finishWait = false;

		boolean canUse = false;
		VehicleWaitTask vehicleWaitTask = vehicleWorkStatusDTO.getVehicleWaitTask();
		if(vehicleWaitTask == null){
			vehicleWaitTask = new VehicleWaitTask();
			List<String> loadCodes = new ArrayList<>();
			String loadType = null;
			for(Container container : vehicleInfo.getContainers()){
				if(container.getLoadUniqueId() != null){
					loadCodes.add(container.getLoadCode());
					loadType = container.getLoadType();
				}
			}
			if(!CollectionUtils.isEmpty(loadCodes)){
				List<TaskCriterion> taskCriterias = new ArrayList<>();
				TaskCriterion taskCriterion = new TaskCriterion();
				AppointResource appointResource = new AppointResource();
				appointResource.setParamType(loadType);
				appointResource.setCode(loadCodes);
				appointResource.setType(ParamType.LOAD.toString());
				taskCriterion.setAppointResources(Arrays.asList(appointResource));
				taskCriterias.add(taskCriterion);
				vehicleWaitTask.setTaskCriteria(taskCriterias);
			}
		}
		if(vehicleWaitTask != null){
			VehicleTask waitTask = commonSiteMemory.getTaskFromExecuteByVehicleCode(vehicleWorkStatusDTO.getVehicleCode(),vehicleWorkStatusDTO.getVehicleModel());
			List<TaskCriterion> taskCriterias = new ArrayList<>();
			if(!CollectionUtils.isEmpty(vehicleWaitTask.getTaskCriteria())){
				taskCriterias = vehicleWaitTask.getTaskCriteria();
			}else{
				if(vehicleWaitTask.getIsUseWaitDefault() == null || vehicleWaitTask.getIsUseWaitDefault()){
					if(vehicleTask.getAppointedVehicleUniqueId() == null){
						if(waitTask != null){
							List<Load> loads = commonSiteMemory.getLoadByTask(waitTask.getTaskId());
							if(!CollectionUtils.isEmpty(loads)){
								List<String> loadIds = loads.stream().map(Load::getLoadCode).collect(Collectors.toList());
								TaskCriterion taskCriterion = new TaskCriterion();
								AppointResource appointResource = new AppointResource();
								appointResource.setParamType(waitTask.getLoadType());
								appointResource.setCode(loadIds);
								appointResource.setType(ParamType.LOAD.toString());
								taskCriterion.setAppointResources(Arrays.asList(appointResource));
								taskCriterias.add(taskCriterion);
							}
						}else{
							List<String> loadCodes = new ArrayList<>();
							String loadType = null;
							for(Container container : vehicleInfo.getContainers()){
								if(container.getLoadUniqueId() != null){
									loadCodes.add(container.getLoadCode());
									loadType = container.getLoadType();
								}
							}
							if(!CollectionUtils.isEmpty(loadCodes)){
								TaskCriterion taskCriterion = new TaskCriterion();
								AppointResource appointResource = new AppointResource();
								appointResource.setParamType(loadType);
								appointResource.setCode(loadCodes);
								appointResource.setType(ParamType.LOAD.toString());
								taskCriterion.setAppointResources(Arrays.asList(appointResource));
								taskCriterias.add(taskCriterion);
							}
						}
					}
				}
			}

			CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
			if(customTask == null){
				return finishWait;
			}
			if(!CollectionUtils.isEmpty(taskCriterias)){
				Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
				for(TaskCriterion taskCriterion : taskCriterias){
					if(taskCriterion == null){
						continue;
					}
					List<String> vehicleTaskTypes = taskCriterion.getVehicleTaskTypes();
					List<AppointResource> appointResources = taskCriterion.getAppointResources();
					boolean waitType = false;
					if(CollectionUtils.isEmpty(vehicleTaskTypes) || vehicleTaskTypes.contains(vehicleTask.getCustomCode())){
						waitType = true;
					}
					if(CollectionUtils.isEmpty(appointResources) && waitType){
						canUse = true;
						break;
					}
					if(!CollectionUtils.isEmpty(appointResources) && waitType){
						List<AppointResource> taskResources = new ArrayList<>();
						for(CustomAction customAction : customTask.getCustomActions().values()){
							if(customAction.getTargetAction() == null){
								continue;
							}
							List<String> sort = sortFindResource(customAction.getTargetAction().getTarget(), vehicleTask,customAction.getName(),customAction.getCode(),customAction.getReplaceParams(),vehicleTask.getActualTarget(),new VehicleTaskPrepare());
							if(sort == null){
								continue;
							}
							taskResources.addAll(customAction.getTargetAction().getTarget().values());
						}
						if(customTask.getCustomWaits() != null){
							for(CustomWaitAction customWaitAction : customTask.getCustomWaits().values()){
								List<String> sort = sortFindResource(customWaitAction.getWaitTaskCell(), vehicleTask,customWaitAction.getName(),customWaitAction.getCode(),null,vehicleTask.getActualTarget(),new VehicleTaskPrepare());
								if(sort == null){
									continue;
								}
								taskResources.addAll(customWaitAction.getWaitTaskCell().values());
							}
						}
						if(customTask.getCustomPreActions() != null){
							for(CustomAction customAction : customTask.getCustomPreActions().values()){
								if(customAction.getTargetAction() == null){
									continue;
								}
								List<String> sort = sortFindResource(customAction.getTargetAction().getTarget(), vehicleTask,customAction.getName(),customAction.getCode(),null,vehicleTask.getActualTarget(),new VehicleTaskPrepare());
								if(sort == null){
									continue;
								}
								taskResources.addAll(customAction.getTargetAction().getTarget().values());
							}
						}
						for(AppointResource appointResource : appointResources){
							if(appointResource == null){
								continue;
							}
							Map<String,Object> requestParams = null;
							Map<String,Object> actualTarget = null;
							if(waitTask != null){
								requestParams = waitTask.getRequestParams();
								actualTarget = waitTask.getActualTarget();
							}
							String resourceType = getResourceType(appointResource,null,null,null,requestParams,actualTarget);
							if(resourceType == null || resourceType.contains("FROM")){
								continue;
							}
							List<String> canUseCodes;
							List<String> codes = appointResource.getCode();
							String resourceParamType = appointResource.getParamType();
							List<String> resultCodes = new ArrayList<>();
							if(codes != null){

								for(String code : codes){
									if(code.startsWith("@")){
										List<String> replyCodes = getActionCodes(null,requestParams,actualTarget,code);
										if(!CollectionUtils.isEmpty(replyCodes)){
											for(String replyCode : replyCodes){
												String resultCode = replyCode;
												if(resourceParamType != null && !replyCode.contains(resourceParamType)){
													resultCode = Util.createId(siteId,resourceParamType,replyCode);
												}
												resultCodes.add(resultCode);
											}
										}
									}else{
										if(appointResource.getParamType() != null && !code.contains(appointResource.getParamType())){
											code = Util.createId(siteId,appointResource.getParamType(),code);
										}
										resultCodes.add(code);
									}
								}
							}
							if(resourceType.contains(ParamType.GROUP.toString())){
								canUseCodes = commonSiteMemory.getCustomGroupCodes(resultCodes);
							}else{
								canUseCodes = resultCodes;
							}
							//车辆判定
							if(resourceType.contains(ParamType.VEHICLE.toString())){
								if(canUseCodes == null || canUseCodes.contains(vehicleInfo.getId())){
									canUse = true;
									break;
								}
							}

							//其他资源判定
							for(AppointResource taskResource : taskResources){
								if(taskResource == null){
									continue;
								}
								String taskResourceType = getResourceType(taskResource,null,null,null,vehicleTask.getRequestParams(),vehicleTask.getActualTarget());
								if(taskResourceType != null && (taskResourceType.equals(resourceType)
										|| (taskResource.getNeedFindTypes() != null && taskResource.getNeedFindTypes().contains(resourceType)))){
									String paramType = taskResource.getParamType();
									List<String> taskResourceCodes = taskResource.getCode();
									if(CollectionUtils.isEmpty(taskResourceCodes) && !taskResourceType.contains(ParamType.CELL.toString())){
										canUse = true;
										break;
									}
									List<String> useResourceCodes = new ArrayList<>();
									boolean flag = true;
									for(String taskResourceCode : taskResourceCodes){
										//系统变量的不参与
										if(taskResourceCode.contains("sys")){
											flag = false;
											break;
										}
										if(taskResourceCode.startsWith("@")){
											List<String> replyCodes = getActionCodes(null,vehicleTask.getRequestParams(),null,taskResourceCode);
											if(!CollectionUtils.isEmpty(replyCodes)){
												for(String replyCode : replyCodes){
													String code = replyCode;
													if(paramType != null && !replyCode.contains(paramType)){
														code = Util.createId(siteId,paramType,replyCode);
													}
													useResourceCodes.add(code);
												}
											}
										}else{
											String code = taskResourceCode;
											if(paramType != null && !taskResourceCode.contains(paramType)){
												code = Util.createId(siteId,paramType,taskResourceCode);
											}
											useResourceCodes.add(code);
										}
									}
									if(flag){
										if(CollectionUtils.isEmpty(useResourceCodes) || canUseCodes == null || useResourceCodes.containsAll(canUseCodes)){
											canUse = true;
											break;
										}else{
											if(taskResource.getNeedFindTypes() != null && taskResource.getNeedFindTypes().contains(ParamType.LOAD.toString())){
												List<String> findResourceCodes = new ArrayList<>();
												for(String code : useResourceCodes){
													if(taskResource.getType().equals(ParamType.CELL.toString())){
														String storageId = Util.createId(siteId, ParamType.GROUND,code);
														SysCell sysCell = layout.getSysCellMap().get(code);
														if(sysCell != null){
															String loadId = storageLockService.getLoadIdsInStorage(siteId,storageId,code,sysCell.getAreaCode());
															if(loadId != null){
																findResourceCodes.add(loadId);
															}else{
																//根据当前点找一下车
																VehicleInfo cellVehicle = commonSiteMemory.getVehicleInfoByLocationId(code);
																if(cellVehicle != null && cellVehicle.getId().equals(vehicleInfo.getId())){
																	if(!CollectionUtils.isEmpty(cellVehicle.getContainers())){
																		for(Container container : cellVehicle.getContainers()){
																			if(!StringUtils.isEmpty(container.getLoadUniqueId())){
																				findResourceCodes.add(container.getLoadUniqueId());
																			}
																		}
																	}
																}
															}
														}
													}
												}
												if(findResourceCodes.containsAll(canUseCodes)){
													canUse = true;
													break;
												}
											}

										}
									}
								}
							}
							if(canUse){
								break;
							}
						}
					}
					if(canUse){
						break;
					}
				}
			}else{
				//什么都没有就看有没有指定这个车
				if(vehicleInfo.getId().equals(vehicleTask.getAppointedVehicleUniqueId())) {
					canUse = true;
				}
			}
		}
		if(canUse){
			finishWait = true;
		}
		if(VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())){
			if(vehicleWaitTask.getVehicleCanCharge() != null && !vehicleWaitTask.getVehicleCanCharge()){
				finishWait = false;
			}else{
				finishWait = true;
			}
		}
		return finishWait;
	}

	/**
	 * 推送任务状态改变
	 *
	 * @param vehicleTask
	 */
	public void sendTaskStatusChange(VehicleTask vehicleTask, TaskStatus taskStatus) {
		taskService.sendTaskStatusChange(vehicleTask,taskStatus);
	}

	public VehicleStatusService vehicleStatusService(String vehicleAdapter){
		return adapterVehicleService.getVehicleStatusService(vehicleAdapter);
	}


	protected PathActionTask createStepTask(VehicleTask vehicleTask,String vehicleModel,String vehicleType,String mapId,Integer step){
		PathActionTask pathActionTask = new PathActionTask();
		pathActionTask.setSiteId(vehicleTask.getSiteId());
		pathActionTask.setClusterIndex(vehicleTask.getClusterIndex());
		pathActionTask.setVehicleType(vehicleType);
		pathActionTask.setVehicleModel(vehicleModel);
		pathActionTask.setVehicleCode(vehicleTask.getCurrentVehicleCode());
		pathActionTask.setStep(step);
		pathActionTask.setTaskId(vehicleTask.getTaskId());
		pathActionTask.setTaskStepId(vehicleTask.getTaskId()+Constant.HYPHEN+step);
		pathActionTask.setTaskStatus(vehicleTask.getTaskStatus());
		pathActionTask.setClusterIndex(vehicleTask.getClusterIndex());
		pathActionTask.setMatrixMapId(mapId);
		pathActionTask.setRouteMap(vehicleTask.getMapScopeCode());
		pathActionTask.setMapScopeCode(vehicleTask.getMapScopeCode());
		pathActionTask.setPriority(vehicleTask.getJobPriority());
		pathActionTask.setTargetLocationId(vehicleTask.getTargetLocationId());
		pathActionTask.setVehicleUniqueId(Util.createId(vehicleTask.getSiteId(),vehicleModel,vehicleTask.getCurrentVehicleCode()));
		//pathActionTask.setPathActions(emptyPathWithActions);

		pathActionTask.setCreateTime(LocalDateTime.now());
		pathActionTask.setUpdateTime(LocalDateTime.now());
		pathActionTask.setLastSendTime(System.currentTimeMillis());
		pathActionTask.setTargetLocationId(vehicleTask.getTargetLocationId());
		pathActionTask.setTaskType(vehicleTask.getVehicleTaskType());
		return pathActionTask;
	}



	protected boolean finishCharger(Integer siteId,String vehicleCode,String adapterType,String vehicleModel,String taskId,CommonSiteMemory commonSiteMemory,VehicleTaskPrepare vehicleTaskPrepare){
		VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
		VehicleChargeService vehicleAbstractChargeService = adapterVehicleService.getVehicleChargeService(adapterType);
		LockChargerValue lockChargerValue = commonSiteMemory.getChargerLockedByVehicleCode(vehicleCode,vehicleModel);
		String chargerId = null;
		if(lockChargerValue != null){
			chargerId = lockChargerValue.getChargerId();
		}
		String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
		//判断是否达到最小充电时间
		VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleModel);
		String chargingStrategyId = null;
		VehicleTask chargeTask = commonSiteMemory.getTaskFromExecute(currentTaskId);
		if(chargeTask == null){
			chargeTask = commonSiteMemory.getTaskFromPipelineByTaskId(currentTaskId);
		}
		if(chargeTask != null){
			chargingStrategyId = chargeTask.getChargingStrategyId();
		}
		if(chargingStrategyId == null){
			chargingStrategyId = Util.createId(siteId, "GLOBAL");
		}
		ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategyId);
		ChargingStrategy chargingStrategy = commonSiteMemory.getChargingStrategyById(chargingStrategyId);
		ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategyType);
		ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,currentTaskId);
		boolean chargeTimeIsArrived = true;
		if(chargeRecord == null){
			chargeTimeIsArrived = false;
		}else{
			chargeTimeIsArrived = chargeRecord.getStartChargingTime() != null && Duration.between(chargeRecord.getStartChargingTime(), LocalDateTime.now()).getSeconds() > chargingStrategyValue.getVehicleMinChargingTime();
		}
		if(!chargeTimeIsArrived){
			rmsLogService.trace(siteId,"小车[{}]充电未达到[{}]s，不能使用小车!", vehicleCode, chargingStrategyValue.getVehicleMinChargingTime());
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseChargerVehicle_limitChargeTime,MessageConstant.platform_task_failed_canNotUseChargerVehicle_limitChargeTime,vehicleCode,String.valueOf(chargingStrategyValue.getVehicleMinChargingTime()));
			taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,taskId,Util.createId(siteId,adapterType,vehicleCode),vehicleTaskPrepare);
			return false;
		}
		if(commonSiteMemory.getCancelTaskMap().containsKey(currentTaskId)){
			rmsLogService.debug(siteId,"任务[{}]无法使用充电小车[{}]，充电小车当前正在取消充电任务[{}]!",taskId,vehicleCode,currentTaskId);
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotUseChargerVehicle_isRunning,MessageConstant.platform_task_failed_canNotUseChargerVehicle_isRunning,vehicleCode);
			taskFailedReasonService.saveVehicleTaskPrepare(commonSiteMemory,taskId,Util.createId(siteId,adapterType,vehicleCode),vehicleTaskPrepare);
			return false;
		}
		boolean flag = vehicleAbstractChargeService.interruptChargerTask(commonSiteMemory.getSiteId(), vehicleCode, vehicleModel, chargerId, taskId);
		if (flag){
			//结束充电任务
			rmsLogService.info(siteId, "vehicle:[{}]充电任务:[{}]执行过程中被taskId:[{}]强制中断", vehicleCode, currentTaskId, taskId);
			chargeRecordService.recordChargeFinish(siteId,currentTaskId, MessageConstant.PLATFORM_CHARGERECORD_FINISHREASON_FORCEINTERRUPT, vehicleInfo);
		}

		return flag;
	}

	/**
	 * 保存任务路径行走记录
	 * @param pathActionTask
	 * @param step
	 * @param isForce
	 */
	@Override
	public void saveTaskPathHistory(PathActionTask pathActionTask,
									String actionCode, String actionName,
									String taskId, Integer siteId,
									Integer step, boolean isForce){
		if(pathActionTask == null){
			return;
		}
//		Optional<VehicleTaskPathHistory> taskPathHistory = taskPathHistoryRepository.findById(taskId);
//		VehicleTaskPathHistory vehicleTaskPathHistory = new VehicleTaskPathHistory();
//		if(taskPathHistory.isPresent()){
//			vehicleTaskPathHistory = taskPathHistory.get();
//		}
//		vehicleTaskPathHistory.setTaskId(taskId);
//		vehicleTaskPathHistory.setSiteId(siteId);
//		vehicleTaskPathHistory.setVehicleUniqueId(pathActionTask.getVehicleUniqueId());
//		Map<String,Map<String,PathActionHistory>> pathActionHistories = vehicleTaskPathHistory.getPathActions();
//		if(pathActionHistories == null){
//			pathActionHistories = new HashMap<>();
//		}
//		Map<String,PathActionHistory> pathActionHistoryMap = null;
//		if(!CollectionUtils.isEmpty(pathActionHistories)){
//			pathActionHistoryMap = pathActionHistories.get(String.valueOf(step));
//		}
//		if(pathActionHistoryMap == null){
//			pathActionHistoryMap = new HashMap<>();
//		}
//		PathActionHistory pathActionHistory = pathActionHistoryMap.get(actionCode);
//
//		if(pathActionHistory == null){
//			pathActionHistory = new PathActionHistory();
//		}
//		List<OrderNode> orderNodes = pathActionHistory.getOrderNodes();
//		if(orderNodes == null){
//			orderNodes = new ArrayList<>();
//		}
//		List<OrderEdge> orderEdges = pathActionHistory.getOrderEdges();
//		if(orderEdges == null){
//			orderEdges = new ArrayList<>();
//		}
//		for(int i = 0;i < pathActionTask.getOrderNodes().size();i++){
//			OrderNode orderNode = pathActionTask.getOrderNodes().get(i);
//			if(!orderNode.isReleased()){
//				break;
//			}
//
//
//			if(i == 0){
//				pathActionHistory.setExecuteLocation(orderNode.getNodePosition().getLocationId());
//
//				//看下上一个重算的点是否是当前点是的话记录次数
//				if(!CollectionUtils.isEmpty(orderNodes)){
//					OrderNode lastOrderNode = orderNodes.get(orderNodes.size()-1);
//					if(lastOrderNode.getNodeId().equals(orderNode.getNodeId())){
//						Map<String,VehicleAction> vehicleActionMap = lastOrderNode.getCellEventAction();
//						if(vehicleActionMap == null){
//							vehicleActionMap = new HashMap<>();
//						}
//						if(!CollectionUtils.isEmpty(lastOrderNode.getCellEventAction()) && lastOrderNode.getCellEventAction().get("ReExecute") != null){
//							VehicleAction vehicleAction = lastOrderNode.getCellEventAction().get("ReExecute");
//							ActionParameter actionParameter = vehicleAction.getActionParameters().get(0);
//							Integer reExecuteCount = Integer.parseInt(actionParameter.getValue());
//							actionParameter.setValue(String.valueOf(reExecuteCount+1));
//							vehicleActionMap.put("ReExecute",vehicleAction);
//						}else{
//							VehicleAction vehicleAction = new VehicleAction();
//							vehicleAction.setActionId("ReExecute");
//							vehicleAction.setActionType("ReExecute");
//							ActionParameter actionParameter = new ActionParameter();
//							actionParameter.setValue("1");
//							actionParameter.setKey("reExecuteCount");
//							vehicleAction.setActionParameters(Arrays.asList(actionParameter));
//							vehicleActionMap.put("ReExecute",vehicleAction);
//						}
//						lastOrderNode.setCellEventAction(vehicleActionMap);
//						orderNodes.set(orderNodes.size()-1,lastOrderNode);
//						continue;
//					}
//
//				}
//			}
//			orderNodes.add(orderNode);
//			if(i > 0){
//				OrderEdge orderEdge = pathActionTask.getOrderEdges().get(i-1);
//				orderEdges.add(orderEdge);
//			}
//			if(!ActionState.FINISHED.equals(orderNode.getActionState())){
//				break;
//			}
//		}
//		pathActionHistory.setOrderNodes(orderNodes);
//		pathActionHistory.setOrderEdges(orderEdges);
//		pathActionHistory.setTimeStamp(System.currentTimeMillis());
//
//		pathActionHistoryMap.put(actionCode,pathActionHistory);
//		pathActionHistories.put(String.valueOf(step),pathActionHistoryMap);
//		vehicleTaskPathHistory.setPathActions(pathActionHistories);
//
//		//小于5M的或者强制记录
//		if(vehicleTaskPathHistory.toString().getBytes().length<=5*1024*1024 || isForce){
//			taskPathHistoryRepository.save(vehicleTaskPathHistory);
//		}
	}

	/**
	 * 检测资源依赖并排序
	 * @param appointResourceMap
	 * @param vehicleTask
	 * @param
	 * @param actionName
	 * @param actionCode
	 * @param replaceParam
	 * @param appointTargetMap
	 * @return
	 */
	@Override
	public List<String> sortFindResource(Map<String,AppointResource> appointResourceMap,VehicleTask vehicleTask,String actionName,String actionCode,Map<String,Object> replaceParam,Map<String,Object> appointTargetMap,VehicleTaskPrepare vehicleTaskPrepare){
		AppointResource target = appointResourceMap.get(ParamType.TARGET.toString());
		AppointResource load = appointResourceMap.get(ParamType.LOAD.toString());
		AppointResource storage = appointResourceMap.get(ParamType.STORE.toString());
		String targetType = getResourceType(target,null,null,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
		//先找目标
		if(targetType == null){
			rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]可用资源未提供资源类型!",vehicleTask.getTaskId(),actionCode);
			vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noTargetResource,MessageConstant.platform_task_failed_noTargetResource,actionCode);
			return null;
		}
		String loadType = null;
		String storageType= null;
		if(load != null){
			loadType = getResourceType(load,null,null,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
			if(loadType == null){
				rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]载具可用资源未提供资源类型!",vehicleTask.getTaskId(),actionCode);
				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noLoadResourceType,MessageConstant.platform_task_failed_noLoadResourceType,actionCode);
				return null;
			}
		}
		if(storage != null){
			storageType = getResourceType(storage,null,null,replaceParam,vehicleTask.getRequestParams(),appointTargetMap);
			if(storageType == null){
				rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]储位可用资源未提供资源类型!",vehicleTask.getTaskId(),actionCode);
				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noStorageResourceType,MessageConstant.platform_task_failed_noStorageResourceType,actionCode);
				return null;
			}
		}

		String targetString = ParamType.TARGET.toString();
		String loadString = ParamType.LOAD.toString();
		String storageString = ParamType.STORE.toString();
		List<String> compare = new ArrayList<>();
		Map<String,String> resourceSort = new HashMap<>();
		if(targetType.contains(loadString) || targetType.contains(storageString)){
			if(targetType.contains(loadString)){
				if(load == null){
					rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置载具!",vehicleTask.getTaskId(),actionCode);
					vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noLoadResource,MessageConstant.platform_task_failed_noLoadResource,actionCode);
					return null;
				}
				List<String> findTypes = load.getNeedFindTypes();
				if(findTypes == null){
					findTypes = new ArrayList<>();
				}
				if(!findTypes.contains(targetString)){
					findTypes.add(targetString);
				}
				load.setNeedFindTypes(findTypes);
				resourceSort.put(targetString,loadString);
			}
			if(targetType.contains(storageString)){
				if(storage == null){
					rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置储位!",vehicleTask.getTaskId(),actionCode);
					vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noStorageResource,MessageConstant.platform_task_failed_noStorageResource,actionCode);
					return null;
				}
				List<String> findTypes = storage.getNeedFindTypes();
				if(findTypes == null){
					findTypes = new ArrayList<>();
				}
				if(!findTypes.contains(targetString)){
					findTypes.add(targetString);
				}
				storage.setNeedFindTypes(findTypes);
				resourceSort.put(targetString,storageString);
			}

		}
		compare.add(targetString);
		if(loadType != null){
			if(loadType.contains(storageString) || loadType.contains(targetString)){
				if(loadType.contains(storageString)){
					if(storage == null){
						rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置储位!",vehicleTask.getTaskId(),actionCode);
						vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noStorageResource,MessageConstant.platform_task_failed_noStorageResource,actionCode);
						return null;
					}
					List<String> findTypes = storage.getNeedFindTypes();
					if(findTypes == null){
						findTypes = new ArrayList<>();
					}
					if(!findTypes.contains(loadString)){
						findTypes.add(loadString);
					}
					if(!CollectionUtils.isEmpty(load.getNeedFindTypes())){
						findTypes.addAll(load.getNeedFindTypes());
					}
					storage.setNeedFindTypes(findTypes);
					resourceSort.put(loadString,storageString);
				}
				if(loadType.contains(targetString)){
					List<String> findTypes = target.getNeedFindTypes();
					if(findTypes == null){
						findTypes = new ArrayList<>();
					}
					if(!findTypes.contains(loadString)){
						findTypes.add(loadString);
					}
					if(!CollectionUtils.isEmpty(load.getNeedFindTypes())){
						findTypes.addAll(load.getNeedFindTypes());
					}
					target.setNeedFindTypes(findTypes);
					resourceSort.put(loadString,targetString);
				}

			}else{
				if(!targetType.contains(loadString) && (storageType == null || !storageType.contains(loadString))){
					vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotKownToLoadOrTarget,MessageConstant.platform_task_failed_canNotKownToLoadOrTarget,actionCode);
					return null;
				}
			}
			compare.add(loadString);
		}
		if(storageType != null){
			if(storageType.contains(loadString) || storageType.contains(targetString)){
				if(storageType.contains(loadString)){
					if(load == null){
						rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]资源未配置载具!",vehicleTask.getTaskId(),actionCode);
						vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_noLoadResource,MessageConstant.platform_task_failed_noLoadResource,actionCode);
						return null;
					}
					List<String> findTypes = load.getNeedFindTypes();
					if(findTypes == null){
						findTypes = new ArrayList<>();
					}
					if(!findTypes.contains(storageString)){
						findTypes.add(storageString);
					}
					if(!CollectionUtils.isEmpty(storage.getNeedFindTypes())){
						findTypes.addAll(storage.getNeedFindTypes());
					}
					load.setNeedFindTypes(findTypes);
					resourceSort.put(storageString,loadString);
				}
				if(storageType.contains(targetString)){
					List<String> findTypes = target.getNeedFindTypes();
					if(findTypes == null){
						findTypes = new ArrayList<>();
					}
					if(!findTypes.contains(storageString)){
						findTypes.add(storageString);
					}
					if(!CollectionUtils.isEmpty(storage.getNeedFindTypes())){
						findTypes.addAll(storage.getNeedFindTypes());
					}
					target.setNeedFindTypes(findTypes);
					resourceSort.put(storageString,targetString);
				}

			}else{
				if(!targetType.contains(storageString) && (loadType == null || !loadType.contains(storageString))){
					vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_canNotKownToStorageOrTarget,MessageConstant.platform_task_failed_canNotKownToStorageOrTarget,actionCode);
					return null;
				}
			}
			compare.add(storageString);
		}
		//依赖链子
		for(Map.Entry<String,String> sort : resourceSort.entrySet()){
			String key = sort.getKey();
			String value = sort.getValue();
			String valueRely = resourceSort.get(value);
			if(valueRely != null && (valueRely.equals(value) || valueRely.equals(key))){
				//出现依赖死循环
				rmsLogService.error(vehicleTask.getSiteId(),"任务[{}]寻找节点[{}]可用资源时出现依赖死循环!",vehicleTask.getTaskId(),actionCode);
				vehicleTaskPrepare.setFailedReasons(MessageConstant.platform_task_failed_endlessLoop,MessageConstant.platform_task_failed_endlessLoop,actionCode);
				return null;
			}

			int valueIndex = compare.indexOf(value);
			int keyIndex = compare.indexOf(key);
			compare.set(keyIndex,value);
			compare.set(valueIndex,key);
			if(valueRely != null){
				valueIndex = compare.indexOf(value);
				int valeRelyIndex = compare.indexOf(valueRely);
				compare.set(valueIndex,valueRely);
				compare.set(valeRelyIndex,value);
			}

		}
		return compare;
	}

	/**
	 * 获取资源类型
	 * @param targetResource
	 * @param stepResourceType
	 * @param paramKey
	 * @param replaceParam
	 * @param requestParam
	 * @param appointTargetMap
	 * @return
	 */
	protected String getResourceType(AppointResource targetResource,String stepResourceType,String paramKey,Map<String,Object> replaceParam,Map<String,Object> requestParam,Map<String,Object> appointTargetMap){
		return ReplaceUtil.getResourceType(targetResource, stepResourceType, paramKey, replaceParam, requestParam, appointTargetMap);
	}

	protected List<String> getActionCodes(Map<String,Object> replaceParam,Map<String,Object> requestParams,Map<String,Object> appointTargetMap,String paramCode){
		return ReplaceUtil.getActionCodes(replaceParam,requestParams,appointTargetMap,paramCode);
	}

	/**
	 * 检测是否需要执行前置任务
	 * @param customCheckParam
	 * @param replaceParams
	 * @param requestParams
	 * @param actualTarget
	 * @return
	 */
	@Override
	public boolean needRunPreAction(CustomCheckParam customCheckParam,Map<String,Object> replaceParams,Map<String,Object> requestParams,Map<String,Object> actualTarget){
		String leftParam = customCheckParam.getLeftParam();
		String rightParam = customCheckParam.getRightParam();
		String expression = customCheckParam.getExpression();
		boolean check = false;
		if(expression != null){
			String left = null;
			String right = null;
			if(leftParam != null && !leftParam.equals("null")){
				if(!leftParam.contains("@")){
					leftParam = "@"+leftParam;
				}
				List<String> codes = getActionCodes(replaceParams,requestParams,actualTarget,leftParam);
				if(!CollectionUtils.isEmpty(codes)){
					left = codes.get(0);
				}else{
					left = customCheckParam.getLeftParam();
				}
			}
			if(rightParam != null && !rightParam.equals("null")){
				if(!rightParam.contains("@")){
					rightParam = "@"+rightParam;
				}
				List<String> codes = getActionCodes(replaceParams,requestParams,actualTarget,rightParam);
				if(!CollectionUtils.isEmpty(codes)){
					right = codes.get(0);
				}else{
					right = customCheckParam.getRightParam();
				}
			}

			if(left != null){
				check = left.equals(right);
			}else if(right != null){
				check = false;
			}else{
				check = true;
			}

			if(expression.equals("!=")){
				check = !check;
			}else if(expression.equals("==")){

			}else{
				//todo 可能是需要调用方法

			}
		}
		return check;
	}

	@Override
	public Map<String,VehicleScore> findCustomTaskCanUseVehicle(VehicleTask vehicleTask, CustomTask customTask, CommonSiteMemory commonSiteMemory) {
		//自定义任务加小车
		Map<String,Object> requestParams = vehicleTask.getRequestParams();
		Integer siteId = commonSiteMemory.getSiteId();
		Map<String,VehicleScore> vehicleUniqueIds = new HashMap<>();
		TaskHoursStrategy taskHoursStrategy = commonSiteMemory.getCurrentTaskStrategy();
		Long priorityCoefficient = taskHoursStrategy.getTaskBaseStrategyValue().getPriorityCoefficient();
		AppointResource appointResource = customTask.getCustomStart().getVehicle();
		Map<String, CustomAction> customActions = customTask.getCustomActions();
		//指定了小车
		String typeCode = null;
		if(appointResource.getParamType() != null) {
			if(appointResource.getParamType().startsWith("@")){
				List<String> codes = ReplaceUtil.getParamValue(appointResource.getParamType(),requestParams);
				if(!CollectionUtils.isEmpty(codes)){
					typeCode = codes.get(0);
				}
			}else{
				typeCode = appointResource.getParamType();
			}
		}
		String type = ReplaceUtil.getResourceType(appointResource,null,null,null,requestParams,null);
		if(type != null && !CollectionUtils.isEmpty(appointResource.getCode())){
			if(ParamType.VEHICLE.toString().equals(type)){
				for(String code : appointResource.getCode()){
					if(code.startsWith("@")){
						List<String> codes = ReplaceUtil.getParamValue(code,requestParams);
						if(!CollectionUtils.isEmpty(codes)){
							for(String vehicle : codes){
								String vehicleUniqueId = vehicle;
								if(typeCode != null && !vehicleUniqueId.contains(typeCode)){
									vehicleUniqueId = Util.createId(siteId,typeCode,vehicle);
								}
								VehicleScore vehicleScore = new VehicleScore(vehicleUniqueId);
								vehicleUniqueIds.put(vehicleUniqueId,vehicleScore);
							}
						}
					}else{
						if(typeCode != null && !code.contains(typeCode)){
							String id = Util.createId(siteId,typeCode,code);
							VehicleScore vehicleScore = new VehicleScore(id);
							vehicleUniqueIds.put(id,vehicleScore);
						}else{
							VehicleScore vehicleScore = new VehicleScore(code);
							vehicleUniqueIds.put(code,vehicleScore);
						}
					}
				}
				if(CollectionUtils.isEmpty(vehicleUniqueIds)){
					if(typeCode != null){
						//未传入小车，使用所有小车
						for(Vehicle vehicle : commonSiteMemory.getVehicleMap().values()){
							if(vehicle.getSiteId() != null && vehicle.getSiteId().equals(siteId) && vehicle.getVehicleModel().equals(typeCode)){
								VehicleScore vehicleScore = new VehicleScore(vehicle.getId());
								vehicleUniqueIds.put(vehicle.getId(),vehicleScore);
							}
						}
					}else{
						vehicleUniqueIds = findVehicleByGroup(customActions,requestParams,commonSiteMemory,customTask,priorityCoefficient);
					}
				}
			}else if(type.contains(ParamType.GROUP.toString())){
				for(String code : appointResource.getCode()){
					if(code.startsWith("@")){
						List<String> codes = ReplaceUtil.getParamValue(code,requestParams);
						if(!CollectionUtils.isEmpty(codes)){
							for(String group : codes){
								ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(group);
								vehicleUniqueIds.putAll(getVehicleGroupScore(resourceGroup,priorityCoefficient));
							}
						}else{
							//要求是小车组
							List<ResourceGroup> resourceGroups = commonSiteMemory.getCustomGroupsByType(ParamType.VEHICLE.toString());
							if(CollectionUtils.isEmpty(resourceGroups)){
								throw new RMSException(ResultCode.FAILED.getCode(), "无法创建自定义任务[{}],任务要求小车组执行,当前未有小车组",customTask.getCode());
							}else{
								for(ResourceGroup resourceGroup : resourceGroups){
									vehicleUniqueIds.putAll(getVehicleGroupScore(resourceGroup,priorityCoefficient));
								}
							}
						}
					}else{
						ResourceGroup resourceGroup = commonSiteMemory.getResourceGroupMap().get(code);
						vehicleUniqueIds.putAll(getVehicleGroupScore(resourceGroup,priorityCoefficient));
					}
				}
			}
		}else if(appointResource != null && appointResource.getParamType() != null){
			//指定了小车类型
			for(Vehicle vehicle : commonSiteMemory.getVehicleMap().values()){
				if(vehicle.getSiteId() != null && vehicle.getSiteId().equals(siteId) && vehicle.getVehicleModel().equals(typeCode)){
					VehicleScore vehicleScore = new VehicleScore(vehicle.getId());
					vehicleUniqueIds.put(vehicle.getId(),vehicleScore);
				}
			}
		}else if(appointResource != null && type != null && type.contains(ParamType.GROUP.toString())){
			//要求是小车组
			List<ResourceGroup> resourceGroups = commonSiteMemory.getCustomGroupsByType(ParamType.VEHICLE.toString());
			if(CollectionUtils.isEmpty(resourceGroups)){
				throw new RMSException(ResultCode.FAILED.getCode(), "无法创建自定义任务[{}],任务要求小车组执行,当前未有小车组",customTask.getCode());
			}else{
				for(ResourceGroup resourceGroup : resourceGroups){
					vehicleUniqueIds.putAll(getVehicleGroupScore(resourceGroup,priorityCoefficient));
				}
			}
		}else{
			//自动分车
			vehicleUniqueIds = findVehicleByGroup(customActions,requestParams,commonSiteMemory,customTask,priorityCoefficient);
		}
		return vehicleUniqueIds;
	}

	public Map<String,VehicleScore> getVehicleGroupScore(ResourceGroup resourceGroup,Long priorityCoefficient){
		Map<String,VehicleScore> vehicleScoreMap = new HashMap<>();
		if(resourceGroup != null && resourceGroup.getMembers() != null){
			List<String> members = resourceGroup.getMembers();
			boolean priority = resourceGroup.getSortType() == null || SortType.Priority.equals(resourceGroup.getSortType());
			for(int i = 0;i < members.size();i++){
				String member = members.get(i);
				double score = 0;
				if(priority){
					score = (members.size()-i)*priorityCoefficient;
				}
				VehicleScore vehicleScore = new VehicleScore(member,score,!priority);
				vehicleScoreMap.put(member,vehicleScore);
			}
		}
		return vehicleScoreMap;
	}

	/**
	 *
	 * @param customActions
	 * @param requestParams
	 * @param commonSiteMemory
	 * @param customTask
	 * @return
	 */
	private Map<String,VehicleScore> findVehicleByGroup(Map<String,CustomAction> customActions,Map<String,Object> requestParams,CommonSiteMemory commonSiteMemory,CustomTask customTask,Long priorityCoefficient){
		Map<String,VehicleScore> vehicleUniqueIds = new HashMap<>();
		Set<String> keys = new HashSet<>();
		for(Map.Entry<String,CustomAction> actionEntry : customActions.entrySet()){
			CustomAction customAction = actionEntry.getValue();
			if(customAction.getSkip()){
				continue;
			}
			if(customAction.getTargetAction() == null){
				continue;
			}
			for(Map.Entry<String,AppointResource> target : customAction.getTargetAction().getTarget().entrySet()){
				String key = target.getKey();
				AppointResource resource = target.getValue();
				if(resource != null){
					String resourceType = ReplaceUtil.getResourceType(resource,null,null,null,requestParams,null);
					if(resourceType != null && resourceType.contains(ParamType.GROUP.toString()) && !CollectionUtils.isEmpty(resource.getCode())){
						for(String code : resource.getCode()){
							if(code.startsWith("@")){
								List<String> results = ReplaceUtil.getActionCodes(null,requestParams,null,code);
								if(!CollectionUtils.isEmpty(results)){
									keys.addAll(results);
								}
							}else{
								keys.add(code);
							}
						}
					}else if(customTask.getCustomStart().getFindVehicleByLoad() != null && customTask.getCustomStart().getFindVehicleByLoad() && key.equals(ParamType.LOAD.toString())){
						if(resourceType != null && resourceType.equals(ParamType.LOAD.toString())){
							if(!CollectionUtils.isEmpty(resource.getCode())){
								String paramType = resource.getParamType();
								Set<String> loadIds = new HashSet<>();
								for(String code : resource.getCode()){
									if(code.startsWith("@")){
										List<String> results = ReplaceUtil.getActionCodes(null,requestParams,null,code);
										if(!CollectionUtils.isEmpty(results)){
											for(String result : results){
												if(paramType != null && !result.contains(paramType)){
													String id = Util.createId(commonSiteMemory.getSiteId(),paramType,result);
													loadIds.add(id);
												}else{
													loadIds.add(result);
												}
											}
										}
									}else{
										if(paramType != null && !code.contains(paramType)){
											String id = Util.createId(commonSiteMemory.getSiteId(),paramType,code);
											loadIds.add(id);
										}else{
											loadIds.add(code);
										}
									}
								}
								List<ResourceGroup> results = commonSiteMemory.getCustomGroupsByMapIdAndResourceCode(loadIds);
								if(!CollectionUtils.isEmpty(results)){
									keys.addAll(results.stream().map(ResourceGroup::getCode).collect(Collectors.toList()));
								}
							}
						}
					}
				}
			}

		}
		if(!CollectionUtils.isEmpty(keys)){
			List<ResourceGroup> vehicleGroup = commonSiteMemory.getPrimaryBindResourceGroupMembers(new ArrayList<>(keys),ParamType.VEHICLE.toString());
			if(!CollectionUtils.isEmpty(vehicleGroup)){
				for(ResourceGroup resourceGroup : vehicleGroup){
					vehicleUniqueIds.putAll(getVehicleGroupScore(resourceGroup,priorityCoefficient));
				}
			}
		}
		if(CollectionUtils.isEmpty(vehicleUniqueIds)){
			for(Vehicle vehicle : commonSiteMemory.getVehicleMap().values()){
				if(vehicle.getSiteId() != null && vehicle.getSiteId().equals(commonSiteMemory.getSiteId())){
					VehicleScore vehicleScore = new VehicleScore(vehicle.getId());
					vehicleUniqueIds.put(vehicle.getId(),vehicleScore);
				}
			}
		}
		return vehicleUniqueIds;
	}

	public void sendTaskEnd(String taskId,String customTaskCode,CommonSiteMemory commonSiteMemory){
		if(customTaskCode == null){
			return;
		}
		StationTask stationTask = commonSiteMemory.getStationTaskMap().get(customTaskCode);
		if(stationTask != null){
			Integer currentStep = stationTask.getCurrentStep();
			if(currentStep == null){
				currentStep = 0;
			}
			//查看当前step任务是否是这个小车任务
			boolean flag = false;
			for(Map.Entry<String,String> vehicleTaskIds : stationTask.getTaskIds().entrySet()){
				String key = vehicleTaskIds.getKey();
				String value = vehicleTaskIds.getValue();
				if(key.contains("-"+currentStep) && taskId.equals(value)){
					flag = true;
					break;
				}
			}
			if(flag){
				//查看当前step执行的任务是否有while
				StationProxy stationProxy = stationService.getStationProxiesByStationCode(commonSiteMemory.getSiteId(),stationTask.getStationCode());
				List<StationProxyTask> stationProxies = stationProxy.getStationProxyTasks();
				StationProxyTask stationProxyTask = stationProxies.get(currentStep);
				if(stationProxyTask.getIsSendNext() != null && stationProxyTask.getIsSendNext() && CollectionUtils.isEmpty(stationProxyTask.getWhileExpression())){
					if(currentStep + 1 >= stationProxies.size()){
						stationTask.setCurrentStep(currentStep+1);
					}
					return;
				}
				boolean nextStep = true;
				List<String> whileExpressions = stationProxyTask.getWhileExpression();
				if(!CollectionUtils.isEmpty(whileExpressions)){
					for(String whileExpression : whileExpressions){
						Map<String, Object> expressionParams = new HashMap<>(stationTask.getParams());
						if(stationProxyTask.getParams() != null){
							expressionParams.putAll(stationProxyTask.getParams());
						}
						expressionParams.put("siteId",commonSiteMemory.getSiteId());
						expressionParams.put("stationTaskId",stationTask.getId());
						if(!stationService.checkExpression(stationProxy.getStationType(),whileExpression,expressionParams)){
							nextStep = false;
							break;
						}
					}
				}
				int step = currentStep;
				if(nextStep){
					step = step+1;
				}
				stationTask.setCurrentStep(step);
				stationTask.setExecute(false);
			}
		}
		TaskOrder taskOrder = commonSiteMemory.getExecuteTaskOrder(customTaskCode);
		if(taskOrder != null){
			Integer currentStep = taskOrder.getCurrentStep();
			if(currentStep == null){
				currentStep = 0;
			}
			if(currentStep < taskOrder.getTaskIds().size()){
				String vehicleTaskId = taskOrder.getTaskIds().get(currentStep);
				if(vehicleTaskId.equals(taskId)){
					taskOrder.setCurrentStep(currentStep+1);
					taskOrder.setExecute(false);
				}
			}
		}
	}

	/**
	 * 任务失败
	 * @param actionCode
	 * @param vehicleTask
	 * @param vehicleInfo
	 * @param name
	 * @param key
	 * @param arguments
	 */
	protected void buildPathFailed(String actionCode,VehicleTask vehicleTask,VehicleInfo vehicleInfo,String name,String key,String... arguments){
		boolean recoverTaskFailedLog = formTemplateService.getParamValue(vehicleTask.getSiteId(), "All", "recoverTaskFailedLog", false);
		if(recoverTaskFailedLog){
			Integer siteId = vehicleTask.getSiteId();
			String taskId = vehicleTask.getTaskId();
			String vehicleCode = vehicleTask.getCurrentVehicleCode();
			String locationId = vehicleInfo.getCurrentLocationId();
			String logId = vehicleInfo.getId();
			Integer step = vehicleTask.getCurrentStepId();
			if(step == null){
				step = 0;
			}
			List<TaskLog> taskLogs = taskLogRepository.findAllBySiteIdAndTaskIdAndLogNameAndLogIdAndVehicleCode(siteId,taskId,name,logId,vehicleCode);
			TaskLog taskLog = new TaskLog();
			if(!CollectionUtils.isEmpty(taskLogs)){
				for(TaskLog log : taskLogs){
					List<AdditionalInfo> detail = log.getDetail();
					if(!CollectionUtils.isEmpty(detail)){
						Integer finalStep = step;
						long count = detail.stream().filter(additionalInfo -> {
							if("step".equals(additionalInfo.getKey())
									&& String.valueOf(finalStep).equals(additionalInfo.getValue())){
								return true;
							}
							return "actionCode".equals(additionalInfo.getKey()) && actionCode.equals(additionalInfo.getValue());
						}).count();
						if(count >= 2){
							taskLog = log;
							break;
						}
					}
				}
			}
			if(StringUtils.isEmpty(taskLog.getId())){
				//当前是新增
				taskLog.setSiteId(siteId);
				taskLog.setTaskId(taskId);
				taskLog.setVehicleCode(vehicleCode);
				taskLog.setVehicleType(vehicleInfo.getVehicleType());
				taskLog.setVehicleModel(vehicleInfo.getVehicleModel());
				taskLog.setLocationId(locationId);
				taskLog.setLogType(LogType.SYSTEM);
				taskLog.setLogLevel(LogLevel.INFO);
				taskLog.setLogId(logId);
				taskLog.setLogName(name);
				List<AdditionalInfo> additionalInfos = new ArrayList<>();
				AdditionalInfo additionalInfo = new AdditionalInfo();
				additionalInfo.setKey("step");
				additionalInfo.setValue(String.valueOf(step));
				additionalInfos.add(additionalInfo);
				AdditionalInfo count = new AdditionalInfo();
				count.setKey("count");
				additionalInfos.add(count);
				AdditionalInfo action = new AdditionalInfo();
				action.setKey("actionCode");
				action.setValue(actionCode);
				additionalInfos.add(action);
				taskLog.setDetail(additionalInfos);
				taskLog.setDescription(key);
				taskLog.setOperator("system");
				taskLog.setArguments(arguments);
			}
			List<AdditionalInfo> additionalInfos = taskLog.getDetail();
			for(AdditionalInfo additionalInfo : additionalInfos){
				if("count".equals(additionalInfo.getKey())){
					String count = additionalInfo.getValue();
					if(StringUtils.isEmpty(count)){
						count = "0";
					}
					additionalInfo.setValue(String.valueOf(Integer.parseInt(count)+1));
					break;
				}
			}
			taskLog.setUpdateTime(LocalDateTime.now());
			taskLogRepository.save(taskLog);
		}
	}

}
