package com.dao.charger.service;

import com.dao.alert.AlertCenterService;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.entity.AlertItemType;
import com.dao.alert.entity.AlertType;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.charger.repository.ChargerRepository;
import com.dao.charger.repository.ChargingRecordRepository;
import com.dao.common.ChargerStatusChangeConstant;
import com.dao.common.ChargerStatusEnum;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.dto.adapter.charger.ChargerAdapterLoginDTO;
import com.dao.dto.adapter.charger.ChargerStatusDTO;
import com.dao.entity.charger.Charger;
import com.dao.entity.charger.ChargingRecord;
import com.dao.entity.error.ErrorLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.translate.I18nService;
import com.dao.util.BeanCopyPropertiesUtils;
import com.dao.util.Constant;
import com.dao.util.ReentrantLockUtil;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 充电服务通用抽象方法实现
 *
 * @author: Wallen
 * @date: 2022/5/9 10:15
 */
@Component
@Slf4j
public class AbstractChargerServiceImpl implements AbstractChargerService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ChargerRepository chargerRepository;
    @Autowired
    private MessagePub messagePub;
    @Autowired
    private ChargerErrorRecordService chargerErrorRecordService;
    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;
    @Autowired
    private TaskLogService taskLogService;
    @Autowired
    private ChargingRecordRepository chargingRecordRepository;
    @Autowired
    private AlertCenterRepository alertCenterRepository;

    @Autowired
    private I18nService i18nService;

    @LazyInjectOnce
    private AlertCenterService alertCenterService;
    @Override
    public ResultDTO<Object> chargerAdapterRegister(ChargerAdapterLoginDTO chargerAdapterLoginDTO) {
        rmsLogService.debug(null, "收到充电adapter注册信息[{}]!", Util.GSON.toJson(chargerAdapterLoginDTO));
        ChargerAdapterLoginDTO chargerAdapter = GlobalMemory.getChargerAdapter(chargerAdapterLoginDTO.getCode());
        if (null == chargerAdapter) {
            GlobalMemory.addChargerAdapter(chargerAdapterLoginDTO);
        }
        return ResultDTO.success();
    }

    @Override
    public ResultDTO findCharger(ChargerStatusDTO chargerStatusDTO) {
        return findCharger(chargerStatusDTO, true);

    }

    /**
     * 发现充电桩
     *
     * @param chargerStatusDTO
     * @param forceResetLogin：是否强制设置工作站重新登陆
     */
    private ResultDTO findCharger(ChargerStatusDTO chargerStatusDTO, Boolean forceResetLogin) {
        String chargerId = chargerStatusDTO.getChargerId();
        String adapterType = chargerStatusDTO.getAdapterType();
        rmsLogService.info(null, "发现充电桩信息:[{}]", Util.GSON.toJson(chargerStatusDTO));
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("-1");
        if (StringUtils.isEmpty(adapterType)) {
            resultDTO.setMessage("adapter type not found");
            return resultDTO;
        }
        if (null == chargerId) {
            rmsLogService.debug(null, "充电桩[{}]登陆缺少必填字段!", chargerId);
            return resultDTO;
        }
        String key = "CHARGER_SAVE_LOCKER_" + adapterType + "_" + chargerId;
        boolean lockSuccess = ReentrantLockUtil.tryLock(key);
        if (lockSuccess) {
            String chargerKey = Util.getChargerKey(adapterType, chargerId);
            //先检查是否已注册，未注册直接覆盖
            Optional<Charger> optionalCharger = chargerRepository.findById(chargerKey);
            Charger charger = null;
            Integer siteId = null;
            if (optionalCharger.isPresent()) {
                charger = optionalCharger.get();
                siteId = charger.getSiteId();
            }
            if (null == charger) {
                //新增
                charger = new Charger();
                BeanUtils.copyProperties(chargerStatusDTO, charger, BeanCopyPropertiesUtils.getNullPropertyNames(chargerStatusDTO));
                charger.setOtherProperties(chargerStatusDTO.getOthers());
                charger.setId(chargerKey);
                charger.setAddTime(LocalDateTime.now());
            } else {
                rmsLogService.debug(siteId, "重复发现充电桩[{}]!", chargerId);
            }
            if (forceResetLogin) {
                charger.setAddTime(LocalDateTime.now());
            }
            charger.setLastTime(LocalDateTime.now());
            GlobalMemory.saveCharger(charger);
        }
        return new ResultDTO("0", "SUCCESS");
    }

    @Override
    public ResultDTO changeChargerStatus(ChargerStatusDTO chargerStatusDTO) {
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("-1");
        String chargerId = chargerStatusDTO.getChargerId();
        String adapterType = chargerStatusDTO.getAdapterType();
        if (StringUtils.isEmpty(adapterType) || StringUtils.isEmpty(chargerId)) {
            resultDTO.setMessage("changeChargerStatus parameter is empty:adapterType[" + adapterType
                    + "],chargerId[" + chargerId + "]");
            rmsLogService.warn(null, "changeChargerStatus parameter is empty:{}",
                    Util.GSON.toJson(chargerStatusDTO));
            return resultDTO;
        }

        String chargerKey = Util.getChargerKey(adapterType, chargerId);
        Charger charger = GlobalMemory.getChargerByChargerId(chargerKey);
        if (null == charger) {
            resultDTO.setMessage("charger[" + chargerId + "] memory not found");
            rmsLogService.warn(null, "changeChargerStatus charger memory not found:[{}]",
                    Util.GSON.toJson(chargerStatusDTO));
            //发现充电桩
            findCharger(chargerStatusDTO, false);
            return resultDTO;
        }
        rmsLogService.trace(charger.getSiteId(), "receive charger({}) status change:[{}]!",
                chargerStatusDTO.getChargerId(), Util.GSON.toJson(chargerStatusDTO));

        Integer siteId = charger.getSiteId();
        if (siteId == null) {
            charger.setChargerStatus(chargerStatusDTO.getChargerStatus());
            resultDTO.setMessage("charger [" + chargerId + "] not register");
            return resultDTO;
        }
        ChargerStatusEnum chargerStatus = chargerStatusDTO.getChargerStatus();
        ChargerStatusEnum oldStatus = charger.getChargerStatus();
        Boolean oldOfflineStatus = charger.getOfflineStatus();

        boolean chargerStatusChanged = !Objects.equals(chargerStatus, charger.getChargerStatus());
        //状态是否变化
        if (ChargerStatusEnum.AVAILABLE.equals(chargerStatus) || ChargerStatusEnum.LINKING.equals(chargerStatus)
                || ChargerStatusEnum.LINKED.equals(chargerStatus) || ChargerStatusEnum.CHARGING.equals(chargerStatus)) {
            //空闲可用/对接中/对接完成/充电中
            BeanUtils.copyProperties(chargerStatusDTO, charger, BeanCopyPropertiesUtils.getNullPropertyNames(chargerStatusDTO));
            if(chargerStatusDTO.getOthers() != null) {
                charger.getOtherProperties().putAll(chargerStatusDTO.getOthers());
            }
            if (ChargerStatusEnum.AVAILABLE.equals(chargerStatus) && ChargerStatusEnum.ASSIGNED.equals(oldStatus)) {
                //如果充电桩是已绑定，上报可用状态不做更新
                charger.setChargerStatus(oldStatus);
                chargerStatusChanged = false;
            }
            charger.setLastTime(LocalDateTime.now());
            if (charger.getOfflineStatus()) {
                //离线后再次上线，推送上线状态
                charger.setOfflineStatus(false);
            }
            //如果之前是离线或者异常状态，恢复正常需要清除Alert记录
            clearAlertCenterRecord(chargerId, siteId, oldStatus);
        } else if (ChargerStatusEnum.OFFLINE.equals(chargerStatus)) {
            if (charger.getOfflineStatus()) {
                chargerStatusChanged = false;
            }
            //离线
            charger.setOfflineStatus(true);
            //处理充电桩异常
            noticeVehicleToHandleChargerException(charger, siteId, ChargerStatusEnum.OFFLINE);
            //保存充电桩离线记录
            chargerErrorRecordService.saveChargerErrorRecord(siteId, chargerStatusDTO);
            //故障推送到消息中心
            pushToRecordAlertCenter(chargerStatusDTO.getOthers(), chargerId, adapterType, charger, siteId);
        } else if (ChargerStatusEnum.ERROR.equals(chargerStatus)) {
            //异常
            charger.setChargerStatus(ChargerStatusEnum.ERROR);
            if(chargerStatusDTO.getOthers() != null) {
                charger.getOtherProperties().putAll(chargerStatusDTO.getOthers());
            }
            charger.setLastTime(LocalDateTime.now());
            //处理充电桩异常
            noticeVehicleToHandleChargerException(charger, siteId, ChargerStatusEnum.ERROR);
            if (charger.getOfflineStatus()) {
                //离线后再次上线，推送上线状态
                charger.setOfflineStatus(false);
            }
            //保存充电桩错误记录
            chargerErrorRecordService.saveChargerErrorRecord(siteId, chargerStatusDTO);
            //故障推送到消息中心
            pushToRecordAlertCenter(chargerStatusDTO.getOthers(), chargerId, adapterType, charger, siteId);
        } else {
            resultDTO.setMessage("charger status [" + chargerStatus + "] not found");
            return resultDTO;
        }
        if (chargerStatusChanged) {
            charger.setUpdateTime(LocalDateTime.now());
            chargerRepository.save(charger);
        }

        //处理充电桩状态变化推送
        handleChargerStatusChangePush(charger, chargerStatus, oldStatus, oldOfflineStatus);
        resultDTO.setCode("0");
        return resultDTO;
    }

    /**
     * 通知适配器处理充电桩离线
     *
     * @param charger
     * @param siteId
     * @param chargerStatus
     */
    private void noticeVehicleToHandleChargerException(Charger charger, Integer siteId,
                                                       ChargerStatusEnum chargerStatus) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (siteMemory == null) {
            return;
        }
        LockChargerValue lockChargerValue = siteMemory.getChargerLockMap().get(charger.getMapChargerCode());
        if (lockChargerValue == null) {
            return;
        }
        String vehicleModel = lockChargerValue.getVehicleModel();
        if (vehicleModel == null) {
            return;
        }
        VehicleModel model = siteMemory.getVehicleModel(vehicleModel);
        if (model == null) {
            return;
        }
        Vehicle vehicle = siteMemory.getVehicleMap().get(Util.createId(siteId,vehicleModel,lockChargerValue.getVehicleCode()));
        if(vehicle == null){
            return;
        }
        String vehicleAdapterType = model.getAdapterType(vehicle);
        if (vehicleAdapterType == null) {
            return;
        }
        rmsLogService.debug(siteId, "noticeVehicleToHandleChargerException:{}", Constant.VEHICLE_CHARGE_HANDLER + vehicleAdapterType);
        AbstractChargerErrorService chargerErrorService
                = (AbstractChargerErrorService) SpringUtil.getBean(Constant.VEHICLE_CHARGE_HANDLER + vehicleAdapterType);

        chargerErrorService.chargerException(charger, chargerStatus);
    }

    /**
     * 如果之前是离线或者异常状态，恢复正常需要清除Alert记录
     *
     * @param chargerId
     * @param siteId
     * @param oldStatus
     */
    private void clearAlertCenterRecord(String chargerId, Integer siteId, ChargerStatusEnum oldStatus) {
        if (ChargerStatusEnum.OFFLINE.equals(oldStatus) || ChargerStatusEnum.ERROR.equals(oldStatus)) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            AlertCenter alertCenter = alertCenterService.deleteAlertCenterItem(AlertType.CHARGER_ALERT,
                    null, chargerId, "", "", ChargerStatusChangeConstant.ERROR_CODE,commonSiteMemory);
            if (alertCenter != null) {
                alertCenterRepository.save(alertCenter);
            }
        }
    }

    /**
     * 故障推送到消息中心
     *
     * @param errorMap
     * @param chargerId
     * @param adapterType
     * @param charger
     * @param siteId
     */
    private void pushToRecordAlertCenter(Map<String, Object> errorMap, String chargerId, String adapterType,
                                         Charger charger, Integer siteId) {
        AlertCenterService alertCenterService = SpringUtil.getBean(AlertCenterService.class);
        if (alertCenterService == null || errorMap == null || errorMap.isEmpty() || !errorMap.containsKey("errorCode")) {
            return;
        }

        String vehicleCode = null;
        String vehicleType = null;
        String vehicleModel = null;
        String taskId = null;
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LockChargerValue lockChargerValue = siteMemory.getChargerLockMap().get(charger.getMapChargerCode());
        if (lockChargerValue != null) {
            vehicleCode = lockChargerValue.getVehicleCode();
            taskId = siteMemory.getVehicleCurrentTaskId(vehicleCode,vehicleModel);
            vehicleModel = lockChargerValue.getVehicleModel();
            VehicleModel model = siteMemory.getVehicleModel(vehicleModel);
            if(model != null){
                vehicleType = model.getVehicleType();
            }
        }

        String errorCode = String.valueOf(errorMap.get("errorCode"));
        String errorName = i18nService.getValueFromI18n("adapter.chargerErrorDefinition.mushiny." + errorCode + ".errorName");
        String description = i18nService.getValueFromI18n("adapter.chargerErrorDefinition.mushiny." + errorCode + ".description");

        alertCenterService.recordAlertCenter(AlertType.CHARGER_ALERT, ErrorLevel.ERROR, chargerId, taskId, vehicleCode,
                vehicleType, adapterType, siteId, errorCode, errorName, description, AlertItemType.HARDWARE);
        taskLogService.formatTaskLog(LogType.CHARGER, taskId, vehicleCode, vehicleType, vehicleModel, chargerId,
                null, siteId, TaskLogConstant.CHARGER_ERROR, TaskLogConstant.CHARGER_ERROR_NAME,
                null, UserThreadLocalManager.getUserName(), null, null, null,
                LogLevel.ERROR);
    }

    /**
     * 处理充电桩状态变化推送
     *
     * @param charger
     * @param chargerStatus
     * @param oldStatus
     * @param oldOfflineStatus
     */
    private void handleChargerStatusChangePush(Charger charger, ChargerStatusEnum chargerStatus, ChargerStatusEnum oldStatus, Boolean oldOfflineStatus) {
        if (charger.getDisabled()) {
            //如果充电桩已经被禁用，新上报的状态只会推送离线/错误到前端
            if (ChargerStatusEnum.OFFLINE.equals(chargerStatus) || ChargerStatusEnum.ERROR.equals(chargerStatus)) {
                //rmsLogService.debug(charger.getSiteId(), "handleChargerStatusChangePush:{}-{}", chargerStatus.getName(), charger.getMergeStatus().getName());
                messagePub.sendChargerChange(charger.getSiteId(), charger.getMapChargerCode(),
                        chargerStatus.getIndex(), charger.getMergeStatus().getIndex());
            }
            return;
        }
        if (oldOfflineStatus) {
            if (charger.getOfflineStatus()) {
                //继续上报离线状态不需要推送到前端
                return;
            }
            //重新上线要推送上线通知
            //rmsLogService.debug(charger.getSiteId(), "handleChargerStatusChangePush:{}-{}", chargerStatus.getName(), charger.getMergeStatus().getName());
            messagePub.sendChargerChange(charger.getSiteId(), charger.getMapChargerCode(),
                    ChargerStatusEnum.ONLINE.getIndex(), charger.getMergeStatus().getIndex());
            return;
        }
        //检查充电桩状态是否变化
        boolean chargerStatusChanged = !Objects.equals(chargerStatus, oldStatus);
        if (chargerStatusChanged) {
            //如果充电桩上报可用，当前状态是绑定，不需要往前端推送
            if (ChargerStatusEnum.AVAILABLE.equals(chargerStatus) && ChargerStatusEnum.ASSIGNED.equals(oldStatus)) {
                return;
            }
            //如果新状态是对接成功，旧状态是对接中，不需要推送充电桩状态变化到前端
            if (ChargerStatusEnum.LINKED.equals(chargerStatus) && ChargerStatusEnum.LINKING.equals(oldStatus)) {
                return;
            }
            Integer iconStatusIndex = null;
            if (ChargerStatusEnum.ERROR.equals(chargerStatus) || ChargerStatusEnum.OFFLINE.equals(chargerStatus)) {
                iconStatusIndex = chargerStatus.getIndex();
            } else if (ChargerStatusEnum.ERROR.equals(oldStatus)) {
                iconStatusIndex = ChargerStatusEnum.EXIT_ERROR.getIndex();
            }
            //rmsLogService.debug(charger.getSiteId(), "handleChargerStatusChangePush:{}-{}", chargerStatus.getName(), charger.getMergeStatus().getName());
            messagePub.sendChargerChange(charger.getSiteId(), charger.getMapChargerCode(),
                    iconStatusIndex, charger.getMergeStatus().getIndex());
        }
    }

    @Override
    public Integer getSiteIdByChargerId(String chargerId) {
        if (StringUtils.isEmpty(chargerId)) {
            return null;
        }
        Charger charger = GlobalMemory.chargerMap.values().stream()
                .filter(item -> chargerId.equals(item.getChargerId())).findFirst().orElse(null);
        return charger == null ? null : charger.getSiteId();
    }

    @Override
    public ResultDTO updateChargingRecord(String chargerId, int timeType) {
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        ChargingRecord chargingRecord = GlobalMemory.chargingRecordMap.get(chargerId);
        if (chargingRecord == null) {
            return resultDTO;
        }
        boolean updateFlag = false;
        switch (timeType) {
            case 1:
                if (chargingRecord.getConnectingTime() == null) {
                    chargingRecord.setConnectingTime(LocalDateTime.now());
                    updateFlag = true;
                }
                break;
            case 2:
                if (chargingRecord.getConnectedTime() == null) {
                    chargingRecord.setConnectedTime(LocalDateTime.now());
                    updateFlag = true;
                }
                break;
            case 3:
                if (chargingRecord.getStartChargingTime() == null) {
                    chargingRecord.setStartChargingTime(LocalDateTime.now());
                    updateFlag = true;
                }
                break;
            case 4:
                if (chargingRecord.getActualChargingTime() == null) {
                    chargingRecord.setActualChargingTime(LocalDateTime.now());
                    updateFlag = true;
                }
                break;
            case 5:
                updateFlag = true;
                chargingRecord.setActualChargingEndTime(LocalDateTime.now());
                GlobalMemory.chargingRecordMap.remove(chargerId);
                break;
            default:
        }
        if (updateFlag) {
            chargingRecord.setUpdateTime(LocalDateTime.now());
            chargingRecordRepository.save(chargingRecord);
        }
        return resultDTO;
    }
}
