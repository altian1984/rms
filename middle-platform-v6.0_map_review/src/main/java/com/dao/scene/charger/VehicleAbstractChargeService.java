package com.dao.scene.charger;

import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertType;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.charger.entity.ChargeRecord;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.entity.ChargingStrategyValue;
import com.dao.charger.service.ChargeRecordService;
import com.dao.charger.service.ChargerService;
import com.dao.charger.service.IdleHoursStrategyService;
import com.dao.entity.action.ParamType;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.TaskBuildService;
import com.dao.task.TaskRepository;
import com.dao.task.entity.VehicleWaitTask;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.TrafficLockService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.ReplaceUtil;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.service.ChargingStrategyService;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.entity.path.TaskStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.task.TaskDispatcher;
import com.dao.task.TaskService;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskType;
import com.dao.util.ReentrantLockUtil;
import com.dao.util.Util;
import com.dao.webhook.service.WebHookPushService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Created by wrf on 2022/05/18.
 */
@Slf4j
@Component(Constant.VEHICLE_CHARGE+Constant.NORMAL)
public class VehicleAbstractChargeService implements VehicleChargeService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    protected VehicleService vehicleService;

    @Autowired
    protected TaskService taskService;

    @Autowired
    protected TaskDispatcher taskDispatcher;

    @Autowired
    protected ChargingStrategyService chargingStrategyService;

    @Autowired
    protected ChargerService chargerService;

    @Autowired
    protected CustomTaskService customTaskService;

    @Autowired
    private IdleHoursStrategyService idleHoursStrategyService;

    @Autowired
    private ChargeRecordService chargeRecordService;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private WebHookPushService webHookPushService;

    @Autowired
    private TaskBuildService taskBuildService;

    @Autowired
    private TrafficLockService trafficLockService;

    /**
     * 检查电池状态
     * 需要充电则生成充电任务，充电完毕离开或准备执行其他任务时，自动派发相应任务
     *
     */
    @Override
    public void checkBattery(String vehicleCode,String vehicleModel,Integer siteId) {
        if(siteId == null || vehicleModel == null || vehicleCode == null){
            return;
        }

        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        Vehicle vehicle = siteMemory.getVehicleByVehicleCode(vehicleCode,vehicleModel);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = siteMemory.getVehicleWorkStatus(vehicleCode,vehicleModel);
        VehicleInfo vehicleInfo = siteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);


        if (vehicleWorkStatusDTO == null) {
            rmsLogService.debug(siteId, "电量检查失败，小车[{}]当前无状态!", vehicleCode);
            return;
        }

        if (VehicleStatus.Charging.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
            LockChargerValue lockChargerValue = siteMemory.getChargerLockedByVehicleCode(vehicle.getVehicleCode(),vehicle.getVehicleModel());
            if(lockChargerValue == null){
                rmsLogService.debug(siteId, "小车[{}]获取不到充电桩锁",vehicleCode);
                //todo 充电桩锁丢失，需要立即停止充电并将小车挪走，并记录原因
                return;
            }
            //尝试进行加锁
            String tryHandleChargeTask = "S" + siteId + "TRY_HANDLE_CHARGE_TASK";
            //todo 之前是公平锁
            boolean lockSuccess=   ReentrantLockUtil.tryLock(tryHandleChargeTask);
            if (lockSuccess) {
                try {
                    //检查vehicle当前需要的充电系数,过高直接结束充电,与当前不一致则重新发送开始充电命令
                    boolean checkVehicleBatteryTemperature = checkVehicleBatteryTemperature(siteId, vehicleCode);
                    if (checkVehicleBatteryTemperature) {
                        rmsLogService.debug(siteId, "电池温度异常,当前电池温度:"+vehicleInfo.getBatteryTemperature());
                        autoFinishCharge(siteId,vehicleCode,vehicleModel, MessageConstant.PLATFORM_CHARGERECORD_FINISHREASON_BATTERYABNORMAL, vehicle);
                    }
                    checkChargeVehicleNeedFinish(vehicle,vehicleInfo,siteMemory);
                } catch (Exception e) {
                    rmsLogService.apiError(siteId, e, "处理充电锁信息异常,message:[{}]", e.getMessage());
                } finally {
                    ReentrantLockUtil.unLock(tryHandleChargeTask);
                }
            }
        } else {
            //尝试进行加锁
            String tryCreateChargeTask = "S" + siteId + "TRY_CREATE_CHARGE_TASK";
            //todo 之前是公平锁
            boolean lockSuccess = ReentrantLockUtil.tryLock(tryCreateChargeTask);
            if (lockSuccess) {
                try {
                    //最长加锁时间30秒
                    //把所有小车信息拿出来根据电量电压排序，电量最低的优先
                    Map<String, VehicleInfo> vehicleInfoMap = siteMemory.getVehicleInfoMap();
                    ArrayList<VehicleInfo> allVehicle = new ArrayList(vehicleInfoMap.values());
                    List<VehicleInfo> currentSiteVehicleInfo = allVehicle.stream().filter(vInfo -> siteId.equals(vInfo.getSiteId())).collect(Collectors.toList());
                    currentSiteVehicleInfo.sort(Comparator.comparing(VehicleInfo :: getBattery, Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(VehicleInfo :: getBatteryVoltage, Comparator.nullsLast(Comparator.naturalOrder())));
                    for (VehicleInfo vInfo : currentSiteVehicleInfo){
                        Vehicle needChargeVehicle = siteMemory.getVehicleMap().get(vInfo.getId());
                        if(needChargeVehicle == null){
                            continue;
                        }
                        VehicleWorkStatusDTO vehicleWorkStatus = siteMemory.getVehicleWorkStatus(vInfo.getVehicleCode(),vInfo.getVehicleModel());
                        if (vehicleWorkStatus != null && VehicleStatus.Charging.equals(vehicleWorkStatus.getVehicleStatus())){
                            checkChargeVehicleNeedFinish(needChargeVehicle,vInfo,siteMemory);
                            continue;
                        }
                        //如果小车设置了不自动充电则不自动充电
                        if(needChargeVehicle.getAutoCharge() != null && !needChargeVehicle.getAutoCharge()){
                             rmsLogService.debug(siteId, "小车[{}]电量：{}，电压：{}，非自动充电不生成充电任务", needChargeVehicle.getVehicleCode(), vInfo.getBattery(), vInfo.getBatteryVoltage());
                            continue;
                        }
                        //选充电策略
                        ChargingStrategy chargingStrategy = chargingStrategyService.getChargingStrategyByVehicle(siteId,needChargeVehicle, vInfo);
                        //ChargingStrategy chargingStrategy = this.judgeChargingStrategy(chargingStrategyList, siteId, vehicle, vehicleInfo);
                        if (chargingStrategy != null){
                            //rmsLogService.debug(siteId, "小车[{}]电量：{}，电压：{}，准备去充电", needChargeVehicle.getVehicleCode(), vInfo.getBattery(), vInfo.getBatteryVoltage());
                            try {
                                vehicleNeedCharger(siteId, needChargeVehicle.getVehicleCode(), needChargeVehicle.getVehicleModel(), null, chargingStrategy, false);
                                rmsLogService.debug(siteId, "小车[{}]电量：{}，电压：{}，生成充电任务", vInfo.getVehicleCode(), vInfo.getBattery(), vInfo.getBatteryVoltage());
                            }catch (Exception e){

                            }
                        }
                    }
                } catch (Exception e) {
                    rmsLogService.apiError(siteId, e, "获取充电任务锁出错,message:[{}]", e.getMessage());
                } finally {
                    ReentrantLockUtil.unLock(tryCreateChargeTask);
                }
            }
        }
    }


    public void vehicleNeedCharger(Integer siteId, String vehicleCode,String vehicleModel,Boolean isFullCharger, ChargingStrategy chargingStrategy, Boolean isManualCharge){
        ChargerMessage chargerMessage = new ChargerMessage();
        chargerMessage.setIsFullCharger(isFullCharger);
        chargerMessage.setChargingStrategy(chargingStrategy);
        chargerMessage.setIsManualCharge(isManualCharge);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.getNeedChargeVehicle().putIfAbsent(Util.createId(siteId,vehicleModel,vehicleCode),chargerMessage);
    }

    public void checkChargeVehicleNeedFinish(Vehicle vehicle,VehicleInfo vehicleInfo,CommonSiteMemory siteMemory){
        //判断小车是否手动模式，手动模式跳过自动结束充电
        if(vehicle == null || vehicleInfo == null){
            return;
        }
        Integer siteId = siteMemory.getSiteId();
        String vehicleCode = vehicleInfo.getVehicleCode();
        String vehicleModel = vehicleInfo.getVehicleModel();
        VehicleWorkStatusDTO vehicleWorkStatusDTO = siteMemory.getVehicleWorkStatus(vehicleCode,vehicleModel);
        if (!vehicle.getAutoCharge()){
            rmsLogService.debug(siteId, "小车[{}]目前是手动模式，跳过自动结束充电"+vehicleInfo.getVehicleCode());
            return;
        }
        String currentTaskId = siteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
        ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,currentTaskId);
        String chargingStrategyId = null;
        if (chargeRecord != null){
            chargingStrategyId = chargeRecord.getChargingStrategyId();
        }else {
            VehicleTask vehicleTask = siteMemory.getTaskFromExecute(currentTaskId);
            if(vehicleTask == null){
                vehicleTask = siteMemory.getTaskFromPipelineByTaskId(currentTaskId);
            }
            if(vehicleTask != null){
                chargingStrategyId = vehicleTask.getChargingStrategyId();
            }
        }
        //获取小车当前的充电策略
        ChargingStrategy chargingStrategy = siteMemory.getChargingStrategyById(chargingStrategyId);
        if (chargingStrategy == null){
            chargingStrategy = chargingStrategyService.getChargingStrategyById(chargingStrategyId, siteId);
        }
        if (chargingStrategy == null){
            chargingStrategyId = Util.createId(siteId, "GLOBAL");
            chargingStrategy = siteMemory.getChargingStrategyById(chargingStrategyId);
        }
        //rmsLogService.debug(siteId, "小车[{}]的充电策略为[{}]", vehicleCode, Util.GSON.toJson(chargingStrategy));
        ChargingStrategyType chargingStrategyType;
        //获取充电策略类型
        chargingStrategyType  = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategy.getId());
        chargingStrategy.setChargingStrategyType(chargingStrategyType);

        //获取充电参数
        ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategyType);
        //rmsLogService.debug(siteId, "小车[{}]的充电策略的值是[{}]", vehicleCode, Util.GSON.toJson(chargingStrategyValue));
        boolean fullChargeCheck = true;
//                    if (vehicleWorkStatusDTO.getLastFullChargeTime() != null) {
//                        if (System.currentTimeMillis() - vehicleWorkStatusDTO.getLastFullChargeTime() < chargingStrategyValue.getVehicleFullChargingDuration() * 24 * 3600 * 1000) {
//                            if (vehicleWorkStatusDTO.getChargeTimesSinceLastFullCharge() != null && vehicleWorkStatusDTO.getChargeTimesSinceLastFullCharge() < chargingStrategyValue.getVehicleNormalChargingMaxTimes()) {
//                                fullChargeCheck = false;
//                            }
//                        }
//                    }

        if(currentTaskId != null){
            VehicleTask vehicleTask = siteMemory.getTaskFromExecute(currentTaskId);
            if(vehicleTask != null){
                fullChargeCheck = vehicleTask.getIsFullCharge();
            }
        }
        if (fullChargeCheck) {
            //rmsLogService.debug(siteId, "小车[{}]为满充策略", vehicleCode);
            if (vehicleInfo.getBattery() >= chargingStrategyValue.getVehicleFullChargingBatteryMaxValue() && vehicleInfo.getBatteryVoltage() >= chargingStrategyValue.getVehicleFullChargingVoltageMaxValue()) {
                rmsLogService.debug(siteId, "小车[{}]达到了满充设置值", vehicleCode);
//                            vehicleWorkStatusDTO.setLastFullChargeTime(System.currentTimeMillis());
                vehicleWorkStatusDTO.setChargeTimesSinceLastFullCharge(0);
                //获取充电记录设置满充时间
                ChargeRecord chargeRecordByTaskId = chargeRecordService.getChargeRecordByTaskId(siteId,currentTaskId);
                if (chargeRecordByTaskId != null){
                    chargeRecordByTaskId.setLastFullChargeTime(System.currentTimeMillis());
                    chargeRecordService.saveChargeRecord(chargeRecordByTaskId);
                }
                autoFinishCharge(siteId,vehicleCode,vehicleModel,MessageConstant.PLATFORM_CHARGERECORD_FINISHREASON_BATTERYANDVOLTAGEFULL, vehicle);
            }
        } else {
            ChargingStrategyType strategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategyId);
            ChargingStrategyValue strategyValue = chargingStrategy.getStrategyValue().get(strategyType);
            //判断电量或者电压时候有一个条件达到终止条件
            if (vehicleInfo.getBattery() >= chargingStrategyValue.getVehicleChargingBatteryMaxValue() || vehicleInfo.getBatteryVoltage() >= chargingStrategyValue.getVehicleChargingVoltageMaxValue()) {
                rmsLogService.debug(siteId, "小车[{}]不是满充，达到某个退出充电的值", vehicleCode);
                String taskId = autoFinishCharge(siteId,vehicleCode,vehicleModel,MessageConstant.PLATFORM_CHARGERECORD_FINISHREASON_VOLTAGEARRIVEMAXSET, vehicle);
                if (!StringUtils.isEmpty(taskId)) {
                    vehicleWorkStatusDTO.setChargeTimesSinceLastFullCharge(vehicleWorkStatusDTO.getChargeTimesSinceLastFullCharge() + 1);
                }
            } else if (vehicleInfo.getBattery() >= strategyValue.getVehicleChargingBatteryRunnableValue()){ //没有达到终止条件判断， 判断是否达到可换充电量
                rmsLogService.debug(siteId, "小车[{}]发现达到换充电量", vehicleCode);
                //电量达到可换充的电量，拿所有小车电量最低的小车来比较，如果这个小车的电量达到可以充电的起始电量，把当前充电的小车退出充电
                List<VehicleWorkStatusDTO> allVehicleWorkStatus = siteMemory.getAllVehicleWorkStatus();
                //排除离线和不可用车
                List<VehicleInfo> vehicleInfoList = new ArrayList<>();
                for (VehicleWorkStatusDTO vehicleWorkStatus : allVehicleWorkStatus){
                    Vehicle needChargeVehicle = siteMemory.getVehicleByVehicleCode(vehicleWorkStatus.getVehicleCode(), vehicleWorkStatus.getVehicleModel());
                    VehicleInfo needChargeVehicleInfo = siteMemory.getVehicleInfoByVehicleCode(vehicleWorkStatus.getVehicleCode(), vehicleWorkStatus.getVehicleModel());
                    if (OnlineStatus.OFFLINE.equals(vehicleWorkStatus.getOnlineStatus()) || VehicleStatus.Error.equals(vehicleWorkStatus.getVehicleStatus()) || needChargeVehicle.getMaintain()){
                        continue;
                    }
                    if (!vehicleCode.equals(needChargeVehicle.getVehicleCode())){
                        vehicleInfoList.add(needChargeVehicleInfo);
                    }
                }
                //根据小车电量由低到高排序，先排电量再排电压
                vehicleInfoList.sort(Comparator.comparing(VehicleInfo :: getBattery, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(VehicleInfo :: getBatteryVoltage, Comparator.nullsLast(Comparator.naturalOrder())));
                if (!CollectionUtils.isEmpty(vehicleInfoList)) {
                    VehicleInfo minBatteryVehicleInfo = vehicleInfoList.get(0);
                    Vehicle minBatteryVehicle = siteMemory.getVehicleByVehicleCode(minBatteryVehicleInfo.getVehicleCode(),minBatteryVehicleInfo.getVehicleModel());
                    //根据这个小车拿它的充电策略
                    ChargingStrategy minBatteryVehicleChargingStrategy = chargingStrategyService.getChargingStrategyByVehicle(siteId, minBatteryVehicle, minBatteryVehicleInfo);
                    if (minBatteryVehicleChargingStrategy == null){ //如果空的使用默认策略
                        String globalId = Util.createId(siteId, "GLOBAL");
                        minBatteryVehicleChargingStrategy = siteMemory.getChargingStrategyById(globalId);
                    }
                    ChargingStrategyType minBatteryVehicleChargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, minBatteryVehicleChargingStrategy.getId());
                    ChargingStrategyValue minBatteryVehicleStrategyValue = minBatteryVehicleChargingStrategy.getStrategyValue().get(minBatteryVehicleChargingStrategyType);
                    if (minBatteryVehicleInfo.getBattery() <= minBatteryVehicleStrategyValue.getVehicleTaskAcceptableBatteryMinValue()
                            || minBatteryVehicleInfo.getBatteryVoltage() <= minBatteryVehicleStrategyValue.getVehicleTaskAcceptableVoltageMinValue()){//判断最低电量的小车的电量或电压是否达到最小值
                        //达到了可充电的值，当前退出充电，可充电的小车创建充电任务
                        rmsLogService.info(siteId, "当前小车[{}]已达到可换充电量，发现小车[{}]电量达到可充电电量[{}]或者电压[{}]，准备主动退出充电桩让小车[{}]来充电", vehicleCode, minBatteryVehicle.getVehicleCode(), minBatteryVehicleInfo.getBattery(), minBatteryVehicleInfo.getBatteryVoltage(), minBatteryVehicle.getVehicleCode());
                        String taskId = autoFinishCharge(siteId, vehicleCode, vehicleModel, MessageConstant.PLATFORM_CHARGERECORD_FINISHREASON_CHANGEVEHICLECHARGING, vehicle);
                        if (!StringUtils.isEmpty(taskId)) {
                            vehicleWorkStatusDTO.setChargeTimesSinceLastFullCharge(vehicleWorkStatusDTO.getChargeTimesSinceLastFullCharge() + 1);
                        }
                        //为需要充电的小车创建充电任务
                        vehicleNeedCharger(siteId, minBatteryVehicle.getVehicleCode(), minBatteryVehicle.getVehicleModel(), null, minBatteryVehicleChargingStrategy, false);
                    }
                }
            }
        }
    }


    @Override
    public String autoFinishCharge(Integer siteId, String vehicleCode,String vehicleModel, String activeBy, Vehicle vehicle) {

        //结束充电任务
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
        VehicleTask currentTask = commonSiteMemory.getTaskFromExecute(currentTaskId);
        if (currentTask != null && VehicleTaskType.CHARGE_RUN.toString().equals(currentTask.getVehicleTaskType())) {
            if(CollectionUtils.isEmpty(currentTask.getVehicleStepTasks())){
                rmsLogService.debug(siteId,"小车[{}]当前任务[{}]还未计算出路径,无法结束充电!",vehicleCode,currentTaskId);
                return currentTaskId;
            }
            if (!TaskStatus.Finished.equals(currentTask.getVehicleStepTasks().get(currentTask.getCurrentStepId()).get(currentTask.getCurrentActionCode()).getTaskStatus())) {
                rmsLogService.debug(siteId,"小车[{}]当前任务[{}]路径还未完成,无法结束充电!",vehicleCode,currentTaskId);
                return currentTaskId;
            }
            boolean limitChargingTime = true;
            ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,currentTask.getTaskId());
            if (chargeRecord == null) {
                rmsLogService.debug(siteId, "充电任务暂无充电记录taskId:{}", currentTask.getTaskId());
                limitChargingTime = false;
            }
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
            VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleModel);
            String chargingStrategyId = currentTask.getChargingStrategyId();
            if (chargingStrategyId == null){
                chargingStrategyId = Util.createId(siteId, "GLOBAL");
                rmsLogService.debug(siteId, "小车[{}]没找到充电策略id,创建默认策略", vehicleWorkStatusDTO.getVehicleCode());
            }
            ChargingStrategy chargingStrategy = commonSiteMemory.getChargingStrategyById(chargingStrategyId);
            //ChargingStrategy chargingStrategy = chargingStrategyService.getChargingStrategyByvehicleCode(vehicleCode, siteId, vehicleType, vehicleModel, vehicle, vehicleInfo);
            ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(ChargingStrategyType.Normal);
            if (!limitChargingTime || (chargeRecord.getStartChargingTime() != null && Duration.between(chargeRecord.getStartChargingTime(), LocalDateTime.now()).getSeconds() > chargingStrategyValue.getVehicleMinChargingTime())) {
                rmsLogService.debug(siteId, "小车[{}]准备完成充电", vehicleCode);
                //结束现在的充电任务
                LockChargerValue lockChargerValue = commonSiteMemory.getChargerLockedByVehicleCode(vehicleCode,vehicleInfo.getVehicleModel());
                String chargerId = null;
                if (lockChargerValue != null){
                    chargerId = lockChargerValue.getChargerId();
                }
                interruptChargerTask(siteId,vehicleCode,vehicleModel, chargerId, currentTaskId);
                chargeRecordService.recordChargeFinish(siteId,currentTask.getTaskId(), activeBy, vehicleInfo);
                return currentTaskId;
            } else {
                rmsLogService.debug(siteId, "小车[{}]充电时间未到{}s，不能退出", vehicleCode, chargingStrategyValue.getVehicleMinChargingTime());
                return null;
            }

        }
        rmsLogService.debug(siteId,"小车[{}]当前任务[{}]不是充电任务,无法结束充电!",vehicleCode,currentTaskId);
        return currentTaskId;
    }


    @Override
    public VehicleTask createChargeTask(Integer siteId, String vehicleCode,String vehicleModel,Boolean isFullCharger, ChargingStrategy chargingStrategy, Boolean isManualCharge) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleModel);
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode,vehicleModel);
        if (vehicleInfo == null || vehicleWorkStatusDTO == null || vehicle== null){
            rmsLogService.debug(siteId, "Vehicle[{}]创建充电任务时未查询到实时消息", vehicleCode);
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOREALMESSAGE, vehicleCode);
        }
//        if (!VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) && !VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())) {
//            rmsLogService.warn(siteId,"当前小车[{}]状态[{}]无法接受充电任务!",vehicleCode, Util.GSON.toJson(vehicleWorkStatusDTO));
//            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.task.tryChargeFail.vehicleStatusNotCurrent", vehicleCode, vehicleWorkStatusDTO.getVehicleStatus());
//        }
        if(vehicle.getIsHighTemperature()){
            rmsLogService.debug(siteId,"当前小车[{}]高温状态,无法接受充电任务!",vehicleCode);
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_TEMPERATURETOOHIGH, vehicleCode, vehicleWorkStatusDTO.getVehicleStatus());
        }
//        if (vehicle.getManualMode() == null || vehicle.getManualMode()) {
//            rmsLogService.warn(siteId,"当前小车[{}]手动模式中,无法接受充电任务!",vehicleCode);
//            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.task.tryChargeFail.vehicleIsDisabled", vehicleCode);
//        }
//        if (vehicle.getAutoCharge() == null || vehicle.getAutoCharge()) {
//            rmsLogService.warn(siteId,"当前小车[{}]非自动充电模式中,无法接受充电任务!",vehicleCode);
//            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.task.tryChargeFail.vehicleIsDisabled", vehicleCode);
//        }
        String chargerCustomCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.CHARGE_RUN);
        if(chargerCustomCode == null){
            rmsLogService.debug(siteId,"Vehicle[{}]创建充电任务失败,无可用基础充电任务!",vehicleCode);
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOUSETASK, vehicleCode);
        }
        CustomTask chargerCustomTask = customTaskService.getCustomTaskByCustomCode(siteId,chargerCustomCode);
        if(chargerCustomTask == null){
            rmsLogService.debug(siteId,"Vehicle[{}]创建充电任务失败,充电任务[{}]不存在!",vehicleCode,chargerCustomCode);
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOUSETASK, vehicleCode);
        }
        VehicleTask task = new VehicleTask();
        task.setSiteId(siteId);
        if(!taskBuildService.checkCanUseVehicle(vehicleInfo,task,chargerCustomTask)){
            rmsLogService.debug(siteId,"小车[{}]无法带着载具去充电!",vehicleCode,chargerCustomCode);
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_HASLOAD, vehicleCode);
        }
//        if (!CollectionUtils.isEmpty(vehicleInfo.getContainers())){
//            long count = vehicleInfo.getContainers().stream().filter(container -> container != null && container.getLoadUniqueId() != null).count();
//            if(count > 0){
//                rmsLogService.debug(siteId,"小车[{}]无法带着载具去充电!",vehicleCode);
//                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_HASLOAD, vehicleCode);
//            }
//        }
        String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
        if (currentTaskId != null) {
            if(VehicleStatus.StandBy.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                VehicleWaitTask vehicleWaitTask = vehicleWorkStatusDTO.getVehicleWaitTask();
                if(vehicleWaitTask != null && vehicleWaitTask.getVehicleCanCharge() != null && vehicleWaitTask.getVehicleCanCharge()){

                }
            }else {
                rmsLogService.debug(siteId, "创建充电任务失败，小车[{}]还有任务[{}]", vehicleCode, currentTaskId);
                throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_HASTASK, vehicleCode, currentTaskId);
            }
        }

        List<VehicleTask> vehicleTasks = commonSiteMemory.getPipelineTaskByAppointVehicle(vehicle.getId());
        if(!CollectionUtils.isEmpty(vehicleTasks)){
            for(VehicleTask vehicleTask : vehicleTasks){
                if(VehicleTaskType.CHARGE_RUN.toString().equals(vehicleTask.getVehicleTaskType())){
                    rmsLogService.debug(siteId, "创建充电任务失败，小车[{}]还有任务[{}]", vehicleCode, vehicleTask.getTaskId());
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_HASTASK, vehicleCode, vehicleTask.getTaskId());
                }
            }
        }

        //进行电池温度判定
        boolean checkFlag = checkVehicleBatteryTemperature(siteId, vehicleCode);
        if(checkFlag){
            //禁止充电
            rmsLogService.debug(siteId, "小车[{}]电池温度异常,禁止充电", vehicleCode);

            //进入维护状态,生成安全区任务
            vehicleService.maintain(siteId, vehicleCode,vehicleModel, true);

            try {
                String customCode = customTaskService.getNormalTaskCustomCode(siteId,vehicleInfo.getId(),VehicleTaskType.RUN_TO_SAFETY_AREA);
                if(customCode == null){
                    throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_HASINTARGET, vehicleCode);
                }
                CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                customTaskDTO.setSiteId(siteId);
                customTaskDTO.setCode(customCode);
                customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
                Map<String,Object> params = new HashMap<>();
                params.put("vehicle",Arrays.asList(vehicleInfo.getId()));
                params.put("appoint_vehicle",true);
                customTaskDTO.setParams(params);
                VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                rmsLogService.debug(siteId,"小车[{}]创建创建充电任务成功，当前电量:{}，电压:{}",vehicleInfo.getId(),vehicleInfo.getBattery(), vehicleInfo.getBatteryVoltage());
            }catch (Exception e){
                rmsLogService.error(siteId,"小车[{}]创建回安全区任务错误:{}",vehicleInfo.getId(),Util.getExceptionInfo(e));
            }

            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_BATTERYABNORMAL, vehicleCode);
        }

        boolean fullChargeCheck = true;
        ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategy.getChargingStrategyType());
//        if (!isManualCharge && vehicleInfo.getBattery() <= chargingStrategyValue.getVehicleChargingBatteryWarningValue()){
//            rmsLogService.error(siteId,"小车[{}]电量[{}]低于低电量[{}]告警值,不产生自动充电任务",vehicleInfo.getId(),vehicleInfo.getBattery(),chargingStrategyValue.getVehicleChargingBatteryWarningValue());
//            return null;
//        }
        LocalDateTime now = LocalDateTime.now();
        LocalDate fullChargingInterval = LocalDate.now().plusDays(-chargingStrategyValue.getVehicleFullChargingDuration());

        Query query = new Query();
        Criteria criteria = new Criteria();
        criteria.and("siteId").is(siteId);
        criteria.and("vehicleCode").is(vehicleWorkStatusDTO.getVehicleCode());
        criteria.and("vehicleType").is(vehicleWorkStatusDTO.getVehicleType());
        criteria.and("updateTime").gte(fullChargingInterval).lte(now);
        query.addCriteria(criteria);
        List<ChargeRecord> chargeRecordList = mongoTemplate.find(query, ChargeRecord.class);
         if (!CollectionUtils.isEmpty(chargeRecordList)){
            chargeRecordList.sort(Comparator.comparing(ChargeRecord::getCreateTime).reversed());
            //ChargeRecord lastChargeRecord = chargeRecordList.get(0);
            if(isFullCharger == null || !isFullCharger){
                int count = 0;
                boolean flag = false;
                for(int i = 0;i < chargeRecordList.size();i++){
                    ChargeRecord chargeRecord = chargeRecordList.get(i);
                    if(chargeRecord.getIsFullCharge() != null && chargeRecord.getIsFullCharge()){
                        if(count == 0){
                            //连续普通充电次数
                            count = i+1;
                        }
                        if(chargeRecord.getLastFullChargeTime() != null){
                            //最近一次满充成功
                            flag = true;
                            break;
                        }
                    }
                }
                if(count <= chargingStrategyValue.getVehicleNormalChargingMaxTimes() && flag){
                    fullChargeCheck = false;
                }
//                if (lastChargeRecord.getLastFullChargeTime() != null) {
//                    if (System.currentTimeMillis() - lastChargeRecord.getLastFullChargeTime() < chargingStrategyValue.getVehicleFullChargingDuration() * 24 * 3600 * 1000) {
//                        if (lastChargeRecord.getChargeTimesSinceLastFullCharge() != null && lastChargeRecord.getChargeTimesSinceLastFullCharge() < chargingStrategyValue.getVehicleNormalChargingMaxTimes()) {
//                            fullChargeCheck = false;
//                        }
//                    }
//                }
//                if (!lastChargeRecord.getIsFullCharge()){
//                    List<ChargeRecord> fullChargeRecord = chargeRecordList.stream().filter(chargeRecord ->
//                            chargeRecord.getIsFullCharge() == true && chargeRecord.getLastFullChargeTime() !=null).collect(Collectors.toList());
//                    if (!CollectionUtils.isEmpty(fullChargeRecord)){
//                        ChargeRecord lastFullChargeRecord = fullChargeRecord.get(0);
//                        //获取从上次满充到现在为止的普通充电次数
//                        int normalChargeCount = chargeRecordList.subList(0, chargeRecordList.indexOf(lastFullChargeRecord)).size();
//                        if (System.currentTimeMillis() - lastFullChargeRecord.getLastFullChargeTime() < chargingStrategyValue.getVehicleFullChargingDuration() * 24 * 3600 * 1000){
//                            if (normalChargeCount < chargingStrategyValue.getVehicleNormalChargingMaxTimes()) {
//                                fullChargeCheck = false;
//                            }
//                        }
//                    }
//                }else {
//                    fullChargeCheck = false;
//                }
            }
        }
         String userName = UserThreadLocalManager.getUserName();
         boolean needCatch = !"System".equals(userName);


        CustomTaskDTO customTaskDTO = new CustomTaskDTO();
        customTaskDTO.setCode(chargerCustomCode);
        customTaskDTO.setCreateCode(userName);
        customTaskDTO.setSiteId(siteId);
        Map<String,Object> params = new HashMap<>();
        params.put("vehicle",Arrays.asList(vehicleInfo.getId()));
        params.put("appoint_vehicle",true);
        customTaskDTO.setParams(params);
        customTaskDTO.setNeedCatch(needCatch);
        customTaskDTO.setChargingStrategyId(chargingStrategy.getId());
        customTaskDTO.setFullCharger(fullChargeCheck);
        VehicleTask a = customTaskService.runCustomTask(customTaskDTO);
        if (a != null) {
            rmsLogService.debug(siteId,"小车[{}]创建充电任务成功，任务Id[{}]",a.getCurrentVehicleCode(), a.getTaskId());
            a.setIsFullCharge(fullChargeCheck);
            //记录充电历史
            ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,a.getTaskId());
            if (chargeRecord == null) {
                chargeRecord = new ChargeRecord();
                chargeRecord.setTaskSendBattery(vehicleInfo.getBattery());
                chargeRecord.setTaskSendVoltage(vehicleInfo.getBatteryVoltage());
                chargeRecord.setIsFullCharge(a.getIsFullCharge());
                chargeRecord.setVehicleType(a.getVehicleType());
                chargeRecord.setVehicleModel(a.getVehicleModel());
                chargeRecord.setTaskId(a.getTaskId());
                chargeRecord.setVehicleCode(a.getCurrentVehicleCode());
                chargeRecord.setSiteId(a.getSiteId());
                chargeRecord.setCreatedByUser(UserThreadLocalManager.getUserName());
                chargeRecord.setCreateTime(LocalDateTime.now());
                chargeRecord.setChargingStrategyType(chargingStrategy.getChargingStrategyType());
                //chargeRecord.setChargingStrategyTypeName(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CHARGE_STRATEGY_TYPE + chargingStrategy.getChargingStrategyType()));
                chargeRecord.setChargingStrategyId(chargingStrategy.getId());
                chargeRecord.setChargingStrategyName(chargingStrategy.getName());
                chargeRecord.setIsManualCharge(isManualCharge);
                chargeRecordService.saveChargeRecord(chargeRecord);
                rmsLogService.debug(siteId,"充电记录记录成功，任务Id[{}]",a.getTaskId());
                boolean isAlert = commonSiteMemory.checkAlert(AlertType.VEHICLE_ALERT, vehicleInfo.getVehicleCode(), null, vehicleInfo.getVehicleType(), "CHARGER_NOT_FOUND");
                if (isAlert){
                    AlertCenter patAlert = alertCenterService.deleteAlertCenterItem(AlertType.VEHICLE_ALERT,vehicle.getVehicleCode(),null,"",vehicle.getVehicleType(),"CHARGER_NOT_FOUND", commonSiteMemory);
                    if(patAlert!=null){
                        alertCenterRepository.save(patAlert);
                    }
                }
            }
            return a;
        } else {
            RMSException rmsException = new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_RMSEXCEPTION_CHARGETASK_VEHICLE_NOUSECHARGER, vehicleCode);
            throw rmsException;
        }
    }

    /**
     * 打断充电任务
     * @param siteId
     * @param vehicleCode
     * @param vehicleModel
     * @param chargerId
     * @param interruptTaskId
     * @return
     */
    @Override
    public boolean interruptChargerTask(Integer siteId, String vehicleCode, String vehicleModel, String chargerId, String interruptTaskId) {
        if(siteId == null || vehicleCode == null){
            return false;
        }
        //追加同步锁，因为可能另外一个任务打断充电的同时充电任务被取消也在打断
        synchronized ("interruptCharging"+Util.createId(siteId,vehicleModel,vehicleCode)){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            String currentTaskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
            VehicleTask chargingTask = null;
            if (currentTaskId != null) {
                chargingTask = commonSiteMemory.getTaskFromExecute(currentTaskId);
                if(chargingTask == null){
                    chargingTask = taskService.getTaskById(currentTaskId);
                }
            }
            if (chargingTask == null || !VehicleTaskType.CHARGE_RUN.toString().equals(chargingTask.getVehicleTaskType())) {
                //rmsLogService.agvErrorOnly(siteId, vehicleCode, currentTaskId, "wcs.agvErrorOnly.title.changeStatusNotHasTask", "wcs.agvErrorOnly.detail.changeStatusNotHasTask", vehicleCode);
                return false;
            }
            if(CollectionUtils.isEmpty(chargingTask.getVehicleStepTasks()) || CollectionUtils.isEmpty(chargingTask.getVehicleStepTasks().get(chargingTask.getCurrentStepId()))){
                return false;
            }

            CustomTask customTask = commonSiteMemory.getVehicleCustomTask(chargingTask.getTaskId());
            if(customTask == null){
                return false;
            }
            int currentCodeIndex = chargingTask.getCurrentStepId();
            String paramKey = ReplaceUtil.getStepActionParamKey(customTask,currentCodeIndex);
            String stepResourceType = Constant.stepTargetResourceType+"-"+paramKey;
            Object type = chargingTask.getActualTarget().get(stepResourceType);
            if(type == null || !ParamType.CHARGER.toString().equals(String.valueOf(type))){
                return false;
            }
//        if (!TaskStatus.Finished.equals(chargingTask.getVehicleStepTasks().get(chargingTask.getCurrentStepId()).get(chargingTask.getCurrentActionCode()).getTaskStatus())) {
//            //rmsLogService.agvErrorOnly(siteId, vehicleCode, currentTaskId, "wcs.agvErrorOnly.title.notArriveChargePile", "wcs.agvErrorOnly.detail.notArriveChargePile", vehicleCode);
//            return false;
//        }
            //小车未停止充电
            ChargeRecord chargeRecord = chargeRecordService.getChargeRecordByTaskId(siteId,chargingTask.getTaskId());
            if(interruptTaskId != null && !interruptTaskId.equals(currentTaskId) && (chargeRecord == null || chargeRecord.getStartChargingTime() == null)){
                rmsLogService.debug(siteId,"小车[{}]充电任务[{}]无法被任务[{}]打断,当前充电小车未能到达充电桩!",vehicleCode,currentTaskId,interruptTaskId);
                return false;
            }
            if(chargeRecord != null){
                chargeRecord.setStopChargingTime(LocalDateTime.now());
                chargeRecordService.saveChargeRecord(chargeRecord);
            }else{
                VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode, vehicleModel);
                Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode, vehicleModel);
                VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleCode, vehicleModel);
                String id = chargingTask.getChargingStrategyId();
                ChargingStrategy chargingStrategyById = commonSiteMemory.getChargingStrategyById(id);
                chargeRecord = new ChargeRecord();
//                chargeRecord.setTaskSendBattery(vehicleInfo.getBattery());
//                chargeRecord.setTaskSendVoltage(vehicleInfo.getBatteryVoltage());
//                chargeRecord.setIsFullCharge(vehicleTask.getIsFullCharge());
//                chargeRecord.setVehicleType(vehicleTask.getVehicleType());
//                chargeRecord.setTaskId(vehicleTask.getTaskId());
//                chargeRecord.setVehicleCode(vehicleTask.getCurrentVehicleCode());
//                chargeRecord.setSiteId(vehicleTask.getSiteId());
                chargeRecord.setTaskSendBattery(vehicleInfo.getBattery());
                chargeRecord.setTaskSendVoltage(vehicleInfo.getBatteryVoltage());
                chargeRecord.setIsFullCharge(chargingTask.getIsFullCharge());
                chargeRecord.setVehicleType(chargingTask.getVehicleType());
                chargeRecord.setVehicleModel(chargingTask.getVehicleModel());
                chargeRecord.setTaskId(chargingTask.getTaskId());
                chargeRecord.setVehicleCode(chargingTask.getCurrentVehicleCode());
                chargeRecord.setSiteId(chargingTask.getSiteId());
                chargeRecord.setCreatedByUser(UserThreadLocalManager.getUserName());
                chargeRecord.setCreateTime(LocalDateTime.now());
                if (chargingStrategyById != null){
                    chargeRecord.setChargingStrategyType(chargingStrategyById.getChargingStrategyType());
                    //chargeRecord.setChargingStrategyTypeName(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CHARGE_STRATEGY_TYPE + chargingStrategy.getChargingStrategyType()));
                    chargeRecord.setChargingStrategyId(chargingStrategyById.getId());
                    chargeRecord.setChargingStrategyName(chargingStrategyById.getName());
                    chargeRecord.setIsManualCharge(vehicleWorkStatusDTO.getIsManualCharge());
                    chargeRecordService.saveChargeRecord(chargeRecord);
                }
            }
            //小车充电业务处理
            boolean flag = interruptCharging(siteId, vehicleCode, vehicleModel, chargerId, interruptTaskId);
            if(flag){
                if (interruptTaskId != null){
                    commonSiteMemory.lockVehicle(vehicleCode,vehicleModel,interruptTaskId);
                    rmsLogService.trace(siteId, "强制加锁vehicle,vehicleCode:{},taskId:{}", vehicleCode, interruptTaskId);
                }
                rmsLogService.debug(siteId,"小车[{}]充电任务[{}]准备结束充电!当前充电记录[{}]",vehicleCode,currentTaskId,Util.GSON.toJson(chargeRecord));
                PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskByVehicle(vehicleCode,vehicleModel);
                if(pathActionTask != null && chargingTask.getTaskId().equals(pathActionTask.getTaskId())){
                    trafficLockService.cancelTask(siteId,Util.createId(siteId,vehicleModel,vehicleCode),pathActionTask.getTaskId(),true);
                }
                taskDispatcher.end(chargingTask,chargingTask.getCurrentStepId());
                return true;
            }
            return false;
        }
    }


    /**
     * 让正在充电的Vehicle强制结束充电
     *
     * @param siteId
     * @param vehicleCode
     * @param chargerId
     * @return
     */
    @Override
    public boolean interruptCharging(Integer siteId, String vehicleCode, String vehicleModel, String chargerId, String interruptTaskId) {
        return true;
    }



    /**
     * 检查vehicle充电是否满足最短充电时间
     *
     * @return
     */
    @Override
    public boolean vehicleChargerMinTime(Integer siteId, String vehicleCode) {
        return false;
    }

    /**
     * 检测小车电池温度
     * @return
     */
    @Override
    public boolean checkVehicleBatteryTemperature(Integer siteId, String vehicleCode){
        return false;
    }
}
