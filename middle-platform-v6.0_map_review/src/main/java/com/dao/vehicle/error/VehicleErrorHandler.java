package com.dao.vehicle.error;

import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.scene.charger.VehicleChargeService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.webhook.service.WebHookPushService;
import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertItemType;
import com.dao.alert.entity.AlertType;
import com.dao.common.PropertyKey;
import com.dao.common.ResultCode;
import com.dao.entity.error.ErrorDefinition;
import com.dao.common.error.ErrorDefinitionService;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.log.RMSLogService;
import com.dao.dto.msg.vda5050.VehicleErrorDTO;
import com.dao.entity.vehicle.Vehicle;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskType;
import com.dao.tasklog.*;
import com.dao.util.Util;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.entity.VehicleErrorRecord;
import com.dao.vehicle.service.VehicleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

@Component
@Slf4j
public class VehicleErrorHandler implements VehicleErrorHandlerBase{

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ErrorDefinitionService errorDefinitionService;

    @LazyInjectOnce
    private TaskLogService taskLogService;

    @Autowired
    private AlertCenterService alertCenterService;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private WebHookPushService webHookPushService;

    @Override
    public void record(VehicleErrorDTO vehicleErrorDTO){
        //todo 记录小车错误判断当前 小车点位及错误码是否在内存中存在 存在则判断 时间 是否记录下一条 或者不存在直接记录
        String vehicleCode = vehicleErrorDTO.getVehicleCode();
        String errorCode = vehicleErrorDTO.getErrorID();
        Integer siteId = vehicleErrorDTO.getSiteId();
        String vehicleModel = vehicleErrorDTO.getVehicleModel();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String vehicleUniqueId= Util.createId(siteId,vehicleModel,vehicleCode);
        Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleModel);
        if(vehicle == null) return;
        VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoMap().get(vehicleUniqueId);
        if(vehicleInfo == null) return;
        VehicleModel model = commonSiteMemory.getVehicleModel(vehicleModel);
        if(model == null) return;
        String locationId= vehicleInfo.getCurrentLocationId();

        String key = vehicleUniqueId + "_" + errorCode + "_" + locationId;
        Long recordTime = commonSiteMemory.getVehicleErrorMap().get(key);
        //如果没有记录  或者在这个点相同小车和错误类型时间到达一定间隔
        boolean isRecord = false;
        if(recordTime == null){
            isRecord = true;
            commonSiteMemory.getVehicleErrorMap().put(key,System.currentTimeMillis());
        }
        VehicleErrorRecord vehicleErrorRecord = null;
        String taskId = null;
        Integer step = null;
        if (!StringUtils.isEmpty(vehicleErrorDTO.getTaskId())) {
            String[] s = vehicleErrorDTO.getTaskId().split(PropertyKey.HYPHEN);
            if (s.length == 2) {
                taskId = s[0];
                step = Integer.parseInt(s[1]);
            }
        }
        if(isRecord){
            vehicleErrorRecord = rmsLogService.vehicleHardWareError(vehicleErrorDTO.getSiteId(),
                    vehicleErrorDTO.getVehicleCode(), vehicleErrorDTO.getVehicleType(), vehicleErrorDTO.getVehicleModel(), locationId,taskId, errorCode, vehicleErrorDTO.getErrorStatus(),
                    vehicleErrorDTO.getErrorData(), step, "wcs.vehicleHardWareError.title.vehicleError", "wcs.vehicleHardWareError.detail.vehicleError",
                    errorCode, vehicleErrorDTO.getErrorStatus(), CollectionUtils.isEmpty(vehicleErrorDTO.getErrorData())? 0:vehicleErrorDTO.getErrorData().get("preData"),CollectionUtils.isEmpty(vehicleErrorDTO.getErrorData())? 0:vehicleErrorDTO.getErrorData().get("curData"));

            //todo 记录高温报警
            if(vehicleErrorDTO.isHighTemperatureError()){
                try {
                    LockChargerValue lockChargerValue = commonSiteMemory.getChargerLockedByVehicleCode(vehicleErrorDTO.getVehicleCode()
                            ,vehicleErrorDTO.getVehicleModel());
                    String chargerId = null;
                    if (lockChargerValue != null){
                        chargerId = lockChargerValue.getChargerId();
                    }

                    vehicle.setIsHighTemperature(true);
                    vehicleService.saveVehicle(vehicle);
                    VehicleWorkStatusDTO vehicleWorkStatusDTO = commonSiteMemory.getVehicleWorkStatus(vehicleErrorDTO.getVehicleCode(),vehicleErrorDTO.getVehicleModel());
                    if(vehicleWorkStatusDTO!=null){
                        vehicleWorkStatusDTO.setIsHighTemperature(true);
                    }
                    VehicleChargeService vehicleChargeService = SpringUtil.getBean(Constant.VEHICLE_CHARGE+model.getAdapterType(vehicle), VehicleChargeService.class);
                    vehicleChargeService.interruptChargerTask(vehicleErrorDTO.getSiteId(),vehicleErrorDTO.getVehicleCode(),vehicleErrorDTO.getVehicleModel(), chargerId, taskId);
                    String customCode = customTaskService.getNormalTaskCustomCode(vehicleErrorDTO.getSiteId(),vehicleUniqueId, VehicleTaskType.RUN_TO_SAFETY_AREA);
                    if(customCode == null){
                        throw new RMSException(ResultCode.FAILED.getCode(), "vehicleCode:[{}] is already in the target cell", vehicleUniqueId);
                    }
                    CustomTaskDTO customTaskDTO = new CustomTaskDTO();
                    customTaskDTO.setCode(customCode);
                    customTaskDTO.setCreateCode(UserThreadLocalManager.getUserName());
                    customTaskDTO.setSiteId(vehicleErrorDTO.getSiteId());
                    Map<String,Object> params = new HashMap<>();
                    params.put("vehicle",vehicleUniqueId);
                    params.put("appoint_vehicle",true);
                    customTaskDTO.setParams(params);
                    VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
                }catch (Exception e){
                    rmsLogService.error(vehicleErrorDTO.getSiteId(),"小车[{}]创建回安全区任务错误:{}",vehicleErrorDTO.getVehicleCode(),Util.getExceptionInfo(e));
                }
            }
        }
                //记录信息到日志中
        ErrorDefinition errorDefinition = errorDefinitionService.getErrorDefinition(errorCode,vehicle.getAdapterType());
        if(errorDefinition!=null){
            rmsLogService.debug(vehicleErrorDTO.getSiteId(),"小车[{}]上报故障Code[{}],开始记录任务日志",vehicleErrorDTO.getVehicleType() +"_" + vehicleErrorDTO.getVehicleCode(),vehicleErrorDTO.getErrorID());
            taskLogService.formatTaskLog(LogType.VEHICLE,taskId,vehicleErrorDTO.getVehicleCode(),vehicleErrorDTO.getVehicleType(),vehicleErrorDTO.getVehicleModel(),null,null,vehicleErrorDTO.getSiteId(),
                    errorCode,errorDefinition.getErrorName(),vehicleErrorDTO.getErrorData(),null,null,null,null,null);
            alertCenterService.recordAlertCenter(AlertType.VEHICLE_ALERT,errorDefinition.getLevel(),null,taskId,vehicleErrorDTO.getVehicleCode(),vehicleErrorDTO.getVehicleType(),vehicleErrorDTO.getVehicleModel(),siteId,
                    errorCode,errorDefinition.getErrorName(), "wcs.vehicleHardWareError.detail.vehicleError", AlertItemType.HARDWARE,errorCode,vehicleErrorDTO.getErrorStatus(),
                    CollectionUtils.isEmpty(vehicleErrorDTO.getErrorData())? 0:vehicleErrorDTO.getErrorData().get("preData"),CollectionUtils.isEmpty(vehicleErrorDTO.getErrorData())? 0:vehicleErrorDTO.getErrorData().get("curData"));
            //通过webHook推送别人信息
            VehicleErrorRecord pushErrorRecord = new VehicleErrorRecord();
            pushErrorRecord.setSiteId(siteId);
            pushErrorRecord.setTaskId(vehicleErrorDTO.getTaskId());
            pushErrorRecord.setErrorCode(errorCode);
            pushErrorRecord.setErrorName(errorDefinition.getErrorName());
            pushErrorRecord.setErrorContent("wcs.vehicleHardWareError.detail.vehicleError");
            pushErrorRecord.setCreateTime(LocalDateTime.now());
            pushErrorRecord.setVehicleCode(vehicleErrorDTO.getVehicleCode());
            webHookPushService.pushVehicleError(vehicleErrorDTO.getSiteId(), pushErrorRecord);
        }else{
            rmsLogService.error(vehicleErrorDTO.getSiteId(),"小车[{}]上报故障Code[{}],在故障定义中不存在",vehicleErrorDTO.getVehicleType() +"_" + vehicleErrorDTO.getVehicleCode(),vehicleErrorDTO.getErrorID());
        }

    }

    @Override
    public void handle(AlertCenter alertCenter, CommonSiteMemory commonSiteMemory){

    }
}
