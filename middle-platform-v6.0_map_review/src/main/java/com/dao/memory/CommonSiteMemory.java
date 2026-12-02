package com.dao.memory;


import com.dao.charger.entity.ChargeRecord;
import com.dao.collision3.model.Box3;
import com.dao.collision3.storage.StorageContainerSys;
import com.dao.entity.device.DeviceAdapterModel;
import com.dao.entity.device.connect.ConnectionType;
import com.dao.entity.load.LoadSpecification;
import com.dao.station.StationStopDTO;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.dto.PrepareTaskDTO;
import com.dao.task.dto.TaskFailedResourceDTO;
import com.dao.tasklog.TaskLog;
import com.dao.traffic.TrafficStrategy;
import com.dao.traffic.dto.MarkPathLocationDTO;
import com.google.gson.reflect.TypeToken;
import com.dao.alert.entity.*;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.IdleHoursStrategy;
import com.dao.common.lock.*;
import com.dao.config.ActionConfigurationsEntity;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.action.ParamType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadType;
import com.dao.entity.lock.*;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleToolingModel;
import com.dao.entity.vehicle.VehicleType;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadCirculationRecord;
import com.dao.matrixMap.entity.logic.ZoneType;
import com.dao.orderpool.OrderDetailDTO;
import com.dao.orderpool.TaskOrder;
import com.dao.plugin.PluginProgram;
import com.dao.resource.entity.AppointResource;
import com.dao.resource.entity.CanUsePrepareResource;
import com.dao.resource.entity.CustomTaskTrigger;
import com.dao.resource.entity.ResourceGroupBind;
import com.dao.scene.charger.ChargerMessage;
import com.dao.scene.custom.entity.*;
import com.dao.station.StationTask;
import com.dao.sysaction.dto.DeviceStatusDTO;
import com.dao.sysaction.dto.PauseActionDTO;
import com.dao.task.dto.PrepareResourceDTO;
import com.dao.task.entity.*;
import com.dao.template.entity.CachedFormTemplate;
import com.dao.traffic.PathActionTask;
import com.dao.traffic.area.entity.LArea;
import com.dao.traffic.dto.MarkedRelation;
import com.dao.traffic.estop.entity.EStop;
import com.dao.traffic.log.TrafficLockRunningLogDTO;
import com.dao.util.*;
import com.dao.vehicle.dto.VehicleInfoType;
import com.dao.vehicle.dto.VehicleRunningInfoDTO;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.webhook.entity.MappingRelation;
import com.dao.webhook.entity.RegisterMessage;
import com.dao.webhook.entity.WebHook;
import com.dao.webhook.service.WebHookPushService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import net.jodah.expiringmap.ExpirationPolicy;
import net.jodah.expiringmap.ExpiringMap;
import org.bson.types.ObjectId;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.*;
import com.dao.util.NullSafeConcurrentMap;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description: 管理全部需要公用的资源
 * @date 2020/09/02
 */

@Slf4j
@Data
public class CommonSiteMemory extends BaseLockMethod {

    private Integer siteId;

    public CommonSiteMemory(Integer siteId) {
        this.siteId = siteId;
    }


    /**
     * site时区
     */
    private String timeZoneId;

    /**
     * 紧急停止
     */
    private Map<String, EStop> eStopMap = new NullSafeConcurrentMap<>();

    /**
     * 紧急停止
     */
    private Map<String, LArea> lAreaMap = new NullSafeConcurrentMap<>();

    /**
     * Vehicle是否可以进入急停区域
     */
    private Map<String, Boolean> vehicleEStopFlagMap = new NullSafeConcurrentMap<>();

    /**
     * 系统参数md5值
     */
    private Map<String, String> formTemplateCachedMD5 = new NullSafeConcurrentMap<>();

    /**
     * 系统参数
     */
    private Map<String, CachedFormTemplate> cachedFormTemplates = new NullSafeConcurrentMap<>();

    /**
     * vehicle的工作状态
     */
    private Map<String, VehicleWorkStatusDTO> vehicleWorkStatusMap = new NullSafeConcurrentMap<>();

    /**
     * vehicle锁 vehicle,taskId
     */
    private Map<String, String> vehicleLockerKeyMap = new NullSafeConcurrentMap<>();

    /**
     * 充电桩锁
     */
    private Map<String, LockChargerValue> chargerLockMap = new NullSafeConcurrentMap<>();

    /**
     * 设备锁
     */
    private Map<String, LockDeviceValue> deviceTaskLockMap = new NullSafeConcurrentMap<>();

    /**
     * 设备锁
     */
    private Map<String, LockDeviceValue> vehicleDeviceLockMap = new NullSafeConcurrentMap<>();

    /**
     * 设备锁格
     */
    private Map<String, Box3> deviceSysMap = new NullSafeConcurrentMap<>();

    /**
     * 目标点锁 locationId,value
     */
    private Map<String, LockCell> targetCellValueMap = new NullSafeConcurrentMap<>();

    /**
     * 小车目标点锁
     */
    private Map<String, LockCell> vehicleTargetCellMap = new NullSafeConcurrentMap<>();

    private Map<String, LockStoreCellValue> taskStorageLockMap = new NullSafeConcurrentMap<>();

    private Map<String, LockStoreCellValue> loadStorageLockMap = new NullSafeConcurrentMap<>();

    /**
     * 区域锁 locationId,value
     */
    private Map<String, LockAreaValue> areaLockMap = new NullSafeConcurrentMap<>();


    /**
     * 储位锁 code-储位code:value
     */
    //private Map<String, LockStoreCellValue> storeCellLockeMap = new NullSafeConcurrentMap<>();

    /**
     * 载具储位锁
     */
    //private Map<String, LockStoreCellValue> loadStoreCellMap = new NullSafeConcurrentMap<>();

    /**
     * 任务目标几何锁系统
     */
    //public static Map<String, GeometricSys3> geometricTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 临时不可走点锁 locationId:value
     */
    private Map<String, TemporaryLockCellValue> temporaryLockCellValueMap = new NullSafeConcurrentMap<>();

    /**
     * 载具锁 key:载具，value:taskId
     */
    private Map<String, String> loadLockMap = new NullSafeConcurrentMap<>();

    /**
     * 载具锁 key:载具，value:taskId
     */
    private Map<String, String> loadVehicleLockMap = new NullSafeConcurrentMap<>();

    /**
     * 载具订单锁 key:载具，value:taskOrderCode
     */
    private Map<String, String> loadTaskOrderLockMap = new NullSafeConcurrentMap<>();

    /**
     * 错误告警中心
     */
    private Map<String, AlertCenter> alertCenterMap = new NullSafeConcurrentMap<>();

    /**
     * VehicleRunningInfo小车行走状态和信息或任务信息  key-vehicleCode/taskId
     */
    private Map<String, Map<String, VehicleRunningInfoDTO>> vehicleRunningInfoMap = new NullSafeConcurrentMap<>();

    /**
     * 充电记录
     */
    private Map<String, ChargeRecord> chargeRecordMap = new NullSafeConcurrentMap<>();

    /**
     * 等待任务
     */
    private Map<String, VehicleTask> pipelineTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 任务资源失败
     */
    //private Map<String, VehicleTask> failedTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 任务资源失败 代替failedTaskMap
     */
    private Map<String, Map<String, VehicleTaskPrepare>> lastTaskFailedReasons = new NullSafeConcurrentMap<>();

    /**
     * 任务资源失败 代替failedTaskMap
     */
    private Map<String, Map<String, VehicleTaskPrepare>> taskFailedReasons = new NullSafeConcurrentMap<>();

    private Map<String, TaskLog> taskLogs = new NullSafeConcurrentMap<>();

    /**
     * 任务资源失败 代替failedTaskMap
     */
    private Map<String, VehicleTaskPrepare> vehicleCanNotUse = new NullSafeConcurrentMap<>();

    /**
     * 任务资源失败 代替failedTaskMap
     */
    private Map<String, VehicleTaskPrepare> taskCanNotPrepare = new NullSafeConcurrentMap<>();

    /**
     * 需要取消的任务
     */
    private Map<String, Boolean> cancelTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 执行任务
     */
    private Map<String, VehicleTask> executeTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 需要完成的任务
     */
    private Map<String, PathActionTask> finishTaskMap = new NullSafeConcurrentMap<>();

    private Map<String, PathActionTask> cancelTrafficMap = new NullSafeConcurrentMap<>();

    /**
     * 人工暂停任务
     */
    private List<String> pauseTaskMap = new CopyOnWriteArrayList<>();

    /**
     * 限流器
     */
    private Map<TaskLimitTime, Map<String,TaskLimiter>> taskLimit = new NullSafeConcurrentMap<>();

    /**
     * vehicle下一个点不走
     */
    private Map<String, VehicleNoChangeDTO> vehicleNextCellNoChangeMap = new NullSafeConcurrentMap<>();

    /**
     * 锁格任务
     */
    private Map<String, PathActionTask> pathActionTaskMap = new NullSafeConcurrentMap<>();


    /**
     * 锁格替换任务
     */
    private Map<String, PathActionTask> pathActionTaskChangeMap = new NullSafeConcurrentMap<>();


    /**
     * 需要离开的小车
     */
    private Map<String, ResourceLeave> needLeaveVehicle = new NullSafeConcurrentMap<>();

    /**
     * 需要回储位的载具
     */
    private Map<String, ResourceLeave> needLeaveLoad = new NullSafeConcurrentMap<>();

    /**
     * 需要充电的小车
     */
    private Map<String, ChargerMessage> needChargeVehicle = new NullSafeConcurrentMap<>();

    private Map<String, Long> leaveTime = new NullSafeConcurrentMap<>();

    /**
     * 自定义资源组
     */
    private Map<String, ResourceGroup> resourceGroupMap = new NullSafeConcurrentMap<>();

    /**
     * 自定义资源组绑定关系
     */
    private Map<String, List<String>> resourceBindMap = new NullSafeConcurrentMap<>();

    /**
     * 充电策略
     */
    private Map<String, ChargingStrategy> chargingStrategyMap = new NullSafeConcurrentMap<>();

    private Map<String, IdleHoursStrategy> idleHoursStrategyMap = new NullSafeConcurrentMap<>();


    //TODO 这个需要在启动的时候，从数据库加载
    /**
     * 动作配置信息
     */
    private Map<String, ActionConfigurationsEntity> actionConfigurationsMap = new NullSafeConcurrentMap<>();


    //TODO 这个需要在启动的时候，从数据库加载
    /**
     * 设备信息
     */
    //private Map<String, DeviceEntity> deviceMap = new NullSafeConcurrentMap<>();

    /**
     * 小车类型
     */
    private Map<String, VehicleType> vehicleTypeMap = new NullSafeConcurrentMap<>();

    /**
     * webHook类型的推送事件
     */
    private Map<String, RegisterMessage> registerTopicMap = new NullSafeConcurrentMap<>();

    /**
     * mq推送消息同时推送webhook关联url地址
     */
    private List<WebHook> webHookList = new ArrayList<>();

    /**
     * 自定义任务
     */
    private Map<String, CustomTask> customTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 数据库自定义任务
     */
    private Map<String, CustomTask> dbCustomTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 资源使用次数统计
     */
    private Map<String, Map<String, List<String>>> executeParamsCount = new NullSafeConcurrentMap<>();

    /**
     * pipeline可能占用资源
     */
    private Map<String, Map<String, List<String>>> pipelineParamsCount = new NullSafeConcurrentMap<>();
    /**
     * 载具
     */
    private Map<String, Load> loadMap = new NullSafeConcurrentMap<>();

    /**
     * 锁格执行情况实时日志
     */
    private Map<String, TrafficLockRunningLogDTO> trafficLockRunningLogMap = new NullSafeConcurrentMap<>();


    /**
     * 储位
     */
    private Map<String, Storage> storageMap = new NullSafeConcurrentMap<>();

    /**
     * 交互码储位
     */
    private Map<String, Storage> interActiveStorageMap = new NullSafeConcurrentMap<>();

    /**
     * 点位-储位
     */
    private Map<String, List<String>> cellStorageMap = new NullSafeConcurrentMap<>();

    /**
     * 触发器
     */
    private Map<String, CustomTaskTrigger> customTaskTriggerList = new HashMap<>();

    private Map<String, PauseActionDTO> pauseActionMap = new NullSafeConcurrentMap<>();


    /**
     * 通道预先标记
     */
    public Map<String, Map<String, MarkedRelation>> vehiclePreLockedMap = new NullSafeConcurrentMap<>();

    /**
     * 通道占用锁
     */
    public Map<String, Map<String, String>> tunnelVehicleMap = new NullSafeConcurrentMap<>();

    /**
     * 载具流转记录 用于判断区分是否是重复上报的 载具流转
     */
    public Map<String, LoadCirculationRecord> loadCirculationRecordMap = new NullSafeConcurrentMap<>();

    /**
     * 储位容器占位几何面积锁
     */
    public Map<String, StorageContainerSys> storageContainerSys = new NullSafeConcurrentMap<>();

    /**
     * 同一批载具订单，保证同一时间进入准备池
     */
    private Map<String, TaskOrder> prepareTaskOrderMap = new NullSafeConcurrentMap<>();

    /**
     * 载具订单池
     */
    private Map<String, TaskOrder> taskOrderMap = new NullSafeConcurrentMap<>();

    /**
     * 执中的载具
     */
    private Map<String, TaskOrder> executeTaskOrderMap = new NullSafeConcurrentMap<>();

    //需要取消的载具
    private Map<String, String> cancelTaskOrderMap = new NullSafeConcurrentMap<>();

    //站点任务
    private Map<String, StationTask> stationTaskMap = new NullSafeConcurrentMap<>();

    //需要取消的站点任务
    private Map<String, String> cancelStationTaskMap = new NullSafeConcurrentMap<>();

    //站点订单锁
    private Map<String, LockStationValue> stationLockMap = new NullSafeConcurrentMap<>();

    //站点排队
    private Map<String, String> stationWaitLockMap = new NullSafeConcurrentMap<>();

    private Map<String, String> stationWaitOrder = new NullSafeConcurrentMap<>();

    private Map<String, StationStopDTO> stationStopDTOMap = new NullSafeConcurrentMap<>();

    private Map<String, OrderDetailDTO> orderDetailDTOMap = new NullSafeConcurrentMap<>();

//    private Map<String, VehicleAction> deviceActionMap = new NullSafeConcurrentMap<>();

    private Map<String, VehicleAction> systemActionMap = new ConcurrentSkipListMap<>();

    /**
     * 设备状态
     * key-cellId
     * value-状态实体
     */
    private Map<Integer, DeviceStatusDTO> deviceStatusMap = new NullSafeConcurrentMap<>();

    /**
     * 设备和点位关系
     * key-locationId点位
     * value-设备id
     */
    private Map<String, String> deviceCellRelation = new HashMap<>();

    /**
     * 仿真轮次每一轮的统计报表次数 key-这一轮开始的时间，value-已经统计了几次
     * 需要在每一轮结束的时候清空并且在开始报表每一次统计的时候加次数
     */
    private Map<String, Integer> simulatorCountNum = new HashMap<>();

    private CanUsePrepareResource canUsePrepareResource = new CanUsePrepareResource();

    private Map<String, PluginProgram> pluginProgramMap = new NullSafeConcurrentMap<>();

    private Map<String, LoadType> loadTypeMap = new NullSafeConcurrentMap<>();

    private Map<String, LoadSpecification> loadSpecificationMap = new NullSafeConcurrentMap<>();

    private Map<String, StorageType> storageTypeMap = new NullSafeConcurrentMap<>();
    /**
     * 小车错误记录内存 有时限的map
     */
    private ExpiringMap<String, Long> vehicleErrorMap = ExpiringMap.builder()
            // 设置过期时间10秒
            .expiration(10000, TimeUnit.MILLISECONDS)
            .variableExpiration()
            // 设置过期协议  每次查询 更新失效时间
            .expirationPolicy(ExpirationPolicy.ACCESSED).build();

    /**
     * 轮次开始时间
     */
    private LocalDateTime roundStartTimes = null;

    /**
     * 轮次结束时间
     */
    private LocalDateTime roundEndTimes = null;

    /**
     * 轮次
     */
    private Integer currentRound = null;

    /**
     * 仿真是否开着
     */
    private Boolean simulatorStatus = false;

    /**
     * 仿真是否在预热
     */
    private Boolean isWarmUp = false;

    private LocalDateTime warmUpStartTime = null;

    private Long warmUpTime = null;

    /**
     * 仿真开启的触发器id
     */
    private List<String> simulatorTriggerIds = new ArrayList<>();

    private Integer simulatorReportCount = 0;

    /**
     * 资源使用情况
     */
    private PrepareResourceDTO prepareResourceDTO = null;

    /**
     * 小车任务实时交互信息(key:siteId vehicleModel vehicleCode)
     */
    private Map<String, VehicleTaskInteractiveData> taskInteractiveDataMap = new NullSafeConcurrentMap<>();
    /**
     * 小车工装模型，key：id
     */
    private Map<String, VehicleToolingModel> vehicleToolingModelMap = new NullSafeConcurrentMap<>();
    /**
     * 小车规格
     */
    public Map<String, VehicleModel> vehicleModelMap = new NullSafeConcurrentMap<>();

    /**
     * 当前任务策略
     */
    private TaskHoursStrategy currentTaskStrategy;

    /**
     * 当前锁格策略
     */
    private TrafficStrategy currentTrafficStrategy;

    /**
     * 当前section是否可以执行
     */
    private boolean disabled = false;

    /**
     * 任务失败资源
     */
    private TaskFailedResourceDTO taskFailedResourceDTO = new TaskFailedResourceDTO();

    /**
     * 小车信息
     */
    private Map<String, Vehicle> vehicleMap = new NullSafeConcurrentMap<>();
    /**
     * 小车状态
     */
    private Map<String, VehicleInfo> vehicleInfoMap = new NullSafeConcurrentMap<>();

    /**
     * 小车任务准备锁的路径锁格
     */
    public Map<String, Map<String,List<LockCell>>> nextLockCell = new NullSafeConcurrentMap<>();

    /**
     * 设备适配器信息
     */
    private static Map<ConnectionType, DeviceAdapterModel> deviceAdapterMap = new NullSafeConcurrentMap<>();

    private List<PrepareTaskDTO> prepareTaskList = new ArrayList<>();

    public Map<String, Map<String, MarkPathLocationDTO>> markPathLocationMap = new ConcurrentHashMap<>();

    /**
     * 自定义触发器内存信息
     */
    public Map<String, Map<String, Object>> customTriggerMap = new NullSafeConcurrentMap<>();

    public void setInteractiveData(VehicleTaskInteractiveData interactiveData) {
        this.taskInteractiveDataMap.put(interactiveData.getMapKey(), interactiveData);
    }

    public VehicleTaskInteractiveData getInteractiveData(String key) {
        if (StringUtils.isEmpty(key)) {
            return null;
        }
        return taskInteractiveDataMap.get(key);
    }

    public void setWarmUpTime(Long warmUpTime) {
        this.warmUpTime = warmUpTime;
    }

    public void setWarmUpStartTime(LocalDateTime localDateTime) {
        this.warmUpStartTime = localDateTime;
    }

    public void changeWarmUp(Boolean isWarmUp) {
        this.isWarmUp = isWarmUp;
    }

    public Integer getSimulatorCountNum(String roundTime) {
        return this.simulatorCountNum.get(roundTime);
    }

    public void setSimulatorCountNum(String roundTime, Integer count) {
        this.simulatorCountNum.put(roundTime, count);
    }

    public void clearSimulatorCountNum() {
        if (this.simulatorCountNum != null) {
            this.simulatorCountNum.clear();
        }
    }

    public void setSimulatorReportCount(Integer count) {
        this.simulatorReportCount = count;
    }

    public Integer getSimulatorReportCount() {
        return this.simulatorReportCount;
    }

    public void setSimulatorTriggerIds(Set<String> simulatorTriggerIds) {
        this.simulatorTriggerIds.clear();
        this.simulatorTriggerIds.addAll(simulatorTriggerIds);
    }

    public List<String> getSimulatorTriggerIds() {
        return this.simulatorTriggerIds;
    }

    public void setCurrentRoundTimes(LocalDateTime localDateTime) {
        this.roundStartTimes = localDateTime;
    }

    public void setRoundEndTime(LocalDateTime localDateTime) {
        this.roundEndTimes = localDateTime;
    }

    public void setCurrentRound(Integer round) {
        this.currentRound = round;
    }

    public void changeSimulator(Boolean status) {
        this.simulatorStatus = status;
    }

    /**
     * 查询时区id
     */
    public String getTimeZoneId() {
        return this.timeZoneId;
    }


    public void setTimeZoneId(String timeZoneId) {
        this.timeZoneId = timeZoneId;
    }


    /**
     * 保存设备和点位关系
     *
     * @param relation
     */
    public void saveDeviceCellRelation(Map<String, String> relation) {
        if (CollectionUtils.isEmpty(relation)) {
            return;
        }
        deviceCellRelation.putAll(relation);
    }

    public String getDeviceCode(String cellId) {
        return deviceCellRelation.get(cellId);
    }

    /**
     * 删除设备和点位关系
     *
     * @param locationId
     */
    public void deleteDeviceCellRelation(String locationId) {
        if (null == locationId) {
            return;
        }
        deviceCellRelation.remove(locationId);
    }

    /**
     * 保存cellId和设备状态关系
     *
     * @param deviceStatusDTO
     */
    public void saveDeviceStatus(DeviceStatusDTO deviceStatusDTO) {
        if (null == deviceStatusDTO || null == deviceStatusDTO.getDeviceCellId() || null == deviceStatusDTO.getDeviceCode()) {
            return;
        }
        //根据任务id找到对应的cellId
        deviceStatusMap.put(deviceStatusDTO.getDeviceCellId(), deviceStatusDTO);
    }


    public void saveDeviceStatus(Integer cellId, DeviceStatusDTO deviceStatusDTO) {
        if (null == deviceStatusDTO || null == deviceStatusDTO.getDeviceCode()) {
            return;
        }
        deviceStatusMap.put(cellId, deviceStatusDTO);
    }

    public void deleteDeviceStatus(Integer cellId) {
        if (null == cellId) {
            return;
        }
        deviceStatusMap.remove(cellId);
    }

    /**
     * 根据cellId获取设备状态
     *
     * @param cellId
     * @return
     */
    public DeviceStatusDTO getDeviceStatusByCellId(Integer cellId) {
        return deviceStatusMap.get(cellId);
    }

    /**
     * 根据设备code查询设备状态
     *
     * @param deviceCode
     * @return
     */
    public DeviceStatusDTO getDeviceStatusByDeviceCode(String deviceCode) {
        if (CollectionUtils.isEmpty(deviceStatusMap) || StringUtils.isEmpty(deviceCode)) {
            return null;
        }
        List<DeviceStatusDTO> deviceStatusDTOList = deviceStatusMap.values().stream().filter(deviceStatusDTO -> deviceCode.equals(deviceStatusDTO.getDeviceCode())).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(deviceStatusDTOList)) {
            return deviceStatusDTOList.get(0);
        } else {
            return null;
        }
    }

    /**
     * 保存急停配置
     *
     * @param code
     * @param eStop
     */
    public void saveEStop(String code, EStop eStop) {

        if (code == null || eStop == null) {
            return;
        }

        eStopMap.put(code, eStop);
    }

    /**
     * 删除急停配置
     *
     * @param code
     */
    public void removeEStop(String code) {

        if (code == null) {
            return;
        }

        eStopMap.remove(code);
    }

    /**
     * code获取急停配置
     *
     * @param code
     */
    public EStop getEStop(String code) {

        if (code == null) {
            return null;
        }
        return eStopMap.get(code);
    }

    /**
     * 获取siteId所有急停配置
     *
     * @param
     */
    public Map<String, EStop> getEStopMap() {

        return eStopMap;
    }

    /**
     * 保存急停配置
     *
     * @param code
     * @param lArea
     */
    public void saveLArea(String code, LArea lArea) {

        if (code == null || lArea == null) {
            return;
        }

        lAreaMap.put(code, lArea);
    }

    /**
     * 删除急停配置
     *
     * @param code
     */
    public void removeLArea(String code) {

        if (code == null) {
            return;
        }

        lAreaMap.remove(code);
    }

    /**
     * code获取急停配置
     *
     * @param code
     */
    public LArea getLArea(String code) {

        if (code == null) {
            return null;
        }
        return lAreaMap.get(code);
    }

    /**
     * 获取siteId所有急停配置
     *
     * @param
     */
    public Map<String, LArea> getLAreaMap() {

        return lAreaMap;
    }

    /**
     * 保存Vehicle是否可通过急停区域标志
     *
     * @param vehicleUniqueId
     * @param eStopFlag
     */
    public void saveVehicleEStopFlag(String vehicleUniqueId, Boolean eStopFlag) {

        if (vehicleUniqueId == null) {
            return;
        }

        vehicleEStopFlagMap.put(vehicleUniqueId, null == eStopFlag ? false : eStopFlag);
    }

    /**
     * 删除Vehicle是否可通过急停区域标志
     *
     * @param vehicleUniqueId
     */
    public void removeVehicleEStopFlag(String vehicleUniqueId) {

        if (vehicleUniqueId == null) {
            return;
        }

        vehicleEStopFlagMap.remove(vehicleUniqueId);
    }

    /**
     * 获取Vehicle是否可通过急停区域标志
     *
     * @param vehicleUniqueId
     */
    public boolean getVehicleEStopFlag(String vehicleUniqueId) {

        if (vehicleUniqueId == null) {
            return false;
        }
        Boolean flag = vehicleEStopFlagMap.get(vehicleUniqueId);
        if (null == flag) {
            return false;
        } else {
            return true;
        }
    }

    /**
     * 获取系统参数md5值
     *
     * @param vehicleType
     * @return
     */
    public String getFormTemplateMD5(String vehicleType) {
        return formTemplateCachedMD5.get(vehicleType);
    }

    /**
     * 保存系统参数md5值
     *
     * @param vehicleType
     * @param md5
     */
    public void saveFormTemplateMD5(String vehicleType, String md5) {
        formTemplateCachedMD5.put(vehicleType, md5);
    }

    /**
     * 获取系统参数
     *
     * @param vehicleType
     * @return
     */
    public CachedFormTemplate getCachedFormTemplate(String vehicleType) {
        return cachedFormTemplates.get(vehicleType);
    }

    /**
     * 保存系统参数
     *
     * @param CachedFormTemplate
     */
    public void saveCachedFormTemplate(CachedFormTemplate CachedFormTemplate) {
        cachedFormTemplates.put(CachedFormTemplate.getFormTemplate().getVehicleType(), CachedFormTemplate);
    }

    /**
     * 根据id获取小车内存
     *
     * @param vehicleCode
     */
    public Vehicle getVehicleByVehicleCode(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return null;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        return vehicleMap.get(id);
    }


    /**
     * 根据id获取小车内存
     *
     * @param vehicleCode
     */
    public VehicleInfo getVehicleInfoByVehicleCode(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return null;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        return vehicleInfoMap.get(id);
    }

    /**
     * 获取vehicle的工作状态
     *
     * @param vehicleCode
     * @return
     */
    public VehicleWorkStatusDTO getVehicleWorkStatus(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return null;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        return vehicleWorkStatusMap.get(id);
    }

    public VehicleWorkStatusDTO getCopyVehicleWorkStatus(String vehicleCode, String vehicleModel) {
        VehicleWorkStatusDTO vehicleWorkStatusDTO = getVehicleWorkStatus(vehicleCode, vehicleModel);
        if (vehicleWorkStatusDTO != null) {
            return Util.GSON.fromJson(Util.GSON.toJson(vehicleWorkStatusDTO), VehicleWorkStatusDTO.class);
        }
        return null;
    }

    /**
     * 保存vehicle的工作状态
     *
     * @param workStatusDTO
     */
    public void saveVehicleWorkStatus(VehicleWorkStatusDTO workStatusDTO) {
        if (workStatusDTO == null || workStatusDTO.getId() == null) {
            return;
        }
        vehicleWorkStatusMap.put(workStatusDTO.getId(), workStatusDTO);
    }

    /**
     * 获取全部vehicle的工作状态
     *
     * @return
     */
    public List<VehicleWorkStatusDTO> getAllVehicleWorkStatus() {
        return new ArrayList<>(vehicleWorkStatusMap.values());
    }

    /**
     * 删除vehicle的工做状态
     *
     * @param vehicleCode
     */
    public void removeFromVehicleWorkStatusMap(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        vehicleWorkStatusMap.remove(id);
    }

    /**
     * 保存vehicle的状态
     *
     * @param vehicleCode
     * @param vehicleStatus
     * @return
     */
    public VehicleWorkStatusDTO saveVehicleStatus(String vehicleCode, VehicleStatus vehicleStatus, String vehicleType, String vehicleModel) {
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        VehicleWorkStatusDTO vehicleWorkStatusDTO = getVehicleWorkStatus(vehicleCode, vehicleModel);
        Vehicle vehicle = vehicleMap.get(Util.createId(siteId, vehicleModel, vehicleCode));
        if (null == vehicleWorkStatusDTO) {
            vehicleWorkStatusDTO = new VehicleWorkStatusDTO(vehicleStatus, vehicleCode, System.currentTimeMillis(), vehicleType, vehicle.getVehicleModel());
            vehicleWorkStatusDTO.setSiteId(siteId);
            vehicleWorkStatusDTO.setId(id);
        } else {
            vehicleWorkStatusDTO.setVehicleStatus(vehicleStatus);
            vehicleWorkStatusDTO.setTimeStamp(System.currentTimeMillis());
        }
        //如果 小车有高温报警标记高温状态
        if (vehicle != null && vehicle.getIsHighTemperature()) {
            vehicleWorkStatusDTO.setIsHighTemperature(true);
        }
        if (!VehicleStatus.StandBy.equals(vehicleStatus)) {
            vehicleWorkStatusDTO.setVehicleWaitTask(null);
        }
        vehicleWorkStatusMap.put(id, vehicleWorkStatusDTO);
        return vehicleWorkStatusDTO;
    }

    /**
     * 查询小车被哪个任务锁了
     *
     * @param vehicleCode
     * @return
     */
    public String getVehicleCurrentTaskId(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return null;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        return vehicleLockerKeyMap.get(id);
    }

    /**
     * 查询任务锁了哪个小车
     *
     * @param taskId
     * @return
     */
    public String getTaskCurrentVehicle(String taskId) {
        if (taskId == null) {
            return null;
        }
        String vehicle = null;
        VehicleTask task = pipelineTaskMap.get(taskId);
        if(task == null){
            task = executeTaskMap.get(taskId);
        }
        if(task == null){
            return null;
        }
        if(task.getCurrentVehicleCode() == null){
            return null;
        }
        String vehicleUniqueId = Util.createId(siteId,task.getVehicleModel(),task.getCurrentVehicleCode());
        if(taskId.equals(vehicleLockerKeyMap.get(vehicleUniqueId))){
            vehicle = vehicleUniqueId;
        }else{
            Iterator<String> keys = vehicleLockerKeyMap.keySet().iterator();
            while (keys.hasNext()) {
                vehicleUniqueId = keys.next();
                if (taskId.equals(vehicleLockerKeyMap.get(vehicleUniqueId))) {
                    vehicle = vehicleUniqueId;
                    break;
                }
            }
        }

        return vehicle;
    }

    /**
     * 尝试锁定vehicle
     *
     * @param vehicleCode
     * @param taskId
     */
    public boolean canLockVehicle(String vehicleCode, String vehicleModel, String taskId) {
        if (StringUtils.isEmpty(taskId)) {
            return false;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        String oldTaskId = vehicleLockerKeyMap.putIfAbsent(id, taskId);
        return oldTaskId == null || oldTaskId.equals(taskId);
    }

    /**
     * 任务锁定小车
     *
     * @param vehicleCode
     * @param taskId
     */
    public void lockVehicle(String vehicleCode, String vehicleModel, String taskId) {
        if (StringUtils.isEmpty(taskId)) {
            return;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        vehicleLockerKeyMap.put(id, taskId);
    }


    /**
     * 解锁小车
     *
     * @param vehicleCode
     * @param vehicleUniqueId
     * @param taskId
     */
    public boolean unLockVehicleByTaskId(String vehicleCode, String vehicleUniqueId, String taskId) {
        if (vehicleUniqueId == null) {
            return false;
        }
        if (taskId == null) {
            vehicleLockerKeyMap.remove(vehicleUniqueId);
        } else {
            String bindTask = vehicleLockerKeyMap.get(vehicleUniqueId);
            if (bindTask != null && !taskId.equals(bindTask)) {
                return false;
            }
            vehicleLockerKeyMap.remove(vehicleUniqueId);
        }
        return true;
    }

    /**
     * 锁充电桩
     *
     * @param hardWareId
     * @param vehicleCode
     */
    public Boolean lockCharger(String taskId, String hardWareId, String chargerCode, String vehicleCode, String vehicleModel) {
        LockChargerValue lockChargerValue = new LockChargerValue(hardWareId, chargerCode, vehicleCode, System.currentTimeMillis(), vehicleModel, taskId);
        LockChargerValue old = chargerLockMap.putIfAbsent(chargerCode, lockChargerValue);
        if (old == null || (old.getTaskId().equals(taskId) && old.getVehicleCode().equals(vehicleCode) && old.getVehicleModel().equals(vehicleModel))) {

            return true;
        }
        return false;
    }

    /**
     * 查询目标点锁
     *
     * @param
     * @return
     */
    public Map<String, LockCell> getAllVehicleCellValue() {
        return vehicleTargetCellMap;
    }

    /**
     * 查询目标点锁
     *
     * @param
     * @return
     */
    public Map<String, LockCell> getAllTargetCellValue() {
        return targetCellValueMap;
    }


    /**
     * 小车锁区域
     *
     * @param vehicleInfo
     * @return
     */
    public void lockAreaByVehicle(VehicleInfo vehicleInfo) {
        if (vehicleInfo == null) {
            return;
        }
        if (!CollectionUtils.isEmpty(lAreaMap) && vehicleInfo.getCurrentLocationId() != null) {
            for (LArea area : lAreaMap.values()) {
                if (area != null && area.isActivated() && ZoneType.TrafficLock.equals(area.getAreaMode()) && area.getAreaLocationIds() != null && area.getAreaLocationIds().contains(vehicleInfo.getCurrentLocationId())) {
                    String areaCode = area.getCode();
                    LockAreaValue lockAreaValue = new LockAreaValue();
                    List<String> vehicles = new ArrayList<>();
                    vehicles.add(vehicleInfo.getId());
                    lockAreaValue.setVehicleUniqueIds(vehicles);
                    lockAreaValue.setAreaCode(areaCode);
                    LockAreaValue areaValue = areaLockMap.putIfAbsent(areaCode, lockAreaValue);
                    if (areaValue != null) {
                        vehicles = areaValue.getVehicleUniqueIds();
                        if (!vehicles.contains(vehicleInfo.getId())) {
                            vehicles.add(vehicleInfo.getId());
                        }
                    }
                }
            }
        }
        if (vehicleInfo.getCurrentLocationId() != null) {
            unlockAreaByTask(vehicleInfo.getCurrentLocationId(), null, vehicleInfo.getId());
        }
    }

    /**
     * 小车锁区域
     *
     * @param vehicleInfo
     * @return
     */
    public void unlockAreaByPercentVehicle(VehicleInfo vehicleInfo) {
        if (vehicleInfo == null) {
            return;
        }
        if (!CollectionUtils.isEmpty(lAreaMap) && vehicleInfo.getCurrentLocationId() != null) {
            for (LArea area : lAreaMap.values()) {
                if (area != null && (area.getAreaLocationIds() == null || !area.getAreaLocationIds().contains(vehicleInfo.getCurrentLocationId()))) {
                    String areaCode = area.getCode();
                    LockAreaValue lockAreaValue = areaLockMap.get(areaCode);
                    if (lockAreaValue != null && lockAreaValue.getVehicleUniqueIds() != null) {
                        lockAreaValue.getVehicleUniqueIds().remove(vehicleInfo.getId());
                    }
                }
            }
        }
    }

    /**
     * 小车解锁区域
     *
     * @param
     * @return
     */
    public void unlockAreaByVehicle(String vehicleUniqueId) {
        if (vehicleUniqueId == null) {
            return;
        }
        if (!CollectionUtils.isEmpty(lAreaMap)) {
            for (LArea area : lAreaMap.values()) {
                if (area != null) {
                    String areaCode = area.getCode();
                    LockAreaValue lockAreaValue = areaLockMap.get(areaCode);
                    if (lockAreaValue != null && lockAreaValue.getVehicleUniqueIds() != null) {
                        lockAreaValue.getVehicleUniqueIds().remove(vehicleUniqueId);
                    }
                }
            }
        }
    }

    /**
     * 任务尝试锁目标点，可以锁就锁中
     *
     * @param targetCellId
     * @param taskId
     * @param vehicleInfo
     * @return
     */
    public void lockCellAreaTask(String targetCellId, String taskId, VehicleInfo vehicleInfo) {
//        Cell cell = getAllSiteCellMap().get(String.valueOf(targetCellId));
//        if(cell != null && cell.getLogicId() != null && cell.getLogicId() != -1 && cachedMapDTO != null){
//            MatrixMap matrixMap = getCachedMapDTO().getMap();
//            if(matrixMap != null){
//                if(!CollectionUtils.isEmpty(lAreaMap)){
//                    for(LArea area : lAreaMap.values()){
//                        if(area != null && area.isActivated() && ZoneType.TrafficLock.equals(area.getAreaMode()) && area.getAreaLocationIds() != null && area.getAreaLocationIds().contains(cell.getLocationId())){
//                            String areaCode = area.getCode();
//                            LockAreaValue lockAreaValue = new LockAreaValue();
//                            Map<String,String> tasks = new HashMap<>();
//                            tasks.put(vehicleInfo.getId(),taskId);
//                            lockAreaValue.setTaskVehicleUniqueIds(tasks);
//                            lockAreaValue.setAreaCode(areaCode);
//                            LockAreaValue areaValue = areaLockMap.putIfAbsent(areaCode,lockAreaValue);
//                            if(areaValue != null && areaValue.getVehicleUniqueIds() != null && !areaValue.getVehicleUniqueIds().contains(vehicleInfo.getId())){
//                                tasks = areaValue.getTaskVehicleUniqueIds();
//                                if(!tasks.containsKey(vehicleInfo.getId())){
//                                    tasks.put(vehicleInfo.getId(),taskId);
//                                }
//                            }
//                        }
//                    }
//                }
//            }
//        }

    }


    /**
     * 任务尝试锁目标点，可以锁就锁中
     *
     * @param targetLocationId
     * @param taskId
     * @param vehicleInfo
     * @return
     */
    public boolean canLockCellAreaTask(String targetLocationId, String taskId, VehicleInfo vehicleInfo) {
//        Cell cell = getAllSiteCellMap().get(String.valueOf(targetCellId));
//        if (cell == null) {
//            return false;
//        }
//        if (cachedMapDTO == null) {
//            return false;
//        }
//        MatrixMap matrixMap = getCachedMapDTO().getMap();
//        if (matrixMap == null) {
//            return false;
//        }
//        if (cell.getLogicId() == null || cell.getLogicId() == -1) {
//            return true;
//        }
//        if (CollectionUtils.isEmpty(lAreaMap)) {
//            return true;
//        }
        boolean flag = true;
//        for(LArea area : lAreaMap.values()){
//            if(area != null && area.isActivated() && ZoneType.TrafficLock.equals(area.getAreaMode())){
//                if(area.getAreaLocationIds() != null && area.getAreaLocationIds().contains(cell.getLocationId())){
//                    flag = canLockAreaTask(area,taskId,vehicleInfo);
//                    if(!flag){
//                        break;
//                    }
//                }
//                //todo 点在区域外面，需要判断小车在当前点是否跟区域碰撞
//            }
//        }
//        if(!flag){
//            unlockAreaByTask(taskId,vehicleInfo.getId());
//        }
        return flag;

    }

    /**
     * 解除任务指定的区域
     *
     * @param locationId
     * @return
     */
    public void unlockAreaByTask(String locationId, String taskId, String vehicleUniqueId) {

        if (locationId == null) {
            unlockAreaByTask(taskId, vehicleUniqueId);
        } else {
            if (!CollectionUtils.isEmpty(lAreaMap)) {
                for (LArea area : lAreaMap.values()) {
                    if (area != null && area.getAreaLocationIds() != null && area.getAreaLocationIds().contains(locationId)) {
                        LockAreaValue lockAreaValue = areaLockMap.get(area.getCode());
                        if (lockAreaValue != null && lockAreaValue.getTaskVehicleUniqueIds() != null) {
                            if (vehicleUniqueId != null) {
                                if (taskId == null || taskId.equals(lockAreaValue.getTaskVehicleUniqueIds().get(vehicleUniqueId))) {
                                    lockAreaValue.getTaskVehicleUniqueIds().remove(vehicleUniqueId);
                                }
                            } else {
                                Iterator<String> set = lockAreaValue.getTaskVehicleUniqueIds().keySet().iterator();
                                while (set.hasNext()) {
                                    String id = set.next();
                                    String lockTaskId = lockAreaValue.getTaskVehicleUniqueIds().get(id);
                                    if (taskId == null || taskId.equals(lockTaskId)) {
                                        set.remove();
                                        lockAreaValue.getTaskVehicleUniqueIds().remove(id);
                                    }
                                }
                            }

                        }
                    }
                }
            }
        }
    }

    /**
     * 解除任务指定的区域
     *
     * @param taskId
     * @return
     */
    public void unlockAreaByTask(String taskId, String vehicleUniqueId) {

        Iterator<String> iter = areaLockMap.keySet().iterator();
        while (iter.hasNext()) {
            String key = iter.next();
            LockAreaValue lockAreaValue = areaLockMap.get(key);
            if (lockAreaValue != null && lockAreaValue.getTaskVehicleUniqueIds() != null) {
                if (vehicleUniqueId != null) {
                    if (taskId == null || taskId.equals(lockAreaValue.getTaskVehicleUniqueIds().get(vehicleUniqueId))) {
                        lockAreaValue.getTaskVehicleUniqueIds().remove(vehicleUniqueId);
                    }
                } else {
                    Iterator<String> set = lockAreaValue.getTaskVehicleUniqueIds().keySet().iterator();
                    while (set.hasNext()) {
                        String id = set.next();
                        String lockTaskId = lockAreaValue.getTaskVehicleUniqueIds().get(id);
                        if (taskId == null || taskId.equals(lockTaskId)) {
                            set.remove();
                            lockAreaValue.getTaskVehicleUniqueIds().remove(id);
                        }
                    }
                }
            }
        }
    }


    /**
     * 获取所有不是指定vehicle锁的临时不可走点
     *
     * @param vehicleInfo
     * @return
     */
    public List<String> getTemporaryLockCellsWhichNotLockedByVehicle(VehicleInfo vehicleInfo) {
        Iterator<TemporaryLockCellValue> temporaryLockCellValueIterator = temporaryLockCellValueMap.values().iterator();
        List<String> cells = new ArrayList<>();
        TemporaryLockCellValue temporaryLockCellValue;
        while (temporaryLockCellValueIterator.hasNext()) {
            temporaryLockCellValue = temporaryLockCellValueIterator.next();
            if (vehicleInfo != null && (temporaryLockCellValue.getVehicleUniqueId() == null || temporaryLockCellValue.getVehicleUniqueId().equalsIgnoreCase(vehicleInfo.getId()))) {
                continue;
            }
            cells.add(temporaryLockCellValue.getLocationId());
        }

        return cells;
    }

    /**
     * 获取指定vehicle当前绑定的临时不可走点
     *
     * @param vehicleInfo
     * @return
     */

    public List<String> getTemporaryLockCellsByVehicle(VehicleInfo vehicleInfo) {
        List<String> cells = new ArrayList<>();
        if (vehicleInfo == null) {
            return cells;
        }
        Iterator<String> iter = temporaryLockCellValueMap.keySet().iterator();
        while (iter.hasNext()) {
            String key = iter.next();
            TemporaryLockCellValue temporaryLockCellValue = temporaryLockCellValueMap.get(key);
            if (vehicleInfo.getId().equals(temporaryLockCellValue.getVehicleUniqueId())) {
                cells.add(temporaryLockCellValue.getLocationId());
            }
        }
        return cells;
    }

    /**
     * 设置临时不可走点 点位->小车
     *
     * @param vehicleInfo
     * @param locationId
     * @return
     */

    public Boolean lockTemporaryLockCell(VehicleInfo vehicleInfo, String locationId) {
        String vehicleUniqueId = null;
        String vehicleCode = null;
        if (vehicleInfo != null) {
            vehicleUniqueId = vehicleInfo.getId();
            vehicleCode = vehicleInfo.getVehicleCode();
        }
        TemporaryLockCellValue temporaryLockCellValue = new TemporaryLockCellValue(vehicleUniqueId, vehicleCode, locationId, System.currentTimeMillis());
        TemporaryLockCellValue result = lock(temporaryLockCellValueMap, locationId, temporaryLockCellValue);
        return result == null || (result.getVehicleUniqueId() != null && result.getVehicleUniqueId().equals(vehicleUniqueId));
    }

    /**
     * 获取某siteId下所有临时不可走点
     *
     * @return
     */

    public Set<String> getAllTemporaryLockCellsBySiteId() {
        Collection<TemporaryLockCellValue> temporaryLockCellValues = temporaryLockCellValueMap.values();
        Set<String> cells = new HashSet<>();
        for (TemporaryLockCellValue temporaryLockCellValue : temporaryLockCellValues) {
            cells.add(temporaryLockCellValue.getLocationId());
        }
        return cells;
    }

    /**
     * 删除小车绑定的临时不可走点
     *
     * @param vehicleInfo
     * @param locationId
     * @return
     */

    public Boolean unlockTemporaryLockCell(VehicleInfo vehicleInfo, String locationId) {
        if (vehicleInfo == null) {
            return false;
        }
        TemporaryLockCellValue result = temporaryLockCellValueMap.get(locationId);
        if (result == null) {
            return true;
        } else if (vehicleInfo.getId().equals(result.getVehicleUniqueId())) {
            temporaryLockCellValueMap.remove(locationId);
            return true;
        } else {
            return false;
        }

    }

    /**
     * 获取某siteId下所有临时不可走点和其绑定信息
     *
     * @return
     */

    public Collection<TemporaryLockCellValue> getAllTemporaryLockCellValues() {
        return temporaryLockCellValueMap.values();
    }


    /**
     * 删除小车所有绑定的临时不可走点
     *
     * @param vehicleInfo
     * @return
     */

    public void unlockTemporaryLockCellsByVehicle(VehicleInfo vehicleInfo) {
        List<String> tempLockerCells = getTemporaryLockCellsByVehicle(vehicleInfo);
        if (null != tempLockerCells) {
            for (String locationId : tempLockerCells) {
                unlockTemporaryLockCell(vehicleInfo, locationId);
            }
        }
        return;
    }

    /**
     * 删除临时不可走点,无视绑定的小车
     *
     * @param locationId
     * @return
     */

    public void unlockTemporaryLockCell(String locationId) {
        TemporaryLockCellValue result = getLockValueByKey(temporaryLockCellValueMap, locationId);
        if (result != null) {
            unlock(temporaryLockCellValueMap, locationId);
        }
        return;
    }

    /**
     * 锁货物
     *
     * @param taskId
     * @param loadUniqueId
     */
    public void lockLoad(String taskId, String loadUniqueId) {
        if (taskId == null || loadUniqueId == null) {
            return;
        }
        loadLockMap.put(loadUniqueId, taskId);
    }

    /**
     * 根据任务获取载具
     *
     * @param taskId
     */
    public List<Load> getLoadByTask(String taskId) {
        if (taskId == null) {
            return null;
        }
        List<Load> loads = new ArrayList<>();
        Iterator<String> loadKeyMap = loadLockMap.keySet().iterator();
        while (loadKeyMap.hasNext()) {
            String loadUniqueId = loadKeyMap.next();
            if (loadUniqueId != null && taskId.equals(loadLockMap.get(loadUniqueId))) {
                Load load = getLoadById(loadUniqueId);
                loads.add(load);
            }
        }
        return loads;
    }

    /**
     * 任务是否可以锁pod，true：可以，false：不可以
     *
     * @param loadUniqueId
     * @return
     */
    public Boolean canLockLoad(String loadUniqueId, String taskId) {
        if (StringUtils.isEmpty(loadUniqueId)) {
            return false;
        }
        String oldTask = loadLockMap.putIfAbsent(loadUniqueId, taskId);
        return oldTask == null || oldTask.equals(taskId);
    }

    /**
     * 批量锁载具
     *
     * @param loadUniqueIds
     * @param taskId
     * @return
     */
    public Boolean canLockLoads(List<String> loadUniqueIds, String taskId) {
        if (CollectionUtils.isEmpty(loadUniqueIds)) {
            return true;
        } else {
            for (String loadUniqueId : loadUniqueIds) {
                Boolean flag = canLockLoad(loadUniqueId, taskId);
                if (flag == null || !flag) {
                    return false;
                }
            }
        }
        return false;
    }

    public LockLoadParam taskTryLockPod(LockLoadParam lockLoadParam) {
        if (StringUtils.isEmpty(lockLoadParam.getLoadCode())
                || StringUtils.isEmpty(lockLoadParam.getLoadType())
                || StringUtils.isEmpty(lockLoadParam.getTaskId())) {
            lockLoadParam.setLockFlag(false);
        } else {
            String loadId = Util.createId(siteId, lockLoadParam.getLoadType(), lockLoadParam.getLoadCode());
            lockLoadParam.setLockFlag(canLockLoad(loadId, lockLoadParam.getTaskId()));
        }
        return lockLoadParam;
    }

    public LockLoadParam taskTryLockLoad(Object json) {
        LockLoadParam lockLoadParam = Util.GSON.fromJson(Util.GSON.toJson(json), LockLoadParam.class);
        return taskTryLockPod(lockLoadParam);
    }

    public List<LockLoadParam> taskTryLockLoads(Object json) {
        Type type = new TypeToken<List<LockLoadParam>>() {
        }.getType();
        List<LockLoadParam> lockLoadParams = Util.GSON.fromJson(Util.GSON.toJson(json), type);
        if (!CollectionUtils.isEmpty(lockLoadParams)) {
            for (LockLoadParam lockLoadParam : lockLoadParams) {
                taskTryLockLoad(lockLoadParam);
            }
        }
        return lockLoadParams;
    }

    /**
     * 货物解绑
     *
     * @param loadUniqueId
     */
    public void unLockLoad(String loadUniqueId) {
        if (loadUniqueId == null) {
            return;
        }
        loadLockMap.remove(loadUniqueId);
    }

    /**
     * 根据任务解绑货物
     *
     * @param loadUniqueId
     */
    public boolean unLockLoadByTaskId(String loadUniqueId, String taskId) {
        if (taskId == null || loadUniqueId == null) {
            return false;
        }
        String task = loadLockMap.get(loadUniqueId);
        if (taskId.equals(task)) {
            loadLockMap.remove(loadUniqueId);
        }
        return true;
    }

    /**
     * 根据任务解绑货物
     *
     * @param
     */
    public boolean unLockLoadByTaskId(String loadCode, String loadType, String taskId) {
        if (taskId == null || loadCode == null || loadType == null) {
            return false;
        }
        String loadId = Util.createId(siteId, loadType, loadCode);
        unLockLoadByTaskId(loadId, taskId);
        return true;
    }

    /**
     * 订单是否可以锁pod，true：可以，false：不可以
     *
     * @param loadUniqueId
     * @return
     */
    public void lockTaskOrderLoad(String loadUniqueId, String taskOrderId) {
        if (StringUtils.isEmpty(loadUniqueId)) {
            return;
        }
        loadTaskOrderLockMap.put(loadUniqueId, taskOrderId);
    }

    public void vehicleTryLockLoad(String vehicleUniqueId, String loadUniqueId) {
        if (vehicleUniqueId != null && loadUniqueId != null) {
            loadVehicleLockMap.putIfAbsent(loadUniqueId, vehicleUniqueId);
        }
    }

    /**
     * 保存小车任务 告警中心信息
     */

    public AlertCenter saveAlertCenterDetail(AlertType alertType, String chargerId, String vehicleCode, String vehicleModel, String taskId, AlertDetail alertDetail) {
        if (alertType == null) return null;
        if (alertDetail == null) return null;
        VehicleInfo vehicleInfo = getVehicleInfoByVehicleCode(vehicleCode, vehicleModel);
        if (vehicleInfo == null) {
            return null;
        }
        if (AlertType.TASK_ALERT.equals(alertType) && StringUtils.isEmpty(taskId)) return null;
        if (AlertType.CHARGER_ALERT.equals(alertType) && StringUtils.isEmpty(chargerId)) return null;
        if (AlertType.VEHICLE_ALERT.equals(alertType) && (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleInfo.getVehicleType())))
            return null;
        String key = "";

        if (AlertType.TASK_ALERT.equals(alertType)) {
            key = taskId;
        }
        if (AlertType.CHARGER_ALERT.equals(alertType)) {
            key = chargerId;
        }
        if (AlertType.VEHICLE_ALERT.equals(alertType)) {
            key = vehicleInfo.getVehicleType() + "_" + vehicleCode;
        }
        AlertCenter alertCenter = alertCenterMap.get(alertType + "_" + key);
        long count = alertDetail.getAlertItemMap().values().stream().filter(item -> AlertItemLevel.ERROR.equals(item.getAlertItemLevel())).count();
        boolean needReport = count > 0;
        //更新小车信息 用于推送页面 感叹号
        if (!StringUtils.isEmpty(vehicleCode)) {
            AlertItemLevel alertItemLevel = getAlertItemLevel(alertDetail);
            if (null != alertItemLevel) {
                VehicleWorkStatusDTO vehicleWorkStatusDTO = getVehicleWorkStatus(vehicleCode, vehicleModel);
                if (vehicleWorkStatusDTO != null) {
                    AlertItemLevel oldAlertItemLevel = vehicleWorkStatusDTO.getAlertItemLevel();
                    if (null == oldAlertItemLevel) {
                        vehicleWorkStatusDTO.setAlertItemLevel(alertItemLevel);
                    } else {
                        if (AlertItemLevel.ERROR.equals(alertItemLevel)) {
                            vehicleWorkStatusDTO.setAlertItemLevel(alertItemLevel);
                        } else if (AlertItemLevel.WARN.equals(alertItemLevel)) {
                            if (AlertItemLevel.INFO.equals(oldAlertItemLevel)) {
                                vehicleWorkStatusDTO.setAlertItemLevel(alertItemLevel);
                            }
                        }
                    }
                }
            }
        }
        if (null == alertCenter) {
            alertCenter = new AlertCenter();
            Map<String, AlertDetail> alertDetailMap = new HashMap<>();
            alertDetailMap.put(key, alertDetail);
            alertCenter.setAlertDetailMap(alertDetailMap);
            alertCenter.setAlertType(alertType);
            alertCenter.setVehicleCode(vehicleCode);
            alertCenter.setVehicleType(vehicleInfo.getVehicleType());
            alertCenter.setVehicleModel(vehicleInfo.getVehicleModel());
            alertCenter.setSiteId(siteId);
            alertCenter.setTaskId(taskId);
            alertCenter.setCreateTime(LocalDateTime.now());
            alertCenter.setUpdateTime(LocalDateTime.now());
            alertCenter.setCreatedByUser(UserThreadLocalManager.getUserName());
            alertCenter.setNeedReport(needReport);
//            if(needReport){
//
//            }
        } else {
            Map<String, AlertDetail> alertDetailMap = alertCenter.getAlertDetailMap();
            if (CollectionUtils.isEmpty(alertDetailMap)) {
                alertDetailMap = new HashMap<>();
                alertDetailMap.put(key, alertDetail);
            } else {
                //如果有相同key的 detail 则
                AlertDetail oldAlertDetail = alertDetailMap.get(key);
                if (oldAlertDetail == null) {
                    alertDetailMap.put(key, alertDetail);
                } else {
                    Map<String, AlertItem> itemMap;
                    if (CollectionUtils.isEmpty(oldAlertDetail.getAlertItemMap())) {
                        itemMap = new HashMap<>();
                    } else {
                        itemMap = oldAlertDetail.getAlertItemMap();
                    }
                    alertDetail.getAlertItemMap().keySet().forEach(item -> {
                        itemMap.put(item, alertDetail.getAlertItemMap().get(item));
                    });
                    alertDetail.setAlertItemMap(itemMap);
                    alertDetailMap.put(key, alertDetail);
                }
            }
            if (needReport) {
                alertCenter.setNeedReport(needReport);
            }
            alertCenter.setAlertDetailMap(alertDetailMap);
            alertCenter.setUpdateTime(LocalDateTime.now());
        }
        if (StringUtils.isEmpty(alertCenter.getId())) {
            alertCenter.setId(ObjectId.get().toString());
        }
        alertCenterMap.put(alertType + "_" + key, alertCenter);
        return alertCenter;
    }

    /**
     * 根据detail 里的item判断高优先级展示的错误等级
     *
     * @param alertDetail
     * @return
     */
    public AlertItemLevel getAlertItemLevel(AlertDetail alertDetail) {
        if (CollectionUtils.isEmpty(alertDetail.getAlertItemMap())) return null;
        AlertItemLevel alertItemLevel = null;
        for (AlertItem alertItem : alertDetail.getAlertItemMap().values()) {
            //如果 是error级别的直接返回error级别 如果warn 判断记录的高等级
            if (null == alertItemLevel) {
                alertItemLevel = alertItem.getAlertItemLevel();
                if (AlertItemLevel.ERROR.equals(alertItem.getAlertItemLevel())) {
                    break;
                }
            } else {
                if (AlertItemLevel.ERROR.equals(alertItem.getAlertItemLevel())) {
                    alertItemLevel = AlertItemLevel.ERROR;
                    break;
                } else if (AlertItemLevel.WARN.equals(alertItem.getAlertItemLevel())) {
                    if (AlertItemLevel.INFO.equals(alertItemLevel)) {
                        alertItemLevel = AlertItemLevel.WARN;
                    }
                }
            }
        }
        return alertItemLevel;
    }

    /**
     * 获取小车任务警告信息
     */

    public AlertCenter getAlertCenter(AlertType alertType, String vehicleCode, String taskId, String vehicleType) {
        if (alertType == null) return null;
        if (AlertType.TASK_ALERT.equals(alertType) && StringUtils.isEmpty(taskId)) return null;
        if (AlertType.VEHICLE_ALERT.equals(alertType) && (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType)))
            return null;
        String key = "";
        if (AlertType.TASK_ALERT.equals(alertType)) {
            key = taskId;
        }
//        if (AlertType.VEHICLE_ALERT.equals(alertType)){key= vehicleCode;}
        if (AlertType.VEHICLE_ALERT.equals(alertType)) {
            key = vehicleType + "_" + vehicleCode;
        }
        AlertCenter alertCenter = alertCenterMap.get(alertType + "_" + key);
        if (alertCenter != null && alertCenter.getId() == null) {
            alertCenter.setId(ObjectId.get().toString());
        }
        return alertCenter;
    }

    /**
     * 判断当前告警code在小车上是否存在
     */
    public boolean checkAlert(AlertType alertType, String vehicleCode, String taskId, String vehicleType, String code) {
        if (StringUtils.isEmpty(code) || alertType == null) return true;
        AlertCenter alertCenter = getAlertCenter(alertType, vehicleCode, taskId, vehicleType);
        boolean isExist = false;
        if (alertCenter != null && !CollectionUtils.isEmpty(alertCenter.getAlertDetailMap())) {
            List<AlertItem> list = new ArrayList<>();
            alertCenter.getAlertDetailMap().values().forEach(item -> {
                list.addAll(item.getAlertItemMap().values());
            });
            if (!CollectionUtils.isEmpty(list)) {
                long count = list.stream().filter(item -> code.equals(item.getAlertCode())).count();
                if (count > 0) {
                    isExist = true;
                }
            }
        }
        return isExist;
    }

    /**
     * 删除小车关联告警记录
     */
    public List<AlertCenter> deleteVehicleAlertCenter(String vehicleCode, String vehicleType, String vehicleModel, String taskId, WebHookPushService webHookPushService) {
        if (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType) || StringUtils.isEmpty(vehicleModel))
            return null;
        if (CollectionUtils.isEmpty(alertCenterMap)) return null;
        Iterator<String> iterator = alertCenterMap.keySet().iterator();
        List<AlertCenter> alertCenterList = new ArrayList<>();
        while (iterator.hasNext()) {
            String key = iterator.next();
            AlertCenter alertCenter = alertCenterMap.get(key);
            if (alertCenter != null && vehicleCode.equals(alertCenter.getVehicleCode()) && vehicleType.equals(alertCenter.getVehicleType())) {
                alertCenter.setIsDismissed(true);
                alertCenter.setDismissedTime(LocalDateTime.now());
                alertCenter.setDismissedUserName(UserThreadLocalManager.getUserName());
                if (alertCenter.getId() != null) {
                    alertCenterList.add(alertCenter);
                }
                alertCenterMap.remove(key);
                if (webHookPushService != null) {
                    webHookPushService.pushAlertCenter(null, alertCenter);
                }
            }
        }
        deleteMapVehicleAlert(vehicleCode, vehicleModel);
        return alertCenterList;
    }


    /**
     * 删除地图监控页面感叹号
     */
    public void deleteMapVehicleAlert(String vehicleCode, String vehicleModel) {
        VehicleWorkStatusDTO vehicleWorkStatusDTO = getVehicleWorkStatus(vehicleCode, vehicleModel);
        if (vehicleWorkStatusDTO != null) {
            vehicleWorkStatusDTO.setAlertItemLevel(null);
        }
    }


    /**
     * 删除小车关联任务告警
     */
    public List<AlertCenter> deleteVehicleTaskAlertCenter(String vehicleCode, String vehicleType) {
        if (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType)) return null;
        if (CollectionUtils.isEmpty(alertCenterMap)) return null;
        Iterator<String> iterator = alertCenterMap.keySet().iterator();
        List<AlertCenter> alertCenterList = new ArrayList<>();
        while (iterator.hasNext()) {
            String key = iterator.next();
            AlertCenter alertCenter = alertCenterMap.get(key);
            if (alertCenter != null && vehicleCode.equals(alertCenter.getVehicleCode())
                    && vehicleType.equals(alertCenter.getVehicleType())
                    && AlertType.TASK_ALERT.equals(alertCenter.getAlertType())) {
                alertCenter.setIsDismissed(true);
                alertCenter.setDismissedTime(LocalDateTime.now());
                alertCenter.setDismissedUserName(UserThreadLocalManager.getUserName());
                if (alertCenter.getId() != null) {
                    alertCenterList.add(alertCenter);
                }
                alertCenterMap.remove(key);
            }
        }
        return alertCenterList;
    }

    /**
     * 判断小车是否有告警
     */
    public Boolean checkVehicleAlertCenter(String vehicleCode, String vehicleType) {
        if (StringUtils.isEmpty(vehicleCode) || StringUtils.isEmpty(vehicleType)) return null;
        if (CollectionUtils.isEmpty(alertCenterMap)) return false;
        Boolean result = false;
        for (String key : alertCenterMap.keySet()) {
            AlertCenter alertCenter = alertCenterMap.get(key);
            if (alertCenter != null && vehicleCode.equals(alertCenter.getVehicleCode()) && vehicleType.equals(alertCenter.getVehicleType())) {
                result = true;
                break;
            }
        }
        return result;
    }

    /**
     * 根据detail 里的item判断高优先级的错误等级
     *
     * @param alertCenter
     * @return
     */
    public AlertItemLevel getAlertItemLevel(AlertCenter alertCenter) {
        if (org.apache.commons.collections.CollectionUtils.isEmpty(alertCenter.getAlertDetailMap().values()))
            return null;
        List<AlertItem> itemList = new ArrayList<>();
        alertCenter.getAlertDetailMap().values().forEach(item -> {
            itemList.addAll(item.getAlertItemMap().values());
        });
        AlertItemLevel alertItemLevel = null;
        for (AlertItem alertItem : itemList) {
            //如果 是error级别的直接返回error级别 如果warn 判断记录的高等级
            if (null == alertItemLevel) {
                alertItemLevel = alertItem.getAlertItemLevel();
                if (AlertItemLevel.ERROR.equals(alertItem.getAlertItemLevel())) {
                    break;
                }
            } else {
                if (AlertItemLevel.ERROR.equals(alertItem.getAlertItemLevel())) {
                    alertItemLevel = AlertItemLevel.ERROR;
                    break;
                } else if (AlertItemLevel.WARN.equals(alertItem.getAlertItemLevel())) {
                    if (AlertItemLevel.INFO.equals(alertItemLevel)) {
                        alertItemLevel = AlertItemLevel.WARN;
                    }
                }
            }
        }
        return alertItemLevel;
    }

    /**
     * 根据id查询充电桩
     *
     * @param
     * @param vehicleRunningInfoDTO
     */
    public void saveVehicleRunningInfo(String key, VehicleInfoType vehicleInfoType, VehicleRunningInfoDTO vehicleRunningInfoDTO) {

        if (vehicleInfoType == null || vehicleRunningInfoDTO == null) {
            return;
        }

        Map<String, VehicleRunningInfoDTO> vehicleRunningInfoDTOMap = vehicleRunningInfoMap.get(key);
        if (null == vehicleRunningInfoDTOMap) {
            vehicleRunningInfoDTOMap = new NullSafeConcurrentMap<>();
        }

        vehicleRunningInfoDTOMap.put(vehicleInfoType.toString(), vehicleRunningInfoDTO);

        vehicleRunningInfoMap.put(key, vehicleRunningInfoDTOMap);
    }

    /**
     * 添加Vehicle任务到队列
     *
     * @param vehicleTask
     */
    public void fastSaveTaskToPipeline(VehicleTask vehicleTask) {
        pipelineTaskMap.put(vehicleTask.getTaskId(), vehicleTask);
    }

    public Iterator<VehicleTask> getPipelineIterator() {
        return pipelineTaskMap.values().iterator();
    }

    public List<VehicleTask> getTaskFromPipelineBySorted() {
        List<VehicleTask> vehicleTasks = new ArrayList<>(pipelineTaskMap.values());
        if (CollectionUtils.isEmpty(vehicleTasks)) {
            return vehicleTasks;
        }
        //Collections.sort(vehicleTasks);
        return vehicleTasks;
    }

    public VehicleTask getTaskFromPipelineByTaskId(String taskId) {
        if (taskId == null) {
            return null;
        }
        return pipelineTaskMap.get(taskId);
    }

    public List<VehicleTask> getAllPipelineTaskList() {
        return new ArrayList<>(pipelineTaskMap.values());
    }

    public void fastRemoveTaskFormPipeline(String taskId) {
        pipelineTaskMap.remove(taskId);
    }


    public void taskCancel(String taskId, Boolean isForce) {
        if (taskId != null) {
            cancelTaskMap.put(taskId, isForce);
        }
    }

    public Boolean checkTaskNeedCancel(String taskId) {
        return cancelTaskMap.get(taskId);
    }

    public void removeTaskCancelInfo(String taskId) {
        cancelTaskMap.remove(taskId);
    }

    public List<String> getLoadPipelineTask() {
        List<String> results = new ArrayList<>();
        List<VehicleTask> vehicleTasks = getTaskFromPipelineBySorted();
        if (vehicleTasks != null) {
            for (VehicleTask vehicleTask : vehicleTasks) {
                MemoryNeedLockDTO memoryNeedLockDTO = getPrepareTaskLoads(vehicleTask);
                if (memoryNeedLockDTO != null && memoryNeedLockDTO.getLoadType() != null && !CollectionUtils.isEmpty(memoryNeedLockDTO.getLoads())) {
                    for (String loadCode : memoryNeedLockDTO.getLoads()) {
                        String loadId = Util.createId(siteId, memoryNeedLockDTO.getLoadType(), loadCode);
                        if (!results.contains(loadId)) {
                            results.add(loadId);
                        }
                    }
                }
            }
        }
        return results;

    }

    public MemoryNeedLockDTO getPrepareTaskLoads(VehicleTask vehicleTask) {
        CustomTask customTask = getVehicleCustomTask(vehicleTask.getTaskId());
        if (customTask != null) {
            try {
                MemoryNeedLockDTO memoryNeedLockDTO = new MemoryNeedLockDTO();
                getCustomLoads(customTask.getCustomActions(), vehicleTask, memoryNeedLockDTO);
                getCustomLoads(customTask.getCustomPreActions(), vehicleTask, memoryNeedLockDTO);
                return memoryNeedLockDTO;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    public void getCustomLoads(Map<String, CustomAction> customActionMap, VehicleTask vehicleTask, MemoryNeedLockDTO memoryNeedLockDTO) {
        if (!CollectionUtils.isEmpty(customActionMap)) {
            String loadType = memoryNeedLockDTO.getLoadType();
            for (CustomAction customAction : customActionMap.values()) {
                if(customAction.getTargetAction() == null || customAction.getTargetAction().getTarget() == null){
                    continue;
                }
                Map<String, AppointResource> appointResourceMap = customAction.getTargetAction().getTarget();
                AppointResource loadResource = appointResourceMap.get(ParamType.LOAD.toString());
                if (loadResource != null && !CollectionUtils.isEmpty(loadResource.getCode()) && loadResource.getCode().size() == 1) {
                    String loadResourceType = ReplaceUtil.getResourceType(loadResource, null, null, null, vehicleTask.getRequestParams(), vehicleTask.getActualTarget());
                    if (loadResourceType != null && loadResourceType.equals(ParamType.LOAD.toString())) {
                        String code = loadResource.getCode().get(0);
                        if (!StringUtils.isEmpty(code)) {
                            String result = null;
                            if (code.startsWith("@")) {
                                List<String> results = ReplaceUtil.getActionCodes(null, vehicleTask.getRequestParams(), vehicleTask.getActualTarget(), code);
                                if (!CollectionUtils.isEmpty(results) && results.size() == 1) {
                                    result = results.get(0);
                                }
                            } else {
                                result = code;
                            }
                            if (result != null) {
                                if (loadResource.getParamType() != null && (loadType == null || loadResource.getParamType().equals(loadType))) {
                                    if (loadType == null) {
                                        loadType = loadResource.getParamType();
                                        memoryNeedLockDTO.setLoadType(loadType);
                                    }
                                    memoryNeedLockDTO.addLoads(result);
                                } else if (loadResource.getParamType() == null) {
                                    Load load = getLoadById(result);
                                    if (load != null && (loadType == null || load.getType().equals(loadType))) {
                                        if (loadType == null) {
                                            loadType = load.getType();
                                            memoryNeedLockDTO.setLoadType(loadType);
                                        }
                                        memoryNeedLockDTO.addLoads(load.getLoadCode());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 获取pod相关的一个任务，且是优先级最高的一个任务
     *
     * @param loadCode
     * @return
     */
    public List<VehicleTask> getPipelineTaskByLoad(String loadCode, String loadType) {
        if (loadCode == null || loadType == null) {
            return null;
        }
        List<VehicleTask> results = new ArrayList<>();
        List<VehicleTask> vehicleTasks = getTaskFromPipelineBySorted();
        Map<String, List<String>> loadParams = new HashMap<>();
        Map<String, String> loadTypes = new HashMap<>();
        if (vehicleTasks != null) {
            for (VehicleTask vehicleTask : vehicleTasks) {
                if (vehicleTask != null) {
                    CustomTask customTask = customTaskMap.get(vehicleTask.getTaskId());
                    if (customTask != null) {
                        List<String> params = loadParams.get(customTask.getCode());
                        if (!CollectionUtils.isEmpty(params)) {
                            String paramType = loadTypes.get(customTask.getCode());
                            for (String loadParam : params) {
                                if (loadParam.startsWith("@")) {
                                    List<String> codes = ReplaceUtil.getParamValue(loadParam, vehicleTask.getRequestParams());
                                    if (!CollectionUtils.isEmpty(codes)) {
                                        boolean flag = false;
                                        for (String code : codes) {
                                            if (paramType == null && code.contains(loadCode) && code.contains(loadType)) {
                                                results.add(vehicleTask);
                                                flag = true;
                                                break;
                                            }
                                            if (paramType != null && code.equals(loadCode) && paramType.equals(loadType)) {
                                                results.add(vehicleTask);
                                                flag = true;
                                                break;
                                            }
                                        }
                                        if (flag) {
                                            break;
                                        }
                                    }
                                } else {
                                    if (paramType == null && loadParam.contains(loadCode) && loadParam.contains(loadType)) {
                                        results.add(vehicleTask);
                                        break;
                                    }
                                    if (paramType != null && loadParam.equals(loadCode) && paramType.equals(loadType)) {
                                        results.add(vehicleTask);
                                        break;
                                    }
                                }
                            }
                        } else {
                            boolean flag = false;
                            for (CustomAction customAction : customTask.getCustomActions().values()) {
                                if (customAction.getTargetAction() != null) {
                                    AppointResource loadResource = customAction.getTargetAction().getTarget().get(ParamType.LOAD.toString());
                                    flag = checkTaskLoads(loadResource, loadParams, loadTypes, customTask.getCode(), results, vehicleTask, loadCode, loadType);
                                    if (flag) {
                                        break;
                                    }
                                }
                            }
                            if (customTask.getCustomWaits() != null && !flag) {
                                for (CustomWaitAction customWaitAction : customTask.getCustomWaits().values()) {
                                    AppointResource loadResource = customWaitAction.getWaitTaskCell().get(ParamType.LOAD.toString());
                                    flag = checkTaskLoads(loadResource, loadParams, loadTypes, customTask.getCode(), results, vehicleTask, loadCode, loadType);
                                    if (flag) {
                                        break;
                                    }
                                }
                            }
                            if (customTask.getCustomPreActions() != null) {
                                for (CustomAction customAction : customTask.getCustomPreActions().values()) {
                                    if (customAction.getTargetAction() != null) {
                                        AppointResource loadResource = customAction.getTargetAction().getTarget().get(ParamType.LOAD.toString());
                                        flag = checkTaskLoads(loadResource, loadParams, loadTypes, customTask.getCode(), results, vehicleTask, loadCode, loadType);
                                        if (flag) {
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return results;

    }

    private boolean checkTaskLoads(AppointResource loadResource, Map<String, List<String>> loadParams, Map<String, String> loadTypes, String customTaskCode, List<VehicleTask> results, VehicleTask vehicleTask, String loadCode, String loadType) {
        boolean flag = false;
        String loadResourceType = ReplaceUtil.getResourceType(loadResource, null, null, null, vehicleTask.getRequestParams(), vehicleTask.getActualTarget());
        if (loadResource != null && ParamType.LOAD.toString().equals(loadResourceType)) {
            String paramType = loadResource.getParamType();
            flag = true;
            List<String> params = loadParams.get(customTaskCode);
            if (params == null) {
                params = new ArrayList<>();
            }
            loadTypes.put(customTaskCode, paramType);
            if (!CollectionUtils.isEmpty(loadResource.getCode())) {
                for (String loadParam : loadResource.getCode()) {
                    if (!params.contains(loadParam)) {
                        params.add(loadParam);
                    }
                    if (loadParam.startsWith("@")) {
                        List<String> codes = ReplaceUtil.getParamValue(loadParam, vehicleTask.getRequestParams());
                        if (!CollectionUtils.isEmpty(codes)) {
                            boolean vehicleFlag = false;
                            for (String code : codes) {
                                if (paramType == null && code.contains(loadCode) && code.contains(loadType)) {
                                    results.add(vehicleTask);
                                    vehicleFlag = true;
                                    break;
                                }
                                if (paramType != null && code.equals(loadCode) && paramType.equals(loadType)) {
                                    results.add(vehicleTask);
                                    vehicleFlag = true;
                                    break;
                                }
                            }
                            if (vehicleFlag) {
                                break;
                            }
                        }
                    } else {
                        if (paramType == null && loadParam.contains(loadCode) && loadParam.contains(loadType)) {
                            results.add(vehicleTask);
                            break;
                        }
                        if (paramType != null && loadParam.equals(loadCode) && paramType.equals(loadType)) {
                            results.add(vehicleTask);
                            break;
                        }
                    }
                }
            }
            loadParams.put(customTaskCode, params);
        }
        return flag;
    }

    /**
     * @param vehicleUniqueId
     * @return
     */
    public List<VehicleTask> getPipelineTaskByAppointVehicle(String vehicleUniqueId) {
        if (vehicleUniqueId == null) {
            return null;
        }
        List<VehicleTask> vehicleTaskList = new ArrayList<>();
        List<VehicleTask> vehicleTasks = getTaskFromPipelineBySorted();
        if (vehicleTasks != null) {
            for (VehicleTask vehicleTask : vehicleTasks) {
                if (vehicleTask != null) {
                    if (vehicleTask.getAppointedVehicleUniqueId() != null && vehicleTask.getAppointedVehicleUniqueId().equals(vehicleUniqueId)) {
                        vehicleTaskList.add(vehicleTask);
                    }
                }
            }
        }
        return vehicleTaskList;
    }

    /**
     * 获取当前站点任务
     *
     * @param stationCode
     * @return
     */
    public List<VehicleTask> getPipelineTaskByStations(List<String> stationCode) {
        List<VehicleTask> tasks = new ArrayList<>();
        if (CollectionUtils.isEmpty(stationCode)) {
            return tasks;
        }

        Iterator<VehicleTask> executeVehicleTasks = getPipelineIterator();
        VehicleTask vehicleTask;
        while (executeVehicleTasks.hasNext()) {
            vehicleTask = executeVehicleTasks.next();
            if (vehicleTask.getStation() != null && stationCode.contains(vehicleTask.getStation())) {
                tasks.add(vehicleTask);
            }
        }
        return tasks;
    }

    public List<VehicleTask> getPipelineTaskByTaskOrder(String taskOrderCode) {
        if (taskOrderCode == null) {
            return new ArrayList<>();
        }
        return pipelineTaskMap.values().stream().filter(vehicleTask -> taskOrderCode.equals(vehicleTask.getOrderId())).collect(Collectors.toList());
    }

    public List<VehicleTask> getExecuteTaskByTaskOrder(String taskOrderCode) {
        if (taskOrderCode == null) {
            return new ArrayList<>();
        }
        return executeTaskMap.values().stream().filter(vehicleTask -> taskOrderCode.equals(vehicleTask.getOrderId())).collect(Collectors.toList());
    }

    /**
     * 添加任务到执行队列
     *
     * @param vehicleTask
     */
    public void fastSaveTaskToExecute(VehicleTask vehicleTask) {
        executeTaskMap.put(vehicleTask.getTaskId(), vehicleTask);
    }

    public VehicleTask getTaskFromExecute(String taskId) {
        if (taskId == null) {
            return null;
        }
        return executeTaskMap.get(taskId);
    }

    public VehicleTask getTaskFromExecuteByVehicleCode(String vehicleCode, String vehicleModel) {
        String taskId = getVehicleCurrentTaskId(vehicleCode, vehicleModel);
        if (!StringUtils.isEmpty(taskId)) {
            return getTaskFromExecute(taskId);
        }
        return null;
    }

    public VehicleTask getTaskFromPipelineByVehicleCode(String vehicleCode, String vehicleModel) {
        List<VehicleTask> vehicleTasks = getAllPipelineTaskList();
        for (VehicleTask vehicleTask : vehicleTasks) {
            if (vehicleTask.getCurrentVehicleCode() != null && vehicleTask.getCurrentVehicleCode().equals(vehicleCode) && vehicleModel.equals(vehicleTask.getVehicleModel())) {
                return vehicleTask;
            }
        }
        return null;
    }

    public VehicleTask fastGetTaskFromExecute(String taskId) {
        return executeTaskMap.get(taskId);
    }

    public Iterator<VehicleTask> getAllExecuteTask() {
        return executeTaskMap.values().iterator();
    }

    public List<VehicleTask> getAllExecuteTaskList() {
        return new ArrayList<>(executeTaskMap.values());
    }

    public void fastRemoveTaskFormExecute(String taskId) {
        executeTaskMap.remove(taskId);
    }

    /**
     * 获取pod相关的一个任务，且是优先级最高的一个任务
     *
     * @param loadId
     * @return
     */
    public VehicleTask getExecuteTaskByLoadId(String loadId, String loadType) {
        if (loadId == null || loadType == null) {
            return null;
        }
        List<VehicleTask> vehicleTasks = getAllExecuteTaskList();
        if (vehicleTasks != null) {
            for (VehicleTask vehicleTask : vehicleTasks) {
                if (vehicleTask != null) {
                    if (vehicleTask.getLoads() != null && vehicleTask.getLoads().contains(loadId) && loadType.equals(vehicleTask.getLoadType())) {
                        return vehicleTask;
                    }
                }
            }
        }
        return null;

    }

    /**
     * 获取当前站点任务
     *
     * @param stationCodes
     * @return
     */
    public List<VehicleTask> getExecuteTaskByStations(List<String> stationCodes) {
        List<VehicleTask> tasks = new ArrayList<>();
        if (CollectionUtils.isEmpty(stationCodes)) {
            return tasks;
        }

        Iterator<VehicleTask> executeVehicleTasks = getAllExecuteTask();
        VehicleTask vehicleTask;
        while (executeVehicleTasks.hasNext()) {
            vehicleTask = executeVehicleTasks.next();
            if (vehicleTask.getStation() != null && stationCodes.contains(vehicleTask.getStation())) {
                tasks.add(vehicleTask);
            }
        }
        return tasks;
    }

    public PathActionTask getTaskFinished(String taskId) {
        if (taskId == null) {
            return null;
        }
        return finishTaskMap.get(taskId);
    }

    public void taskFinished(PathActionTask pathActionTask) {
        finishTaskMap.putIfAbsent(pathActionTask.getTaskId(), pathActionTask);
    }

    public void taskFinishedRemove(String taskId) {
        finishTaskMap.remove(taskId);
    }

    public PathActionTask getTrafficCancelled(String taskId) {
        if (taskId == null) {
            return null;
        }
        return cancelTrafficMap.get(taskId);
    }

    public void trafficCancelled(PathActionTask pathActionTask) {
        cancelTrafficMap.putIfAbsent(pathActionTask.getTaskId(), pathActionTask);
    }

    public void trafficCancelledRemove(String taskId) {
        cancelTrafficMap.remove(taskId);
    }

    public List<TaskLimiter> getAllTaskLimit(TaskLimitTime... taskLimitTimes) {
        List<TaskLimiter> taskLimiters = new ArrayList<>();
        if(taskLimitTimes != null){
            for(TaskLimitTime taskLimitTime : taskLimitTimes){
                if(taskLimit.containsKey(taskLimitTime)){
                    taskLimiters.addAll(taskLimit.get(taskLimitTime).values());
                }
            }
        }
        return taskLimiters;
    }

    public List<TaskLimiter> getNotBeforePrepareTaskLimit() {
        List<TaskLimiter> taskLimiters = new ArrayList<>();
        TaskLimitTime[] taskLimitTimes = TaskLimitTime.values();
        for(TaskLimitTime taskLimitTime : taskLimitTimes){
            if(!TaskLimitTime.beforePrepare.equals(taskLimitTime) && taskLimit.containsKey(taskLimitTime)){
                taskLimiters.addAll(taskLimit.get(taskLimitTime).values());
            }
        }
        return taskLimiters;
    }

    public void saveTaskLimit(TaskLimiter taskLimiter) {
        if(taskLimiter.getLimitType() != null && taskLimiter.getTaskLimitTime() != null){
            Map<String,TaskLimiter> taskLimiterMap = taskLimit.get(taskLimiter.getTaskLimitTime());
            if(taskLimiterMap == null){
                taskLimiterMap = new ConcurrentHashMap<>();
            }
            taskLimiterMap.put(taskLimiter.getId(), taskLimiter);
            taskLimit.put(taskLimiter.getTaskLimitTime(),taskLimiterMap);
        }
    }

    public void removeTaskLimit(TaskLimiter taskLimiter) {
        if(taskLimiter != null && taskLimiter.getTaskLimitTime() != null && taskLimit.containsKey(taskLimiter.getTaskLimitTime())){
            taskLimit.get(taskLimiter.getTaskLimitTime()).remove(taskLimiter.getId());
        }
    }

    public void removeAllTaskLimit() {
        taskLimit.clear();
    }

    /**
     * 保存vehicle下一个点
     *
     * @param vehicleNoChangeDTO
     */
    public void saveToVehicleNextCellNoChange(VehicleNoChangeDTO vehicleNoChangeDTO) {
        if (vehicleNoChangeDTO == null || vehicleNoChangeDTO.getVehicleCode() == null || vehicleNoChangeDTO.getVehicleModel() == null) {
            return;
        }
        String id = Util.createId(siteId, vehicleNoChangeDTO.getVehicleModel(), vehicleNoChangeDTO.getVehicleCode());
        vehicleNextCellNoChangeMap.put(id, vehicleNoChangeDTO);
    }

    /**
     * 查询vehicle的下一个点
     *
     * @param vehicleCode
     * @return
     */
    public VehicleNoChangeDTO getFormVehicleNextCellNoChange(String vehicleCode, String vehicleModel) {
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        return vehicleNextCellNoChangeMap.get(id);
    }

    /**
     * 删除vehicle的下一个点
     *
     * @param vehicleCode
     */
    public void removeFormVehicleNextCellNoChange(String vehicleCode, String vehicleModel) {
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        vehicleNextCellNoChangeMap.remove(id);
    }

    /**
     * 获取锁格任务
     *
     * @param vehicleCode
     * @return
     */
    public PathActionTask getPathActionTaskByVehicle(String vehicleCode, String vehicleModel) {
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        return pathActionTaskMap.get(id);
    }

    /**
     * 保存
     *
     * @param pathActionTask
     */
    public void addPathActionTask(PathActionTask pathActionTask) {
        if (pathActionTask == null || pathActionTask.getVehicleCode() == null || pathActionTask.getVehicleModel() == null) {
            return;
        }
        String id = Util.createId(siteId, pathActionTask.getVehicleModel(), pathActionTask.getVehicleCode());
        pathActionTaskMap.put(id, pathActionTask);
    }

    public void clearNeedLeaveVehicle() {
        needLeaveVehicle.clear();
    }

    public void removeLeaveVehicle(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        needLeaveVehicle.remove(id);
    }

    public void clearNeedLeaveLoad() {
        needLeaveLoad.clear();
    }

    public void addLeaveLoad(String vehicleCode, String vehicleModel, String item, List<String> backZones) {
        if (vehicleCode == null || vehicleModel == null) {
            return;
        }
        List<String> rest = new ArrayList<>();
        if (backZones != null) {
            rest.addAll(backZones);
        }
        ResourceLeave resourceLeave = new ResourceLeave();
        resourceLeave.setItem(item);
        resourceLeave.setBackZones(rest);
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        needLeaveLoad.put(id, resourceLeave);
    }

    public void addLeaveTime(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return;
        }
        String id = Util.createId(siteId, vehicleModel, vehicleCode);
        leaveTime.put(id, System.currentTimeMillis());
    }

    public void removeLeaveTime(String id) {
        if (id == null) {
            return;
        }
        leaveTime.remove(id);
    }

    /**
     * 更新资源组
     *
     * @param resourceGroup
     */
    public void saveResourceGroupMap(ResourceGroup resourceGroup) {
        if (resourceGroup != null && resourceGroup.getCode() != null && resourceGroup.getGroupType() != null) {
            resourceGroupMap.put(resourceGroup.getCode(), resourceGroup);
        }
    }

    /**
     * 根据code删除资源组
     *
     * @param code
     */
    public void deleteResourceGroupByCode(String code) {
        if (StringUtils.isEmpty(code)) {
            return;
        }
        resourceGroupMap.remove(code);
    }


    /**
     * 更新资源组绑定
     *
     * @param siteId
     */
    public void updateResourceBindMap(Integer siteId, List<ResourceGroupBind> allResourceGroupBind) {
        resourceBindMap.clear();

        if (CollectionUtils.isEmpty(allResourceGroupBind)) {
            return;
        }
        Map<String, List<ResourceGroupBind>> relationMap = allResourceGroupBind.stream().collect(Collectors.groupingBy(ResourceGroupBind::getBindCode));
        for (String code : relationMap.keySet()) {
            List<ResourceGroupBind> resourceGroupBinds = relationMap.get(code);
            List<String> resourceBindCodes = resourceGroupBinds.stream().map(ResourceGroupBind::getResourceCode).collect(Collectors.toList());
//            List<ResourceGroup> resourceGroupList = resourceGroupService.getAllResourceGroupBysiteIdAndCode(siteId, resourceBindCodes);
//            if (!CollectionUtils.isEmpty(resourceGroupList)){
//                List<String> bindCodes = resourceGroupList.stream().map(ResourceGroup::getCode).collect(Collectors.toList());
//                ResourceGroup bindResource = resourceGroupService.findResourceGroupByCode(siteId, code);
//                if(bindResource!=null){
//                    resourceBindMap.put(bindResource.getCode(), bindCodes);
//                }
//            }
            resourceBindMap.put(code, resourceBindCodes);
        }

    }

    /**
     * 根据资源组的key，移除他绑定的资源
     *
     * @param bindCode
     */
    public void deleteResourceGroupBindByBindCode(String bindCode) {
        if (StringUtils.isEmpty(bindCode)) {
            return;
        }
        resourceBindMap.remove(bindCode);
    }

    /**
     * 判断是否需要更新资源组绑定
     * @param resourceGroup
     */
//    public void judgeIsNeedUpdateResourceBindMap(ResourceGroup resourceGroup, Integer siteId, List<ResourceGroupBind> resourceGroupBinds){
//        if (resourceGroup == null){
//            return;
//        }
//        String code = resourceGroup.getCode();
//        boolean isResourceGroup = resourceBindMap.containsKey(code);
//        boolean isBIndResourceGroup = false;
//        for(ResourceGroup resourceCode : resourceBindMap.keySet()){
//            List<ResourceGroup> bindGroups = resourceBindMap.get(resourceCode);
//            for(ResourceGroup bindResourceGroup : bindGroups){
//                if(code.equals(bindResourceGroup.getCode())){
//                    isBIndResourceGroup = true;
//                    break;
//                }
//            }
//        }
//        if(isResourceGroup == true || isBIndResourceGroup == true){
//            this.updateResourceBindMap(siteId, resourceGroupBinds);
//        }
//    }

    /**
     * 获取所有的CustomGroup
     *
     * @return
     */
    public List<ResourceGroup> getAllResourceGroups() {
        if (CollectionUtils.isEmpty(resourceGroupMap)) {
            return null;
        }
        return new ArrayList<>(resourceGroupMap.values());
    }

    /**
     * 根据资源组code获取资源组member
     *
     * @param code
     * @return
     */
    public List<String> getResourceGroupMembersByCode(String code) {
        if (CollectionUtils.isEmpty(resourceGroupMap)) {
            return null;
        }
        ResourceGroup resourceGroup = resourceGroupMap.get(code);
        if (resourceGroup != null) {
            return resourceGroup.getMembers();
        } else {
            return null;
        }
    }

    public List<ResourceGroup> getResourceGroupByMember(List<String> members) {
        if (CollectionUtils.isEmpty(members)) {
            return null;
        }
        return resourceGroupMap.values().stream().filter(resourceGroup -> resourceGroup.getMembers() != null && resourceGroup.getMembers().containsAll(members)).collect(Collectors.toList());
    }

    /**
     * 根据资源组code和成员删除资源组member
     *
     * @param code
     * @param members
     * @return
     */
    public boolean removeMembersInResourceGroup(String code, List<String> members) {
        if (CollectionUtils.isEmpty(resourceGroupMap)) {
            return true;
        }
        ResourceGroup resourceGroup = resourceGroupMap.get(code);
        if (null != resourceGroup && !CollectionUtils.isEmpty(members)) {
            for (String member : members) {
                if (StringUtils.isEmpty(member)) {
                    continue;
                }
                if (null != resourceGroup.getMembers()) {
                    resourceGroup.getMembers().removeIf(member::equals);
                }
            }
        }
        return true;
    }

    /**
     * 根据资源组code和成员删除资源组member
     *
     * @param code
     * @param member
     * @return
     */
    public boolean removeMembersInResourceGroup(String code, String member) {
        if (CollectionUtils.isEmpty(resourceGroupMap)) {
            return true;
        }
        ResourceGroup resourceGroup = resourceGroupMap.get(code);
        if (null != resourceGroup && !StringUtils.isEmpty(member)) {
            if (null != resourceGroup.getMembers()) {
                resourceGroup.getMembers().removeIf(member::equals);
            }
        }
        return true;
    }

    /**
     * 根据资源组的code获取所有的组内成员
     *
     * @param codes
     * @return
     */
    public List<String> getResourceGroupMembersByCodes(List<String> codes) {
        if (CollectionUtils.isEmpty(resourceGroupMap)) {
            return null;
        }
        Set<String> members = new HashSet<>();
        for (String resourceCode : codes) {
            ResourceGroup resourceGroup = resourceGroupMap.get(resourceCode);
            members.addAll(resourceGroup.getMembers());
        }
        return new ArrayList<>(members);
    }

    /**
     * 根据key获取资源组绑定关系
     *
     * @param key
     * @return
     */
    public ResourceGroup getCustomGroup(String key) {
        return resourceGroupMap.get(key);
    }

    /**
     * 根据keys获取资源组绑定关系
     *
     * @param key
     * @return
     */
    public List<ResourceGroup> getCustomGroups(List<String> key) {
        List<ResourceGroup> resourceGroups = new ArrayList<>();
        if (CollectionUtils.isEmpty(key)) {
            return resourceGroups;
        }
        for (String code : key) {
            ResourceGroup resourceGroup = resourceGroupMap.get(code);
            if (resourceGroup != null) {
                resourceGroups.add(resourceGroup);
            }
        }
        return resourceGroups;
    }


    /**
     * 根据组成员和类型获取绑定的指定类别的资源
     *
     * @param memberCode
     * @param bindType
     * @return
     */
    public List<ResourceGroup> getBindResourceGroups(String memberType, String memberCode, String bindType) {
        boolean flag = false;
        List<ResourceGroup> bindingGroupRelationDTOs = new ArrayList<>();
        Iterator<String> iterator = resourceBindMap.keySet().iterator();
        while (iterator.hasNext()) {
            String resourceCode = iterator.next();
            ResourceGroup bindResource = resourceGroupMap.get(resourceCode);
            if (bindResource != null) {
                if (memberType.equals(bindResource.getGroupType()) && (bindResource.getCode().equals("global") || (!CollectionUtils.isEmpty(bindResource.getMembers()) && memberCode != null && bindResource.getMembers().contains(memberCode)))) {
                    flag = true;
                    List<String> bindResourceCodes = resourceBindMap.get(resourceCode);
                    List<ResourceGroup> bindResourceGroups = resourceGroupMap.values().stream().filter(resourceGroup -> bindResourceCodes.contains(resourceGroup.getCode()) && resourceGroup.getGroupType().equals(bindType)).collect(Collectors.toList());
                    bindingGroupRelationDTOs.addAll(bindResourceGroups);
                }
            }
        }
        //如果该成员不属于任何一个组就返回null
        if (!flag) {
            return null;
        }
        return bindingGroupRelationDTOs;
    }


    /**
     * 根据被绑定资源的组code和组内成员和主绑定的组类型，查找主绑定的组
     *
     * @param memberType
     * @param memberId
     * @param bindType
     * @return
     */
    public List<ResourceGroup> getBindResourceGroupsByMemberAndTypeAndBindType(String memberType, String memberId, String bindType) {
        List<ResourceGroup> bindingGroupRelationDTOs = new ArrayList<>();
        Iterator<String> iterator = resourceBindMap.keySet().iterator();
        while (iterator.hasNext()) {
            String resourceCode = iterator.next();
            List<String> bindCodes = resourceBindMap.get(resourceCode);
            for (String bindGroupCode : bindCodes) {
                ResourceGroup resourceGroup = resourceGroupMap.get(bindGroupCode);
                if (memberType.equals(resourceGroup.getGroupType()) && resourceGroup.getMembers().contains(memberId)) {
                    ResourceGroup group = resourceGroupMap.get(resourceCode);
                    if (bindType.equals(group.getGroupType())) {
                        bindingGroupRelationDTOs.add(group);
                    }
                }
            }
        }
        return bindingGroupRelationDTOs;
    }

    /**
     * 根据组的类型获取指定类型的绑定资源
     *
     * @param memberType
     * @param bindType
     * @return
     */
    public List<ResourceGroup> getBindResourceGroupsByCode(String memberType, String bindType) {
        if (StringUtils.isEmpty(memberType) || StringUtils.isEmpty(bindType)) {
            return null;
        }
        List<ResourceGroup> bindResourceGroup = new ArrayList<>();
        List<String> bindCodes = resourceBindMap.get(memberType);
        if (!CollectionUtils.isEmpty(bindCodes)) {
            for (String bindCode : bindCodes) {
                ResourceGroup resourceGroup = resourceGroupMap.get(bindCode);
                if (resourceGroup != null && bindType.equals(resourceGroup.getGroupType())) {
                    bindResourceGroup.add(resourceGroup);
                }
            }
        }
        return bindResourceGroup;
    }

    /**
     * 根据keys获取资源组绑定关系
     *
     * @param groupType
     * @return
     */
    public List<ResourceGroup> getCustomGroupsByType(String groupType) {
        if (groupType == null) {
            return null;
        }
        List<ResourceGroup> resourceGroups = new ArrayList<>();
        Iterator<String> iterator = resourceGroupMap.keySet().iterator();
        while (iterator.hasNext()) {
            String customkey = iterator.next();
            ResourceGroup resourceGroup = resourceGroupMap.get(customkey);
            if (resourceGroup.getGroupType().equals(groupType)) {
                resourceGroups.add(resourceGroup);
            }
        }

        return resourceGroups;
    }

    /**
     * 根据地图ID和元素code获取资源
     *
     * @param resourceCodes
     * @return
     */
    public List<ResourceGroup> getCustomGroupsByMapIdAndResourceCode(Set<String> resourceCodes) {
        if (CollectionUtils.isEmpty(resourceCodes)) {
            return null;
        }
        return this.resourceGroupMap.values().stream()
                .filter(item -> !CollectionUtils.isEmpty(item.getMembers())
                        && !Collections.disjoint(resourceCodes, item.getMembers())).collect(Collectors.toList());
    }


    /**
     * 根据资源code获取组绑定的指定类别的资源的成员
     *
     * @param codes
     * @param bindType
     * @return
     */
    public List<String> getBindResourceGroupMembers(List<String> codes, String bindType) {
        if (CollectionUtils.isEmpty(codes)) {
            return null;
        }
        List<String> bindGroupMembers = new ArrayList<>();
        Iterator<String> iterator = resourceBindMap.keySet().iterator();
        while (iterator.hasNext()) {
            String resourceCode = iterator.next();
            if (codes.contains(resourceCode)) {
                List<String> bindResourceGroupList = resourceBindMap.get(resourceCode);
                for (String resourceGroupCode : bindResourceGroupList) {
                    ResourceGroup resourceGroup = resourceGroupMap.get(resourceGroupCode);
                    if (bindType == null || bindType.equals(resourceGroup.getGroupType()))
                        bindGroupMembers.addAll(resourceGroup.getMembers());
                }
            }
        }

        return bindGroupMembers;
    }

    /**
     * 根据资源code获取组主绑定的指定类别的资源的成员
     *
     * @param codes
     * @param bindType
     * @return
     */
    public List<ResourceGroup> getPrimaryBindResourceGroupMembers(List<String> codes, String bindType) {
        if (CollectionUtils.isEmpty(codes)) {
            return null;
        }
        List<ResourceGroup> bindGroupMembers = new ArrayList<>();
        Iterator<String> iterator = resourceBindMap.keySet().iterator();
        while (iterator.hasNext()) {
            String resourceCode = iterator.next();
            List<String> bindCodes = resourceBindMap.get(resourceCode);
            ResourceGroup resourceGroup = resourceGroupMap.get(resourceCode);
            if (null == resourceGroup) {
                continue;
            }
            if ((bindType == null || bindType.equals(resourceGroup.getGroupType())) && !CollectionUtils.isEmpty(bindCodes)) {
                for (String code : codes) {
                    if (bindCodes.contains(code)) {
                        bindGroupMembers.add(resourceGroup);
                    }
                }
            }
        }

        return bindGroupMembers;
    }

    /**
     * 根据keys获取组内所有成员
     *
     * @param key
     * @return
     */
    public List<String> getCustomGroupCodes(List<String> key) {
        if (CollectionUtils.isEmpty(key)) {
            return null;
        }
        List<String> bindingGroupRelationDTOMap = new ArrayList<>();
        Iterator<String> iterator = resourceGroupMap.keySet().iterator();
        while (iterator.hasNext()) {
            String customkey = iterator.next();
            ResourceGroup resourceGroup = resourceGroupMap.get(customkey);
            if (key.contains(resourceGroup.getCode())) {
                bindingGroupRelationDTOMap.addAll(resourceGroup.getMembers());
            }
        }
        return bindingGroupRelationDTOMap;
    }

    /**
     * 根据组类别查询相关资源组信息
     *
     * @param memberType
     * @return
     */
    public List<ResourceGroup> getModelTypeCustomGroups(ParamType memberType) {
        if (memberType == null) {
            return null;
        }
        List<ResourceGroup> bindingGroupRelationDTOMap = new ArrayList<>();
        Iterator<String> iterator = resourceGroupMap.keySet().iterator();
        while (iterator.hasNext()) {
            String customkey = iterator.next();
            ResourceGroup resourceGroup = resourceGroupMap.get(customkey);
            if (resourceGroup != null && resourceGroup.getGroupType() != null && resourceGroup.getGroupType().equals(memberType.toString())) {
                bindingGroupRelationDTOMap.add(resourceGroup);
            }
        }
        return bindingGroupRelationDTOMap;
    }

    /**
     * 根据mapId和siteId差资源组
     *
     * @param siteId
     * @return
     */
    public List<ResourceGroup> getResourceGroupListByMapIdAndSite(Integer siteId) {
        if (CollectionUtils.isEmpty(resourceGroupMap)) {
            return null;
        }
        return resourceGroupMap.values().stream().filter(resourceGroup -> resourceGroup.getSiteId().equals(siteId)).collect(Collectors.toList());
    }

    /**
     * 保存充电策略
     *
     * @return
     */
//    public ChargingStrategy saveChargingStrategy(String vehicleType, ChargingStrategyType chargingStrategyType, ChargingStrategy chargingStrategy) {
//        if (null == chargingStrategyType || null == vehicleType) {
//            return null;
//        }
//        return chargingStrategyMap.put(vehicleType + Constant.HYPHEN + chargingStrategyType.toString(), chargingStrategy);
//    }

    /**
     * 保存充电策略
     *
     * @param chargingStrategy
     * @return
     */
    public ChargingStrategy saveChargingStrategy(ChargingStrategy chargingStrategy) {
        if (null == chargingStrategy) {
            return null;
        }
        return chargingStrategyMap.put(chargingStrategy.getId(), chargingStrategy);
    }

    /**
     * 保存充电策略
     *
     * @param idleHoursStrategy
     * @return
     */
    public IdleHoursStrategy saveIdleHoursStrategy(IdleHoursStrategy idleHoursStrategy) {
        if (null == idleHoursStrategy) {
            return null;
        }
        return idleHoursStrategyMap.put(idleHoursStrategy.getChargeStrategyId(), idleHoursStrategy);
    }

    /**
     * 根据Id移除充电策略
     *
     * @param id
     */
    public void deleteChargingStrategyById(String id) {
        chargingStrategyMap.remove(id);
    }

    /**
     * 根据充电策略Id获取
     *
     * @param id
     * @return
     */
    public ChargingStrategy getChargingStrategyById(String id) {
        if (null == id) {
            return null;
        }
        return chargingStrategyMap.get(id);
    }

    /**
     * 根据充电策略Id获取
     *
     * @param chargingStrategyids
     * @return
     */
    public List<ChargingStrategy> getChargingStrategyByIds(List<String> chargingStrategyids) {
        if (CollectionUtils.isEmpty(chargingStrategyids)) {
            return null;
        }
        List<ChargingStrategy> chargingStrategyList = new ArrayList<>();
        for (String id : chargingStrategyids) {
            ChargingStrategy chargingStrategy = chargingStrategyMap.get(id);
            if (chargingStrategy != null) {
                chargingStrategyList.add(chargingStrategy);
            }
        }
        return chargingStrategyList;
    }

    /**
     * 获取充电桩绑定的vehicleCode
     *
     * @param chargerCode
     * @return
     */
    public String getChargerLockedVehicleCode(String chargerCode) {
        if (chargerCode == null) {
            return null;
        }
        LockChargerValue chargerValue = chargerLockMap.get(chargerCode);
        if (chargerValue != null) {
            return chargerValue.getVehicleCode();
        }
        return null;
    }

    /**
     * 根据vehicleCode获取绑定的充电桩
     *
     * @param vehicleCode
     * @return
     */
    public LockChargerValue getChargerLockedByVehicleCode(String vehicleCode, String vehicleModel) {
        if (vehicleCode == null || vehicleModel == null) {
            return null;
        }
        Iterator<String> iterator = chargerLockMap.keySet().iterator();
        while (iterator.hasNext()) {
            String chargerCode = iterator.next();
            LockChargerValue lockChargerValue = chargerLockMap.get(chargerCode);
            if (vehicleCode.equals(lockChargerValue.getVehicleCode()) && vehicleModel.equals(lockChargerValue.getVehicleModel())) {
                return lockChargerValue;
            }
        }
        return null;
    }

    /**
     * 解锁充电桩
     *
     * @param mapChargerCode
     * @return
     */
    public Boolean unlockCharger(String mapChargerCode) {
        if (StringUtils.isEmpty(mapChargerCode)) {
            return false;
        }
        LockChargerValue chargerValue = chargerLockMap.get(mapChargerCode);
        if (chargerValue != null) {
            LockChargerValue result = chargerLockMap.remove(mapChargerCode);
            return true;
        }
        return false;
    }


    /**
     * 根据index获取action 持久化 配置信息
     *
     * @param index
     * @return
     */
    public ActionConfigurationsEntity findActionConfigurations(String index) {
        if (StringUtils.isEmpty(index)) return null;
        return actionConfigurationsMap.get(index);
    }

    /**
     * 保存actionConfig信息 到内存
     *
     * @param code
     * @return
     */
    public void saveActionConfigurations(String code, ActionConfigurationsEntity entity) {
        if (StringUtils.isEmpty(code) || entity == null) return;
        actionConfigurationsMap.put(code, entity);
    }

    public void initVehicleTypes(Map<String, VehicleType> vehicleTypes) {
        vehicleTypeMap.putAll(vehicleTypes);
    }

    public void addVehicleType(VehicleType vehicleType) {
        vehicleTypeMap.put(vehicleType.getCode(), vehicleType);
    }

    public VehicleType getVehicleType(String vehicleType) {
        if (vehicleType == null) {
            return null;
        }
        VehicleType type = vehicleTypeMap.get(vehicleType);
        if (type == null) {
            type = GlobalMemory.vehicleTypeMap.get(vehicleType);
        }
        return type;
    }

    public VehicleModel getVehicleModel(String vehicleModel) {
        if (vehicleModel == null) {
            return null;
        }
        VehicleModel model = vehicleModelMap.get(vehicleModel);
        if (model == null) {
            model = GlobalMemory.vehicleModelMap.get(vehicleModel);
        }
        return model;
    }

    public Map<String, VehicleModel> getAllVehicleModels() {
        Map<String, VehicleModel> vehicleModels = new HashMap<>();
        vehicleModels.putAll(GlobalMemory.vehicleModelMap);
        vehicleModels.putAll(vehicleModelMap);
        return vehicleModels;
    }

    /**
     * 根据topic获取
     *
     * @param topic
     * @return
     */
    public RegisterMessage getRegisterMessageByTopic(String topic) {
        if (StringUtils.isEmpty(topic)) {
            return null;
        }
        return registerTopicMap.get(topic);
    }


    /**
     * 保存注册的topic
     */
    public void saveRegisterTopic(String topic, RegisterMessage registerMessage) {
        registerTopicMap.put(topic, registerMessage);
    }

    /**
     * 更新/解绑topic绑定
     *
     * @param topic
     * @param registerMessage
     */
    public void unboundRegisterTopic(String topic, RegisterMessage registerMessage) {
        registerTopicMap.put(topic, registerMessage);
    }

    /**
     * 根据topic删掉绑定
     *
     * @param topic
     */
    public void deleteRegisterTopicByTopic(String topic) {
        if (StringUtils.isEmpty(topic)) {
            return;
        }
        registerTopicMap.remove(topic);
    }

    /**
     * 获取自定义任务
     *
     * @param code
     * @return
     */
    public CustomTask getVehicleCustomTask(String code) {
        return customTaskMap.get(code);
    }

    /**
     * 保存自定义任务
     *
     * @param code
     * @param vehicleCustomTask
     */
    public void addVehicleCustomTask(String code, CustomTask vehicleCustomTask) {
        customTaskMap.put(code, vehicleCustomTask);
    }

    /**
     * 移出自定义任务
     *
     * @param code
     */
    public CustomTask removeVehicleCustomTask(String code) {
        return customTaskMap.remove(code);
    }

    /**
     * 获取自定义任务
     *
     * @param code
     * @return
     */
    public CustomTask getDBCustomTask(String code) {
        return dbCustomTaskMap.get(code);
    }

    /**
     * 保存自定义任务
     *
     * @param code
     * @param vehicleCustomTask
     */
    public void addDBCustomTask(CustomTask customTask) {
        dbCustomTaskMap.put(customTask.getCode(), customTask);
    }

    /**
     * 移出自定义任务
     *
     * @param code
     */
    public CustomTask removeDBCustomTask(String code) {
        return dbCustomTaskMap.remove(code);
    }


    public Integer getParamCount(String type, String code) {
        Map<String, List<String>> paramCount = executeParamsCount.get(type);
        if (paramCount == null) {
            return 0;
        }
        List<String> counts = paramCount.get(code);
        if (CollectionUtils.isEmpty(counts)) {
            return 0;
        }
        return counts.size();
    }

    /**
     * 统资源使用情况
     *
     * @param
     */
    public void recordPipelineTaskParams(Map<String, List<String>> counts, String taskId) {
        if (!StringUtils.isEmpty(taskId) && counts != null) {
            pipelineParamsCount.put(taskId, counts);
        }
    }

    public Map<String, List<String>> getPipelineTaskParamsCount(String taskId) {
        return pipelineParamsCount.get(taskId);
    }

    public void removePipelineTaskParams(String taskId) {
        if (!StringUtils.isEmpty(taskId)) {
            pipelineParamsCount.remove(taskId);
        }
    }

    /**
     * 统资源使用情况
     *
     * @param
     */
    public void recordExecuteTaskParams(Map<String, List<String>> counts, String taskId) {
        if (!StringUtils.isEmpty(taskId) && counts != null) {
            executeParamsCount.put(taskId, counts);
        }
    }

    public void removeExecuteTaskParams(String taskId) {
        if (!StringUtils.isEmpty(taskId)) {
            executeParamsCount.remove(taskId);
        }
    }

    public Map<String, List<String>> recordTaskParamsCount(VehicleTask vehicleTask, CustomTask customTask, boolean isExecute) {
        long time = System.currentTimeMillis();
        Map<String, List<String>> taskResourceCount = new HashMap<>();
        //任务统计
        List<String> taskTypes = taskResourceCount.get(ParamType.TASK.toString());
        if (taskTypes == null) {
            taskTypes = new ArrayList<>();
        }
        if (!taskTypes.contains(customTask.getCode())) {
            taskTypes.add(customTask.getCode());
        }
        taskResourceCount.put(ParamType.TASK.toString(), taskTypes);
        //车统计
        CustomStart customStart = customTask.getCustomStart();
        String vehicleModelType = ReplaceUtil.getResourceType(customStart.getVehicle(), null, null, null, vehicleTask.getRequestParams(), vehicleTask.getActualTarget());
        List<String> vehicleCodes = customStart.getVehicle().getCode();
        Map<String, Object> params = vehicleTask.getRequestParams();
        if (vehicleModelType != null) {
            String currentVehicleUniqueId = getTaskCurrentVehicle(vehicleTask.getTaskId());
            if (currentVehicleUniqueId != null) {
                if (vehicleModelType.contains(ParamType.GROUP.toString()) && !CollectionUtils.isEmpty(vehicleCodes)) {
                    List<String> resourceGroups = getResourceGroupMap().values().stream().filter(resourceGroup -> ParamType.VEHICLE.toString().equals(resourceGroup.getGroupType()) && (resourceGroup.getCode().contains("global") || (resourceGroup.getMembers() != null && resourceGroup.getMembers().contains(currentVehicleUniqueId)))).map(ResourceGroup::getCode).collect(Collectors.toList());
                    List<String> counts = taskResourceCount.get(ParamType.VEHICLE + "_" + ParamType.GROUP);
                    counts = recordResources(counts, vehicleCodes, resourceGroups, params);
                    taskResourceCount.put(ParamType.VEHICLE + "_" + ParamType.GROUP, counts);
                }
                List<String> vehicles = taskResourceCount.get(ParamType.VEHICLE.toString());
                vehicles = recordResources(vehicles, Arrays.asList(currentVehicleUniqueId), null, params);
                taskResourceCount.put(ParamType.VEHICLE.toString(), vehicles);

                Vehicle vehicle = vehicleMap.get(currentVehicleUniqueId);
                if (vehicle != null && vehicle.getVehicleType() != null) {
                    List<String> vehicleTypes = taskResourceCount.get(ParamType.VEHICLE + "_" + ParamType.TYPE);
                    vehicleTypes = recordResources(vehicleTypes, Arrays.asList(vehicle.getVehicleType()), null, params);
                    taskResourceCount.put(ParamType.VEHICLE + "_" + ParamType.TYPE, vehicleTypes);
                }
            } else {
                if (!CollectionUtils.isEmpty(vehicleCodes)) {
                    String countType = null;
                    if (vehicleModelType.contains(ParamType.GROUP.toString())) {
                        //组统计
                        countType = ParamType.VEHICLE + "_" + ParamType.GROUP;
                    } else {
                        countType = ParamType.VEHICLE.toString();
                    }
                    if (countType != null) {
                        List<String> vehicles = taskResourceCount.get(countType);
                        vehicles = recordResources(vehicles, vehicleCodes, null, params);
                        taskResourceCount.put(countType, vehicles);
                    }
                }
                if (customStart.getVehicle().getParamType() != null) {
                    List<String> vehicleTypes = taskResourceCount.get(ParamType.VEHICLE + "_" + ParamType.TYPE);
                    if (vehicleTypes == null) {
                        vehicleTypes = new ArrayList<>();
                    }
                    if (!vehicleTypes.contains(customStart.getVehicle().getParamType())) {
                        vehicleTypes.add(customStart.getVehicle().getParamType());
                    }
                    taskResourceCount.put(ParamType.VEHICLE + "_" + ParamType.TYPE, vehicleTypes);
                }
            }
        }

        Integer index = 0;
        if (isExecute) {
            index = vehicleTask.getCurrentStepId();
            if (index == null) {
                index = 0;
            }
        }
        //资源统计
        for (int i = index; i < customTask.getActionCodes().size(); i++) {
            String actionCode = customTask.getActionCodes().get(i);
            CustomWaitAction customWaitAction = null;
            CustomAction customAction = customTask.getCustomActions().get(actionCode);
            if (customAction == null && customTask.getCustomWaits() != null) {
                customWaitAction = customTask.getCustomWaits().get(actionCode);
            }
            String paramKey = null;
            if (customAction != null) {
                paramKey = customAction.getStep();
            } else if (customWaitAction != null) {
                paramKey = customWaitAction.getStep();
            }
            LockTime resourceTime = null;
            if (customAction != null) {
                resourceTime = customAction.getResourceTime(customTask.getCustomExecuteSequenceMap());
            }

            if(LockTime.BeginStepTaskStart.equals(resourceTime) &&  i != index){
                //不是任务开始前，或当前节点的不去获取资源
                boolean flag = true;
                //任务节点需要顺序优化
                if(customAction.getExecuteStep() != null && customAction.getExecuteStep().intValue() == i){
                    flag = false;
                }
                if(flag){
                    continue;
                }
            }
            Map<String, AppointResource> appointResource = null;
            List<CustomCheckParam> preActions = null;
            if (customAction != null) {
                if (customAction.getTargetAction() != null) {
                    appointResource = customAction.getTargetAction().getTarget();
                }
                preActions = customAction.getCheckParams();
            } else if (customWaitAction != null) {
                appointResource = customWaitAction.getWaitTaskCell();
                preActions = customWaitAction.getCheckParams();
            }
            if (!CollectionUtils.isEmpty(preActions)) {
                for (CustomCheckParam customCheckParam : preActions) {
                    if (customCheckParam != null && customTask.getCustomPreActions() != null) {
                        CustomAction preAction = customTask.getCustomPreActions().get(customCheckParam.getActionCode());
                        if (preAction != null) {
                            recordAppointResources(vehicleTask.getSiteId(), null, customCheckParam.getActionCode() + "-" + paramKey, preAction.getTargetAction().getTarget(), taskResourceCount, params, vehicleTask.getActualTarget());
                        }
                    }
                }
            }
            if (appointResource != null) {
                recordAppointResources(vehicleTask.getSiteId(), paramKey, actionCode, appointResource, taskResourceCount, params, vehicleTask.getActualTarget());
            }
        }
        return taskResourceCount;
    }


    public void recordAppointResources(Integer siteId, String paramKey, String actionCode, Map<String, AppointResource> appointResourceMap, Map<String, List<String>> resourceCount, Map<String, Object> params, Map<String, Object> appointTargets) {
        if (appointResourceMap != null) {
            AppointResource targetResource = appointResourceMap.get(ParamType.TARGET.toString());
            String targetResourceType = ReplaceUtil.getResourceType(targetResource, null, null, null, params, appointTargets);
            if (targetResource != null && targetResourceType != null
                    && !targetResourceType.contains(ParamType.LOAD.toString())
                    && !targetResourceType.contains(ParamType.STORE.toString())) {
                //统计目标
                String stepResource = null;
                if (paramKey == null) {
                    stepResource = actionCode + "_id";
                } else {
                    stepResource = Constant.stepTargetResource + "-" + paramKey;
                }
                List<String> codes = targetResource.getCode();
                if (appointTargets.get(stepResource) != null) {
                    String resource = String.valueOf(appointTargets.get(stepResource));

                    if (targetResourceType.contains(ParamType.GROUP.toString()) && !CollectionUtils.isEmpty(codes)) {
                        List<String> appointCodes = getResourceGroupMap().values().stream().filter(resourceGroup -> resourceGroup.getGroupType().equals(targetResourceType.replace("_GROUP", "")) && (resourceGroup.getCode().contains("global") || (resourceGroup.getMembers() != null && resourceGroup.getMembers().contains(resource)))).map(ResourceGroup::getCode).collect(Collectors.toList());
                        List<String> resources = resourceCount.get(targetResourceType);
                        resources = recordResources(resources, codes, appointCodes, params);
                        resourceCount.put(targetResourceType, resources);
                    }

                    List<String> codeCounts = resourceCount.get(targetResourceType.replace("_GROUP", ""));

                    codeCounts = recordResources(codeCounts, Arrays.asList(resource), null, params);
                    resourceCount.put(targetResourceType.replace("_GROUP", ""), codeCounts);
                } else {
                    List<String> resources = resourceCount.get(targetResourceType);
                    if (!CollectionUtils.isEmpty(codes)) {
                        resources = recordResources(resources, codes, null, params);
                        resourceCount.put(targetResourceType, resources);
                    }
                }
            }
            AppointResource loadResource = appointResourceMap.get(ParamType.LOAD.toString());
            if (loadResource != null) {
                String loadResourceType = ReplaceUtil.getResourceType(loadResource, null, null, null, params, appointTargets);
                if (loadResourceType != null && loadResourceType.contains(ParamType.LOAD.toString())) {
                    //统计载具
                    List<String> codes = loadResource.getCode();
                    String steLoad = Constant.stepLoad;
                    if (paramKey == null) {
                        steLoad = steLoad + actionCode.substring(actionCode.lastIndexOf("-"));
                    } else {
                        steLoad = steLoad + "-" + paramKey;
                    }

                    if (appointTargets.get(steLoad) != null) {
                        List<CustomLoadParam> loadParams = ReplaceUtil.getListValue(appointTargets.get(steLoad));
                        List<String> loadUniqueIds = loadParams.stream().filter(customLoadParam -> customLoadParam.getLoadId() != null && !customLoadParam.getLoadId().equals("")).map(CustomLoadParam::getLoadId).collect(Collectors.toList());
                        if (loadResourceType.contains(ParamType.GROUP.toString()) && !CollectionUtils.isEmpty(codes)) {
                            List<String> appointCodes = getResourceGroupMap().values().stream().filter(resourceGroup -> resourceGroup.getGroupType().equals(ParamType.LOAD.toString()) && (resourceGroup.getCode().contains("global") || (resourceGroup.getMembers() != null && resourceGroup.getMembers().containsAll(loadUniqueIds)))).map(ResourceGroup::getCode).collect(Collectors.toList());
                            List<String> resources = resourceCount.get(loadResourceType);
                            resources = recordResources(resources, codes, appointCodes, params);
                            resourceCount.put(loadResourceType, resources);
                        }

                        List<String> codeCounts = resourceCount.get(ParamType.LOAD.toString());

                        codeCounts = recordResources(codeCounts, loadUniqueIds, null, params);
                        resourceCount.put(ParamType.LOAD.toString(), codeCounts);

                    /*List<String> loadTypeCounts = resourceCount.get(ParamType.LOAD+"_"+ParamType.TYPE);
                    recordResources(loadTypeCounts,ve,null,params);*/
                    } else {
                        List<String> resources = resourceCount.get(loadResourceType);
                        if (!CollectionUtils.isEmpty(codes)) {
                            resources = recordResources(siteId, resources, codes, null, params, loadResource.getParamType());
                            resourceCount.put(loadResourceType, resources);
                        }
                        if (loadResource.getParamType() != null) {
                            List<String> resourceTypes = resourceCount.get(ParamType.LOAD + "_" + ParamType.TYPE);
                            if (resourceTypes == null) {
                                resourceTypes = new ArrayList<>();
                            }
                            if (!resourceTypes.contains(loadResource.getParamType())) {
                                resourceTypes.add(loadResource.getParamType());
                            }
                            resourceCount.put(ParamType.LOAD + "_" + ParamType.TYPE, resourceTypes);
                        }
                    }
                }
            }
            AppointResource storageResource = appointResourceMap.get(ParamType.STORE.toString());
            if (storageResource != null) {
                //统计储位
                String storageResourceType = ReplaceUtil.getResourceType(storageResource, null, null, null, params, appointTargets);
                if (storageResourceType != null && storageResourceType.contains(ParamType.STORE.toString())) {
                    List<String> codes = storageResource.getCode();
                    String stepStorage = Constant.stepStorage;
                    if (paramKey == null) {
                        stepStorage = stepStorage + actionCode.substring(actionCode.lastIndexOf("-"));
                    } else {
                        stepStorage = stepStorage + "-" + paramKey;
                    }

                    if (appointTargets.get(stepStorage) != null) {
                        List<CustomLoadParam> storageParams = ReplaceUtil.getListValue(appointTargets.get(stepStorage));
                        List<String> storageIds = storageParams.stream().filter(customLoadParam -> customLoadParam.getStorageId() != null && !customLoadParam.getStorageId().equals("")).map(CustomLoadParam::getStorageId).collect(Collectors.toList());
                        if (storageResourceType.contains(ParamType.GROUP.toString()) && !CollectionUtils.isEmpty(codes)) {
                            List<String> appointCodes = getResourceGroupMap().values().stream().filter(resourceGroup -> resourceGroup.getGroupType().equals(ParamType.STORE.toString()) && (resourceGroup.getCode().contains("global") || (resourceGroup.getMembers() != null && resourceGroup.getMembers().containsAll(storageIds)))).map(ResourceGroup::getCode).collect(Collectors.toList());
                            List<String> resources = resourceCount.get(storageResourceType);
                            resources = recordResources(resources, codes, appointCodes, params);
                            resourceCount.put(storageResourceType, resources);
                        }

                        List<String> codeCounts = resourceCount.get(ParamType.STORE.toString());

                        codeCounts = recordResources(codeCounts, storageIds, null, params);

                        resourceCount.put(ParamType.STORE.toString(), codeCounts);
                    /*List<String> loadTypeCounts = resourceCount.get(ParamType.LOAD+"_"+ParamType.TYPE);
                    recordResources(loadTypeCounts,ve,null,params);*/
                    } else {
                        List<String> resources = resourceCount.get(storageResourceType);
                        if (!CollectionUtils.isEmpty(codes)) {
                            resources = recordResources(siteId, resources, codes, null, params, storageResource.getParamType());
                            resourceCount.put(storageResourceType, resources);
                        }
                        if (storageResource.getParamType() != null) {
                            List<String> resourceTypes = resourceCount.get(ParamType.STORE + "_" + ParamType.TYPE);
                            if (resourceTypes == null) {
                                resourceTypes = new ArrayList<>();
                            }
                            if (!resourceTypes.contains(storageResource.getParamType())) {
                                resourceTypes.add(storageResource.getParamType());
                            }
                            resourceCount.put(ParamType.STORE + "_" + ParamType.TYPE, resourceTypes);
                        }
                    }
                }
            }
        }
    }

    public List<String> recordResources(Integer siteId, List<String> results, List<String> codes, List<String> appointCodes, Map<String, Object> params, String paramType) {
        if (results == null) {
            results = new ArrayList<>();
        }
        for (String code : codes) {
            if (code.startsWith("@")) {
                List<String> v = ReplaceUtil.getParamValue(code, params);
                if (!CollectionUtils.isEmpty(v)) {
                    for (String resource : v) {
                        String uniqueId = resource;
                        if (paramType != null && !resource.contains(paramType)) {
                            uniqueId = Util.createId(siteId, paramType, resource);
                        }
                        if (!results.contains(uniqueId) && (appointCodes == null || appointCodes.contains(uniqueId))) {
                            results.add(uniqueId);
                        }
                    }
                }
            } else {
                String uniqueId = code;
                if (paramType != null && !code.contains(paramType)) {
                    uniqueId = Util.createId(siteId, paramType, code);
                }
                if (!results.contains(uniqueId) && (appointCodes == null || appointCodes.contains(uniqueId))) {
                    results.add(uniqueId);
                }
            }
        }
        return results;
    }

    public List<String> recordResources(List<String> results, List<String> codes, List<String> appointCodes, Map<String, Object> params) {
        return recordResources(null, results, codes, appointCodes, params, null);
    }


    /**
     * 根据id获取WebHook
     *
     * @param id
     * @return
     */
    public WebHook getWebHookById(String id) {
        if (StringUtils.isEmpty(id) || CollectionUtils.isEmpty(this.webHookList)) {
            return null;
        }
        WebHook returnWebHook = null;
        for (WebHook webHook : this.webHookList) {
            if (id.equals(webHook.getId())) {
                returnWebHook = webHook;
            }
        }
        return returnWebHook;
    }

    /**
     * 根据topic获取所有的webhook
     *
     * @param topic
     * @return
     */
    public List<WebHook> getWebHookUrlByTopic(String topic) {
        if (CollectionUtils.isEmpty(webHookList)) {
            return null;
        }
        Set<WebHook> urls = new HashSet<>();
        for (WebHook webHook : webHookList) {
            List<MappingRelation> urlMappingRelation = webHook.getUrlMappingRelation();
            for (MappingRelation mappingRelation : urlMappingRelation) {
                if (mappingRelation.getTopic().equals(topic)) {
                    urls.add(webHook);
                }
            }
        }
        return new ArrayList<>(urls);
    }

    public void saveWebHook(List<WebHook> webHookList) {
        this.webHookList.addAll(webHookList);
    }

    /**
     * 添加载具
     *
     * @param load
     * @return
     */
    public Load saveLoad(Load load) {
        if (load.getLoadCode() == null || load.getLoadSpecificationCode() == null) {
            return null;
        }
        LoadSpecification loadSpecification = getLoadSpecification(load.getLoadSpecificationCode());
        if (loadSpecification == null || loadSpecification.getLoadTypeCode() == null) {
            return null;
        }
        String id = Util.createId(load.getSiteId(), loadSpecification.getLoadTypeCode(), load.getLoadCode());
        load.setId(id);
        loadMap.put(id, load);
        return load;
    }

    /**
     * 获取所有载具
     *
     * @return
     */
    public List<Load> getAllLoads() {
        List<Load> result = new ArrayList<>();
        if (!CollectionUtils.isEmpty(loadMap)) {
            result.addAll(loadMap.values());
        }
        return result;
    }

    /**
     * 根据id 查询载具
     *
     * @param id
     * @return
     */
    public Load getLoadById(String id) {
        if (StringUtils.isEmpty(id)) {
            return null;
        }
        return loadMap.get(id);
    }

    /**
     * 根据id 查询载具
     *
     * @param storageId
     * @return
     */
    public List<Load> getLoadByStorageId(String storageId) {
        if (StringUtils.isEmpty(storageId)) {
            return null;
        }
        Iterator<Load> loads = loadMap.values().iterator();
        List<Load> load = new ArrayList<>();
        while (loads.hasNext()) {
            Load l = loads.next();
            if (storageId.equals(l.getStorageUniqueId())) {
                load.add(l);
            }
        }
        return load;
    }

    /**
     * 根据id 查询载具
     *
     * @param loadCode
     * @return
     */
    public List<Load> getLoadByLoadCode(String loadCode) {
        if (StringUtils.isEmpty(loadCode)) {
            return null;
        }

        List<Load> result = loadMap.values().stream().filter(item -> loadCode.equals(item.getLoadCode())).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(result)) {
            return result;
        } else {
            return null;
        }
    }

    public boolean ifContainsLoad(List<Container> list, String loadId) {
        if (CollectionUtils.isEmpty(list) || StringUtils.isEmpty(loadId)) {
            return false;
        }
        boolean result = false;
        for (Container container : list) {
            if (loadId.equals(container.getLoadUniqueId())) {
                result = true;
                break;
            }
        }
        return result;
    }

    public Container getContainerByLoadUniqueId(String id) {
        if (StringUtils.isEmpty(id)) {
            return null;
        }
        List<VehicleInfo> vehicleInfoList = vehicleInfoMap.values().stream().filter(item -> ifContainsLoad(item.getContainers(), id)).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(vehicleInfoList)) {
            VehicleInfo vehicleInfo = vehicleInfoList.get(0);
            List<Container> containers = vehicleInfo.getContainers().stream().filter(item -> id.equals(item.getLoadUniqueId())).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(containers)) {
                return containers.get(0);
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    public VehicleInfo getVehicleByLoadUniqueId(String id) {
        if (StringUtils.isEmpty(id)) {
            return null;
        }
        List<VehicleInfo> vehicleInfoList = vehicleInfoMap.values().stream().filter(item -> ifContainsLoad(item.getContainers(), id)).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(vehicleInfoList)) {
            return vehicleInfoList.get(0);
        } else {
            return null;
        }
    }

    /**
     * 根据id 删除载具
     *
     * @param id
     * @return
     */
    public Load deleteLoadById(String id) {
        if (StringUtils.isEmpty(id)) {
            return null;
        }
        return loadMap.remove(id);
    }


    public List<Load> getAllLoadByLocationId(String locationId) {
        if (StringUtils.isEmpty(locationId)) {
            return null;
        }
        return loadMap.values().stream().filter(item -> locationId.equals(item.getLocationId())).collect(Collectors.toList());
    }

    public List<String> getAllLoadIdByLocationId(String locationId) {
        if (StringUtils.isEmpty(locationId)) {
            return null;
        }
        return loadMap.values().stream().filter(item -> locationId.equals(item.getLocationId())).map(Load::getId).collect(Collectors.toList());
    }


    /**
     * 添加储位
     *
     * @param storage
     * @return
     */
    public void saveStorage(Storage storage) {
        if (storage == null || storage.getId() == null) {
            return;
        }
        storageMap.put(storage.getId(), storage);
        String interActiveId = Util.createId(siteId,storage.getStorageType(),storage.getInterActiveCode());
        interActiveStorageMap.put(interActiveId,storage);
        String locationId = storage.getLocationId();
        List<String> storages = new CopyOnWriteArrayList<>();
        List<String> olds = cellStorageMap.putIfAbsent(locationId,storages);
        if(!CollectionUtils.isEmpty(olds)){
            storages = olds;
        }
        if(!storages.contains(storage.getId())){
            storages.add(storage.getId());
        }
    }

    /**
     * 根据id 查询储位
     *
     * @param id
     * @return
     */
    public Storage getStorageById(String id) {
        if (StringUtils.isEmpty(id)) {
            return null;
        }
        return storageMap.get(id);
    }

    public Storage getStorageByLocationIdAndStorageType(String locationId,String storageType) {
        String id = Util.createId(siteId,storageType,locationId);
        return getStorageById(id);
    }


    /**
     * 根据id 查询储位
     *
     * @param locationId
     * @return
     */
    public List<Storage> getStorageByLocationId(String locationId) {
        if (StringUtils.isEmpty(locationId) || CollectionUtils.isEmpty(storageMap)) {
            return null;
        }
        List<Storage> resultList = storageMap.values().stream().filter(item -> locationId.equals(item.getLocationId())).collect(Collectors.toList());
        return resultList;
    }

    /**
     * 添加储位
     *
     * @param storageId
     * @return
     */
    public void removeStorage(String storageId) {
        if (StringUtils.isEmpty(storageId)) {
            return;
        }
        Storage storage = storageMap.remove(storageId);
        if(storage != null){
            String interActiveId = Util.createId(siteId,storage.getStorageType(),storage.getInterActiveCode());
            interActiveStorageMap.remove(interActiveId);
            String locationId = storage.getLocationId();
            if(cellStorageMap.containsKey(locationId)){
                List<String> storageIds = cellStorageMap.get(locationId);
                storageIds.remove(storageId);
            }
        }
    }

    /**
     * 获取等待队列的自定义任务
     *
     * @param customCode
     * @return
     */
    public List<VehicleTask> getPipelineTaskByCustomCode(String customCode) {
        List<VehicleTask> tasks = new ArrayList<>();
        if (customCode == null) {
            return tasks;
        }

        Iterator<VehicleTask> piplelineVehicleTasks = getPipelineIterator();
        VehicleTask vehicleTask;
        while (piplelineVehicleTasks.hasNext()) {
            vehicleTask = piplelineVehicleTasks.next();
            if (customCode.equals(vehicleTask.getCustomCode())) {
                tasks.add(vehicleTask);
            }
        }
        return tasks;
    }

    /**
     * 获取执行中的自定义任务
     *
     * @param customCode
     * @return
     */
    public List<VehicleTask> getExecuteTaskByCustomCode(String customCode) {
        List<VehicleTask> tasks = new ArrayList<>();
        if (customCode == null) {
            return tasks;
        }

        Iterator<VehicleTask> executeVehicleTasks = getAllExecuteTask();
        VehicleTask vehicleTask;
        while (executeVehicleTasks.hasNext()) {
            vehicleTask = executeVehicleTasks.next();
            if (customCode.equals(vehicleTask.getCustomCode())) {
                tasks.add(vehicleTask);
            }
        }
        return tasks;
    }

    /**
     * 获取当前siteId的所有触发器
     *
     * @return
     */
    public List<CustomTaskTrigger> getAllCustomTaskTrigger() {
        List<CustomTaskTrigger> customTaskTriggers = new ArrayList<>();
        Iterator<String> iterator = customTaskTriggerList.keySet().iterator();
        while (iterator.hasNext()) {
            String id = iterator.next();
            CustomTaskTrigger customTaskTrigger = customTaskTriggerList.get(id);
            if (customTaskTrigger != null) {
                customTaskTriggers.add(customTaskTrigger);
            }
        }
        return customTaskTriggers;
    }

    public CustomTaskTrigger getCustomTaskTriggerById(String id) {
        if (StringUtils.isEmpty(id) || CollectionUtils.isEmpty(customTaskTriggerList)) {
            return null;
        }
        return customTaskTriggerList.get(id);
    }

    /**
     * 根据id获取触发器下发任务次数
     *
     * @return
     */
    public Integer getTriggerFinishCountById(String id) {
        if (CollectionUtils.isEmpty(customTaskTriggerList) || StringUtils.isEmpty(id)) {
            return null;
        }
        CustomTaskTrigger taskTrigger = customTaskTriggerList.get(id);
        return taskTrigger.getFinishedCount();
    }

    /**
     * 保存触发器
     *
     * @param customTaskTriggers
     */
    public void saveCustomTaskTrigger(List<CustomTaskTrigger> customTaskTriggers) {
        Map<String, CustomTaskTrigger> triggerMap = customTaskTriggers.stream().collect(Collectors.toMap(CustomTaskTrigger::getId, Function.identity(), (k1, k2) -> k1));
        customTaskTriggerList.putAll(triggerMap);
    }

    public void saveOneCustomTaskTrigger(CustomTaskTrigger customTaskTrigger) {
        if (customTaskTrigger == null || customTaskTrigger.getId() == null) {
            return;
        }
//        CustomTaskTrigger replaceTaskTrigger = null;
//        for(CustomTaskTrigger taskTrigger : customTaskTriggerList){
//            if (taskTrigger.getId().equals(customTaskTrigger.getId())){
//                replaceTaskTrigger = taskTrigger;
//            }
//        }
        customTaskTriggerList.put(customTaskTrigger.getId(), customTaskTrigger);
//        Iterator<CustomTaskTrigger> triggerIterator = customTaskTriggerList.iterator();
//        CustomTaskTrigger taskTrigger;
//        while (triggerIterator.hasNext()){
//            taskTrigger = triggerIterator.next();
//            if(taskTrigger.getId().equals(customTaskTrigger.getId())){
//                customTaskTriggerList.remove(taskTrigger);
//            }
//        }
//        customTaskTriggerList.add(customTaskTrigger);
    }

    /**
     * 根据点位获取点位上的小车信息
     *
     * @param locationId
     * @return
     */
    public VehicleInfo getVehicleInfoByLocationId(String locationId) {
        if (locationId == null) {
            return null;
        }

        //获取目标点锁
        LockCell lockTargetCellValue = vehicleTargetCellMap.get(locationId);
        if (lockTargetCellValue != null && lockTargetCellValue.getVehicleUniqueId() != null) {
            String vehicleUniqueId = lockTargetCellValue.getVehicleUniqueId();
            return vehicleInfoMap.get(vehicleUniqueId);
        }
        return null;
    }

    /**
     * 需要暂停的动作添加到内存
     *
     * @param pauseActionDTO
     */
    public void addPauseActionMap(PauseActionDTO pauseActionDTO) {
        if (pauseActionDTO != null) {
            pauseActionDTO.setTaskTime(System.currentTimeMillis());
            pauseActionMap.put(pauseActionDTO.getVehicleUniqueId(), pauseActionDTO);
        }
    }

    /**
     * 获取所有暂停动作
     *
     * @return
     */
    public List<PauseActionDTO> getAllPauseAction() {
        if (CollectionUtils.isEmpty(pauseActionMap)) {
            return new ArrayList<>();
        }
        return new ArrayList<>(pauseActionMap.values());
    }

    /**
     * 根据小车唯一Id获取暂停
     *
     * @param vehicleUniqueId
     * @return
     */
    public PauseActionDTO getPauseActionByVehicleUniqueId(String vehicleUniqueId) {
        return pauseActionMap.get(vehicleUniqueId);
    }

    /**
     * 获取载具流转
     *
     * @param loadUniqueId
     * @return
     */
    public LoadCirculationRecord getLoadCirculationRecord(String loadUniqueId) {
        if (StringUtils.isEmpty(loadUniqueId)) return null;
        return loadCirculationRecordMap.get(loadUniqueId);
    }

    /**
     * 保存载具流转
     *
     * @param loadUniqueId
     * @return
     */
    public void saveLoadCirculationRecord(String loadUniqueId, LoadCirculationRecord loadCirculationRecord) {
        if (StringUtils.isEmpty(loadUniqueId)) return;
        loadCirculationRecordMap.put(loadUniqueId, loadCirculationRecord);
    }

    /**
     * 删除载具流转
     *
     * @param loadUniqueId
     * @return
     */
    public void deleteLoadCirculationRecord(String loadUniqueId) {
        if (StringUtils.isEmpty(loadUniqueId)) return;
        loadCirculationRecordMap.remove(loadUniqueId);
    }


    /**
     * 保存订单信息
     *
     * @param taskOrder
     */
    public void saveTaskOrder(TaskOrder taskOrder) {
        if (taskOrder != null) {
            taskOrderMap.put(taskOrder.getId(), taskOrder);
        }
    }

    /**
     * 保存订单信息
     *
     * @param taskOrders
     */
    public void saveTaskOrders(List<TaskOrder> taskOrders) {
        if (!CollectionUtils.isEmpty(taskOrders)) {
            Map<String, TaskOrder> taskOrder = taskOrders.stream().collect(Collectors.toMap(TaskOrder::getId, Function.identity(), (k1, k2) -> k1));
            prepareTaskOrderMap.putAll(taskOrder);
        }
    }

    /**
     * 移除等待订单
     *
     * @param taskOrderId
     */
    public void removeTaskOrder(String taskOrderId) {
        if (taskOrderId != null) {
            taskOrderMap.remove(taskOrderId);
        }
    }

    /**
     * 根据订单code获取订单
     *
     * @param orderCode
     * @return
     */
    public List<TaskOrder> getTaskOrderByOrderCode(String orderCode) {
        if (orderCode == null) {
            return null;
        }
        return taskOrderMap.values().stream().filter(taskOrder -> orderCode.equals(taskOrder.getOrderCode())).collect(Collectors.toList());
    }

    /**
     * 获取排序的订单
     *
     * @return
     */
    public List<TaskOrder> getAllTaskOrder() {
        return new ArrayList<>(taskOrderMap.values());
    }

    /**
     * 获取排序的订单
     *
     * @return
     */
    public List<TaskOrder> getAllPrepareTaskOrder() {
        return new ArrayList<>(prepareTaskOrderMap.values());
    }

    /**
     * 移除排序的订单
     *
     * @return
     */
    public void removePrepareTaskOrder(String orderId) {
        prepareTaskOrderMap.remove(orderId);
    }

    /**
     * 保存执行中的订单信息
     *
     * @param taskOrder
     */
    public void saveExecuteTaskOrder(TaskOrder taskOrder) {
        executeTaskOrderMap.put(taskOrder.getId(), taskOrder);
    }

    /**
     * 获取执行中的订单信息
     *
     * @param orderId
     * @return
     */
    public TaskOrder getExecuteTaskOrder(String orderId) {
        if (orderId == null) {
            return null;
        }
        return executeTaskOrderMap.get(orderId);
    }

    /**
     * 根据订单code获取订单
     *
     * @param orderCode
     * @return
     */
    public List<TaskOrder> getExecuteTaskOrderByOrderCode(String orderCode) {
        if (orderCode == null) {
            return null;
        }
        return executeTaskOrderMap.values().stream().filter(taskOrder -> orderCode.equals(taskOrder.getOrderCode())).collect(Collectors.toList());
    }

    /**
     * 根据订单code获取订单
     *
     * @param orderCode
     * @return
     */
    public List<TaskOrder> getExecuteTaskOrderByOrderCodeAndBatchNum(String orderCode, Long batchNum) {
        if (orderCode == null || batchNum == null) {
            return null;
        }
        return executeTaskOrderMap.values().stream().filter(taskOrder -> orderCode.equals(taskOrder.getOrderCode()) && batchNum == taskOrder.getBatchNumber()).collect(Collectors.toList());
    }

    /**
     * 获取入站订单
     *
     * @param orderCode
     * @param batchNum
     * @param arrivalSequence
     * @return
     */
    public List<TaskOrder> getExecuteTaskOrderByArrivalSequenceAndSort(String orderCode, Long batchNum, int arrivalSequence) {
        if (orderCode == null || batchNum == null) {
            return null;
        }
        return executeTaskOrderMap.values().stream().filter(taskOrder -> {
            if (orderCode.equals(taskOrder.getOrderCode()) && batchNum == taskOrder.getBatchNumber() && taskOrder.getArrivalSequence() != null && arrivalSequence >= taskOrder.getArrivalSequence()) {
                return true;
            }
            return false;
        }).sorted(Comparator.comparingInt(TaskOrder::getArrivalSequence)).collect(Collectors.toList());
    }

    /**
     * 删除执行中的订单
     *
     * @param orderId
     */
    public void removeExecuteTaskOrder(String orderId) {
        executeTaskOrderMap.remove(orderId);
    }

    /**
     * 获取排序的订单
     *
     * @return
     */
    public List<TaskOrder> getAllExecuteTaskOrder() {
        return new ArrayList<>(executeTaskOrderMap.values());
    }

    public void cancelTaskOrder(String taskOrderId) {
        if (taskOrderId != null) {
            cancelTaskOrderMap.put(taskOrderId, taskOrderId);
        }
    }

    public void taskOrderCanceled(String taskOrderId) {
        if (taskOrderId != null) {
            cancelTaskOrderMap.remove(taskOrderId);
        }
    }

    public void addStationTask(StationTask stationTask) {
        stationTaskMap.put(stationTask.getId(), stationTask);
    }

    public void removeStationTask(StationTask stationTask) {
        stationTaskMap.remove(stationTask.getId());
    }

    public void cancelStationTask(String stationTaskId) {
        if (stationTaskId != null) {
            cancelStationTaskMap.put(stationTaskId, stationTaskId);
        }
    }

    public void stationTaskCanceled(String stationTaskId) {
        if (stationTaskId != null) {
            cancelStationTaskMap.remove(stationTaskId);
        }
    }

    /**
     * @param waitCell
     * @param taskId
     * @return
     */
    public boolean canLockArriveStationWait(String waitCell, String taskId) {
        String orderId = stationWaitLockMap.putIfAbsent(waitCell, taskId);
        if ((orderId == null || orderId.equals(taskId))) {
            return true;
        }
        return false;
    }

    /**
     * @param stationCode
     * @param vehicleUniqueId
     * @return
     */
    public void lockStationArrive(String stationCode, String vehicleUniqueId) {
        if(vehicleUniqueId == null){
            return;
        }
        LockStationValue stationValue = new LockStationValue();
        stationValue.setStationCode(stationCode);
        LockStationValue old = stationLockMap.putIfAbsent(stationCode, stationValue);
        if (old != null) {
            stationValue = old;
        }

        long currentTime = System.currentTimeMillis();
        StationStopDTO stationStopDTO = stationStopDTOMap.get(stationCode);
        if (stationStopDTO != null) {
            stationStopDTO.setArriveStationTimeStamp(currentTime);
            if (stationValue.getArriveStationVehicles().size() == 0) {
                //第一个到站的
                //找下上次的离站时间
                String period = stationStopDTO.getPeriod();
                long time = DateUtil.stringToLong(period, "yyyy-MM-dd HH");
                if (time < stationStopDTO.getLeaveStationTimeStamp()) {
                    time = stationStopDTO.getLeaveStationTimeStamp();
                }
                stationStopDTO.addNoVehicleTime(currentTime - time);
            }
        }

        if (!stationValue.getArriveStationVehicles().contains(vehicleUniqueId)) {
            stationValue.getArriveStationVehicles().add(vehicleUniqueId);
        }
    }

    /**
     * @param stationCode
     * @param vehicleUniqueId
     * @return
     */
    public void unlockStationArrive(String stationCode, String vehicleUniqueId) {
        if (stationCode == null || vehicleUniqueId == null) {
            return;
        }
        LockStationValue stationValue = new LockStationValue();
        stationValue.setStationCode(stationCode);
        LockStationValue old = stationLockMap.putIfAbsent(stationCode, stationValue);
        if (old != null) {
            stationValue = old;
        }
        boolean flag = stationValue.getArriveStationVehicles().removeIf(vehicle -> vehicle.equals(vehicleUniqueId));
        if(flag){
            long currentTime = System.currentTimeMillis();
            StationStopDTO stationStopDTO = stationStopDTOMap.get(stationCode);
            if (stationStopDTO != null) {
                stationStopDTO.setLeaveStationTimeStamp(currentTime);
            }
        }
    }

    /**
     * @param
     * @param vehicleId
     * @return
     */
    public void unlockStationArriveByTaskId(String vehicleId) {
        if (vehicleId == null) {
            return;
        }
        Iterator<String> stationIterator = stationLockMap.keySet().iterator();
        while (stationIterator.hasNext()) {
            String stationCode = stationIterator.next();
            LockStationValue lockStationValue = stationLockMap.get(stationCode);
            if (lockStationValue != null) {
                boolean flag = lockStationValue.getArriveStationVehicles().removeIf(vehicle -> vehicle.equals(vehicleId));
                if(flag){
                    long currentTime = System.currentTimeMillis();
                    StationStopDTO stationStopDTO = stationStopDTOMap.get(stationCode);
                    if (stationStopDTO != null) {
                        stationStopDTO.setLeaveStationTimeStamp(currentTime);
                    }
                }
            }
        }
    }

    public void unlockStation(String stationCode, String taskOrderId) {
        if (stationCode == null) {
            return;
        }
        LockStationValue lockStationValue = stationLockMap.get(stationCode);
        if (lockStationValue != null) {
            lockStationValue.getTaskOrderIds().removeIf(order -> taskOrderId == null || order.equals(taskOrderId));
        }
    }

    public String getLockStationWait(String stationCode, String taskOrderId) {
        if (stationCode == null) {
            return null;
        }
        LockStationValue lockStationValue = stationLockMap.get(stationCode);
        if (lockStationValue != null) {
            Iterator<String> waitCells = stationWaitLockMap.keySet().iterator();
            while (waitCells.hasNext()) {
                String waitCell = waitCells.next();
                String orderId = stationWaitLockMap.get(waitCell);
                if (taskOrderId.equals(orderId)) {
                    return waitCell;
                }
            }
        }
        return null;
    }


    public String getLockStationWaitOrder(String stationCode, String waitCell) {
        if (stationCode == null) {
            return null;
        }
        LockStationValue lockStationValue = stationLockMap.get(stationCode);
        if (lockStationValue != null) {
            return stationWaitLockMap.get(waitCell);
        }
        return null;
    }

    public void unlockStationWait(String waitCell, String stationTaskId) {
        if (stationTaskId == null) {
            return;
        }
        if (waitCell != null) {
            String oldTaskId = stationWaitLockMap.get(waitCell);
            if (stationTaskId.equals(oldTaskId)) {
                stationWaitLockMap.remove(waitCell);
            }
        } else {
            Iterator<String> waitCells = stationWaitLockMap.keySet().iterator();
            while (waitCells.hasNext()) {
                String key = waitCells.next();
                String orderId = stationWaitLockMap.get(key);
                if (stationTaskId.equals(orderId)) {
                    waitCells.remove();
                    stationWaitLockMap.remove(key);
                }
            }
        }
    }

    public void unlockStationWaitOrder(String stationCode, String taskOrderId) {
        if (stationCode == null) {
            return;
        }
        if (taskOrderId == null) {
            stationWaitOrder.clear();
        } else {
            Iterator<String> waitCells = stationWaitOrder.keySet().iterator();
            while (waitCells.hasNext()) {
                String waitCell = waitCells.next();
                String orderId = stationWaitOrder.get(waitCell);
                if (taskOrderId.equals(orderId)) {
                    waitCells.remove();
                    stationWaitOrder.remove(waitCell);
                }
            }
        }
    }

    public void addOrderDetail(OrderDetailDTO orderDetailDTO) {
        orderDetailDTOMap.put(orderDetailDTO.getTaskOrderId(), orderDetailDTO);
    }

    public void removeOrderDetail(String orderId) {
        orderDetailDTOMap.remove(orderId);
    }

    public OrderDetailDTO getOrderDetail(String orderId) {
        return orderDetailDTOMap.get(orderId);
    }

    public VehicleTaskPrepare getVehicleTaskPrepare(String taskId, String vehicleUniqueId, String vehicleCode) {
        VehicleTaskPrepare vehicleTaskPrepare = null;
        Map<String, VehicleTaskPrepare> map = taskFailedReasons.get(taskId);
        if (map != null) {
            vehicleTaskPrepare = map.get(vehicleUniqueId);
        }
        if (vehicleTaskPrepare == null) {
            vehicleTaskPrepare = new VehicleTaskPrepare();
            vehicleTaskPrepare.setVehicleUniqueId(vehicleUniqueId);
            vehicleTaskPrepare.setVehicleCode(vehicleCode);
        }
        return vehicleTaskPrepare;
    }

    //刷新可用资源
    public void refreshCanUseResource() {
        Iterator<Load> loadItreator = loadMap.values().iterator();
        CanUsePrepareResource prepareResource = new CanUsePrepareResource();
        Map<String, Load> canUseLoad = new HashMap<>();
        while (loadItreator.hasNext()) {
            Load load = loadItreator.next();
            if (load != null && loadTaskOrderLockMap.get(load.getId()) == null) {
                String taskId = loadLockMap.get(load.getId());
                if (taskId == null) {
                    canUseLoad.put(load.getId(), load);
                } else {
                    //看下任务是不是wait，wait的也可以使用
                    VehicleTask waitTask = executeTaskMap.get(taskId);
                    if (waitTask == null || TaskStatus.Wait.equals(waitTask.getTaskStatus())) {
                        canUseLoad.put(load.getId(), load);
                    }
                }
            }

        }
        prepareResource.setCanUseLoad(canUseLoad);

        //todo 储位，由于面积锁，目前不能够确定哪些储位可用哪些储位不可用
        //地面储位可用提前给
        List<String> useStorages = new ArrayList<>();
        useStorages.addAll(loadStorageLockMap.keySet());
        useStorages.addAll(taskStorageLockMap.keySet());

        Map<String, Storage> canUseGroundStorage = new HashMap<>();
        Iterator<Storage> storageIterator = storageMap.values().iterator();
        while (storageIterator.hasNext()) {
            Storage storage = storageIterator.next();
            if (storage != null && !useStorages.contains(storage.getId())) {
                canUseGroundStorage.put(storage.getId(), storage);
            }
        }
        prepareResource.setCanUseGroundStorage(canUseGroundStorage);
        canUsePrepareResource = prepareResource;
    }

    /**
     * 删除小车占用通道锁
     *
     * @param vehicleUniqueId
     */
    public void removeVehicleTunnelLock(String vehicleUniqueId) {
        if (null != tunnelVehicleMap) {
            Iterator<Map.Entry<String, Map<String, String>>> iterator = tunnelVehicleMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Map<String, String>> entry = iterator.next();
                if (null != entry && null != entry.getValue()) {
                    entry.getValue().remove(vehicleUniqueId);
                }
            }
        }
    }

    public void clearVehicleMarked(String vehicleUniqueId) {
        if (null != vehiclePreLockedMap) {
            vehiclePreLockedMap.remove(vehicleUniqueId);
        }
    }

    public LoadType getLoadType(String code) {
        if (code == null) {
            return null;
        }
        LoadType loadType = loadTypeMap.get(code);
        if (loadType == null) {
            loadType = GlobalMemory.loadTypeMap.get(code);
        }
        return loadType;
    }

    public LoadSpecification getLoadSpecification(String code) {
        if (code == null) {
            return null;
        }
        LoadSpecification loadType = loadSpecificationMap.get(code);
        if (loadType == null) {
            loadType = GlobalMemory.loadSpecificationMap.get(code);
        }
        return loadType;
    }

    public StorageType getStorageType(String code) {
        if (code == null) {
            return null;
        }
        StorageType storageType = storageTypeMap.get(code);
        if (storageType == null) {
            storageType = GlobalMemory.storageTypeMap.get(code);
        }
        return storageType;
    }

    public Map<String, StorageType> getAllStorageType() {
        Map<String, StorageType> storageTypeMap = new HashMap<>();
        storageTypeMap.putAll(GlobalMemory.storageTypeMap);
        storageTypeMap.putAll(this.storageTypeMap);
        return storageTypeMap;
    }

    public Map<String, LoadType> getAllLoadType() {
        Map<String, LoadType> loadTypeMap = new HashMap<>();
        loadTypeMap.putAll(GlobalMemory.loadTypeMap);
        loadTypeMap.putAll(this.loadTypeMap);
        return loadTypeMap;
    }

    /**
     * 根据小车唯一ID，查询工装尺寸
     *
     * @param vehicleUniqueId
     * @return
     */
    public Dimension getToolingDimension(String vehicleUniqueId) {
        if (StringUtils.isEmpty(vehicleUniqueId)) {
            return null;
        }
        VehicleInfo vehicleInfo = vehicleInfoMap.get(vehicleUniqueId);
        if (vehicleInfo == null || StringUtils.isEmpty(vehicleInfo.getToolingModelId())) {
            return null;
        }
        VehicleToolingModel vehicleToolingModel = this.getVehicleToolingModelMap().get(vehicleInfo.getToolingModelId());
        if (vehicleToolingModel == null) {
            return null;
        }
        return vehicleToolingModel.getDimension();
    }

    /**
     * 查询小车规格
     *
     * @param vehicleModelCodes
     * @return
     */
    public List<VehicleModel> getVehicleModels(List<String> vehicleModelCodes) {
        Map<String, VehicleModel> vehicleModelMap = new HashMap<>();
        vehicleModelMap.putAll(GlobalMemory.vehicleModelMap);
        vehicleModelMap.putAll(this.vehicleModelMap);
        List<VehicleModel> vehicleModels;
        if (CollectionUtils.isEmpty(vehicleModelCodes)) {
            vehicleModels = new ArrayList<>(vehicleModelMap.values());
        } else {
            vehicleModels = vehicleModelMap.values().stream()
                    .filter(item -> vehicleModelCodes.contains(item.getCode())).collect(Collectors.toList());
        }
        return vehicleModels;
    }

    /**
     * 根据小车唯一id查询小车规格
     *
     * @param vehicleUniqueId
     * @return
     */
    public VehicleModel getVehicleModelByVehicleUniqueId(String vehicleUniqueId) {
        if (StringUtils.isEmpty(vehicleUniqueId) || !vehicleMap.containsKey(vehicleUniqueId)) {
            return null;
        }
        Vehicle vehicle = vehicleMap.get(vehicleUniqueId);
        if (vehicle == null) {
            return null;
        }
        return getVehicleModel(vehicle.getVehicleModel());
    }

//    public TaskHoursStrategy getCurrentTaskStrategy(){
//        if(currentTaskStrategy == null) {
//            TaskBaseStrategyValue taskStrategyValue = new TaskBaseStrategyValue();
//            TaskHoursStrategy taskHoursStrategy = new TaskHoursStrategy();
//            taskHoursStrategy.setTaskBaseStrategyValue(taskStrategyValue);
//            taskHoursStrategy.setId(Util.createId(siteId,Constant.DEFAULT));
//            taskHoursStrategy.setSiteId(siteId);
//            return taskHoursStrategy;
//        }
//        return currentTaskStrategy;
//    }
//
//    public TaskHoursStrategy getTaskStrategy(){
//        return currentTaskStrategy;
//    }

    public void refreshTaskFailedResource() {
        taskFailedResourceDTO.getTaskLocations().clear();
        taskFailedResourceDTO.getVehicleLocations().clear();
        taskFailedResourceDTO.getTaskStorages().clear();
        taskFailedResourceDTO.getLoadStorages().clear();
    }

    public TrafficStrategy getCurrentTrafficStrategy() {
        if (currentTrafficStrategy == null) {
            TrafficStrategy trafficStrategy = new TrafficStrategy();
            trafficStrategy.setId(Util.createId(siteId, Constant.DEFAULT));
            trafficStrategy.setSiteId(siteId);
            return trafficStrategy;
        }
        return currentTrafficStrategy;
    }

    public TrafficStrategy getTrafficStrategy() {
        return currentTrafficStrategy;
    }

    public Map<String, Object> getCustomTriggerMemory(String triggerId) {
        return customTriggerMap.get(triggerId);
    }

    public Map<String, Object> saveCustomTriggerMemory(String triggerId, Map<String, Object> map) {
        return customTriggerMap.put(triggerId, map);
    }

    public void removeCustomTriggerMemory(String triggerId) {
        customTriggerMap.remove(triggerId);
    }

    public void saveVehicleModel(VehicleModel vehicleModel){
        if(!CollectionUtils.isEmpty(vehicleModel.getSupportLoadModels())){
            List<String> supportLoadTypes = new ArrayList<>();
            for(String loadModelCode : vehicleModel.getSupportLoadModels()){
                LoadSpecification loadSpecification = getLoadSpecification(loadModelCode);
                if(loadSpecification != null && loadSpecification.getLoadTypeCode() != null){
                    supportLoadTypes.add(loadSpecification.getLoadTypeCode());
                }
            }
            vehicleModel.setSupportLoadTypes(supportLoadTypes);
        }
        vehicleModelMap.put(vehicleModel.getCode(), vehicleModel);
    }

}
