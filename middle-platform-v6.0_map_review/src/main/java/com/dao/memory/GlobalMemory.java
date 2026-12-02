package com.dao.memory;

import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.ScheduledReporter;
import com.dao.certificate.CertificateInfo;
import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.certificate.entity.Verification;
import com.dao.collision3.Geometric.TFLockSys;
import com.dao.collision3.model.Box3;
import com.dao.entity.action.ActionModel;
import com.dao.entity.device.DeviceAdapterModel;
import com.dao.entity.device.DeviceCategory;
import com.dao.entity.device.action.DeviceAction;
import com.dao.entity.device.DeviceEntity;
import com.dao.entity.device.connect.ConnectionType;
import com.dao.entity.device.connect.PLCConnectionInfo;
import com.dao.dto.adapter.charger.ChargerAdapterLoginDTO;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.charger.Charger;
import com.dao.entity.charger.ChargingRecord;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.matrixMap.entity.MatrixModel;
import com.dao.metrics.MetricsTime;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.simulator.device.dto.SimulatorDeviceDTO;
import com.dao.station.StationProxy;
import com.dao.station.StationTypeDTO;
import com.dao.task.entity.TaskHoursStrategy;
import com.dao.traffic.TrafficStrategy;
import com.dao.traffic.dto.LockLogRecordInfo;
import com.dao.util.CpuUtil;
import com.dao.vertx.VerticleAbstractHandler;
import com.dao.vertx.VertxTimeDTO;
import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.dao.util.NullSafeConcurrentMap;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description: 管理全部需要公用的内存资源
 * @date 2020/09/02
 */

@Slf4j
@Data
public class GlobalMemory {

    /**
     * 高效几何锁系统
     */
    public static Map<String, TFLockSys> tfLockSysMap = new NullSafeConcurrentMap<>();

    /**
     * 几何锁系统
     */
    public static Map<String, GeometricSys3> geometricSysMap = new NullSafeConcurrentMap<>();

    /**
     * 载具车体圆形几何锁系统
     */
    public static Map<String, GeometricSys3> geometricCircleMap = new NullSafeConcurrentMap<>();

    /**
     * 载具车体圆形几何锁系统
     */
    public static Map<String, GeometricSys3> geometricOrderNodeMap = new NullSafeConcurrentMap<>();

    /**
     * 未注册小车信息
     */
    public static Map<String, Vehicle> unRegisterVehicleMap = new NullSafeConcurrentMap<>();

    /**
     * 未注册小车状态
     */
    public static Map<String, VehicleInfo> unRegisterVehicleInfoMap = new NullSafeConcurrentMap<>();

    /**
     * 连接中的小车
     */
    public static Map<String, Vehicle> connectingVehicleMap = new NullSafeConcurrentMap<>();

    /**
     * 删除的小车
     */
    public static Map<String, VehicleInfo> deleteVehicleInfoMap = new NullSafeConcurrentMap<>();
    /**
     * 设备动作列表,可供，地图编程，自定义任务，build路径动作，定义使用
     */
    public static Map<String, List<DeviceAction>> deviceActions = new NullSafeConcurrentMap<>();


    /**
     * 设备动作执行动作
     */
    public static Map<String, VehicleAction> deviceActionMap = new NullSafeConcurrentMap<>();
    /**
     * 设备控制器 连接池
     */
    public static Map<String, PLCConnectionInfo> connectionMap = new NullSafeConcurrentMap<>();


    /**
     * 设备控制器 未注册 连接池
     */
//    public static Map<String, PLCConnectionInfo> unRegisterConnectionMap = new NullSafeConcurrentMap<>();



    /**
     * 充电桩适配器信息(key:code)
     */
    public static Map<String, ChargerAdapterLoginDTO> chargerAdapterLoginDTOMap = new NullSafeConcurrentMap<>();

    /**
     * 充电桩
     */
    public static Map<String, Charger> chargerMap = new NullSafeConcurrentMap<>();
    /**
     * 基础任务
     */
    public static Map<String, CustomTask> customTaskMap = new NullSafeConcurrentMap<>();

    /**
     * 车辆类型
     */
    public static Map<String, VehicleType> vehicleTypeMap = new NullSafeConcurrentMap<>();

    public static Map<String, DeviceEntity> deviceMap = new NullSafeConcurrentMap<>();

    public static Map<String, DeviceEntity> unRegisterDeviceMap = new NullSafeConcurrentMap<>();

    public static boolean adapterConnect = false;

    public static String timeZoneId;

    public static Integer zoneId;

    /**
     * 记录充电桩相关充电记录(key:chargerId)
     */
    public static Map<String, ChargingRecord> chargingRecordMap = new NullSafeConcurrentMap<>();

    /**
     * 基础站点模版
     */
    public static Map<String, StationProxy> stationProxyMap = new NullSafeConcurrentMap<>();

    /**
     * 支持的站点插件 key-stationType key-站点所需要的特殊字段 value-字段是多选还是单个
     */
    public static Map<String, StationTypeDTO> supportStationType = new NullSafeConcurrentMap<>();

    /**
     * 通用载具类型
     */
    public static Map<String, LoadType> loadTypeMap = new NullSafeConcurrentMap<>();

    /**
     * 通用载具类型
     */
    public static Map<String, LoadSpecification> loadSpecificationMap = new NullSafeConcurrentMap<>();

    /**
     * 通用储位类型
     */
    public static Map<String, StorageType> storageTypeMap = new NullSafeConcurrentMap<>();

    /**
     * 线程池内存
     */
    public static Map<String, ExecutorService> threadPoolExecutorMap = new NullSafeConcurrentMap<>();

    /**
     * 线程内存
     */
    public static Map<String, Thread> threadMap = new NullSafeConcurrentMap<>();

    /**
     * 小车规格
     */
    public static Map<String, VehicleModel> vehicleModelMap = new NullSafeConcurrentMap<>();

    /**
     * 授权信息
     */
    public static CertificateInfo systemInfoDTO = null;

    public static Verification verification = null;

    public static Boolean hasUsbDevice = false;

    /**
     * 默认小车动作
     */
    public static Map<String, ActionModel> defaultVehicleActionModelMap = new NullSafeConcurrentMap<>();

    /**
     * 设备适配器信息
     */
    private static Map<ConnectionType, DeviceAdapterModel> deviceAdapterMap = new NullSafeConcurrentMap<>();

    /**
     * 适配器类型
     */
    public static Map<String, String> adapterTypes = new NullSafeConcurrentMap<>();

    /**
     * verticle内存
     */
    public static Map<String, VerticleAbstractHandler> verticleMap = new NullSafeConcurrentMap<>();

    /**
     * verticle地址
     */
    public static Map<String, String> verticleDeployMap = new NullSafeConcurrentMap<>();

    /**
     * 性能监控
     */
    public static Map<String, MetricsTime> metricsTimeMap = new NullSafeConcurrentMap<>();

    public static long recordMetricsTime = 0;

    public static long recordMetricsMin = 1;

    /**
     * vertx
     */
    public static Vertx vertx = Vertx.vertx(new VertxOptions()
            .setWorkerPoolSize(CpuUtil.getVertxPoolSize())
            .setMaxEventLoopExecuteTime(300)
            .setMaxEventLoopExecuteTimeUnit(TimeUnit.MILLISECONDS)
            .setBlockedThreadCheckInterval(100)
            .setBlockedThreadCheckIntervalUnit(TimeUnit.MILLISECONDS)
            .setMaxWorkerExecuteTime(1000)
            .setMaxWorkerExecuteTimeUnit(TimeUnit.MILLISECONDS)
            .setWarningExceptionTime(5000)
            .setWarningExceptionTimeUnit(TimeUnit.MILLISECONDS));

    public static MetricRegistry metricRegistry = new MetricRegistry();

    public static ScheduledReporter scheduledReporter = null;

    /**
     * 任务策略
     */
    public static Map<String, TaskHoursStrategy> taskHoursStrategyMap = new NullSafeConcurrentMap<>();

    /**
     * 锁格策略
     */
    public static Map<String, TrafficStrategy> trafficStrategyMap = new NullSafeConcurrentMap<>();

    public static Map<String, String> threadNames = new NullSafeConcurrentMap<>();

    public static Map<String, String> logPaths = new NullSafeConcurrentMap<>();

    public static Map<String, VertxTimeDTO> vertxTimeDTOMap = new NullSafeConcurrentMap<>();

    public static Map<String, Object> beanMap = new NullSafeConcurrentMap<>();

    public static Map<String, String> beanNameMap = new NullSafeConcurrentMap<>();

    public static Map<String, LockLogRecordInfo> logRecordInfoMap = new NullSafeConcurrentMap<>();

    /**
     * 设备状态信息（key："siteId-mapElementCode"）
     */
    public static Map<String, SimulatorDeviceDTO>                     simulatorDeviceMap = new ConcurrentHashMap<>();

    /**
     * 地图类型
     */
    public static Map<String, MatrixModel> matrixModelMap = new NullSafeConcurrentMap<>();
    /**
     * 获取可用真实充电桩
     *
     * @param siteId
     * @return
     */
    public static List<Charger> getAvailableChargerList(Integer siteId) {
        return chargerMap.values().stream().filter(item -> Objects.equals(item.getSiteId(), siteId)
                && item.getRegister() && !item.getDisabled()).collect(Collectors.toList());
    }

    /**
     * 新增充电桩适配器
     *
     * @param chargerAdapterLoginDTO
     */
    public static void addChargerAdapter(ChargerAdapterLoginDTO chargerAdapterLoginDTO) {
        chargerAdapterLoginDTOMap.put(chargerAdapterLoginDTO.getCode(), chargerAdapterLoginDTO);
    }

    /**
     * 查询充电桩适配器
     *
     * @param code
     * @return
     */
    public static ChargerAdapterLoginDTO getChargerAdapter(String code) {
        if (StringUtils.isEmpty(code)) {
            return null;
        }
        return chargerAdapterLoginDTOMap.get(code);
    }

    public static Map<String, ChargerAdapterLoginDTO> getAllChargerAdapter() {
        return chargerAdapterLoginDTOMap;
    }

    /**
     * 根据充电桩ID查询充电桩
     *
     * @param id
     */
    public static Charger getChargerByChargerId(String id) {
        return chargerMap.get(id);
    }

    /**
     * 保存充电桩
     *
     * @param charger
     */
    public static void saveCharger(Charger charger) {
        if (charger == null || StringUtils.isEmpty(charger.getId())) {
            return;
        }
        chargerMap.put(charger.getId(), charger);
    }

    public static PLCConnectionInfo getPLCConnectionInfoById(String id) {
        if (StringUtils.isEmpty(id)) {
            return null;
        }
        return connectionMap.values().stream().filter(item -> !StringUtils.isEmpty(item.getId()) && id.equals(item.getId())).findFirst().orElse(null);
    }

    public static PLCConnectionInfo getPLCConnectionInfoByCode(String code) {
        if (StringUtils.isEmpty(code)) {
            return null;
        }
        return connectionMap.values().stream().filter(item -> !StringUtils.isEmpty(item.getCode()) && code.equals(item.getCode())).findFirst().orElse(null);
    }

    public static PLCConnectionInfo getPLCConnectionInfoByIp(String ip) {
        if (StringUtils.isEmpty(ip)) {
            return null;
        }
        return connectionMap.values().stream().filter(item -> !StringUtils.isEmpty(item.getIp()) && ip.equals(item.getIp())).findFirst().orElse(null);
    }

    public synchronized static void addConnectInfo(String key, PLCConnectionInfo connectionInfo) {
        if (StringUtils.isEmpty(key) || connectionInfo == null) return;
        connectionMap.put(key, connectionInfo);
    }

    public synchronized static void deleteConnectInfo(String key) {
        if (StringUtils.isEmpty(key)) return;
        connectionMap.remove(key);
    }

    public static String getDeviceByTaskId(String taskId) {
//        String key = deviceEntity.getId()+"-task-"+actionCode+"-task-"+taskId;
        if (StringUtils.isEmpty(taskId) || CollectionUtils.isEmpty(deviceActionMap)) return "";
        String key = deviceActionMap.keySet().stream().filter(item -> item.contains(taskId)).findFirst().orElse(null);
        if (!StringUtils.isEmpty(key)) {
            String[] k = key.split("-task-");
            String deviceId = k[0];
            return deviceId;
        }
        return "";
    }


    //电梯code查到device 查到任务
    public static List<String> getDeviceTasks(String locationCode) {
//        String key = deviceEntity.getId()+"-task-"+actionCode+"-task-"+taskId;
        if (StringUtils.isEmpty(locationCode) || CollectionUtils.isEmpty(deviceActionMap)) return new ArrayList<>();
        DeviceEntity device = GlobalMemory.deviceMap.values().stream().filter(deviceEntity -> locationCode.equals(deviceEntity.getDeviceLocation())).findFirst().orElse(null);
        String deviceId;
        if (device != null) {
            deviceId = device.getId();
        } else {
            deviceId = null;
        }
        if (deviceId != null) {
            List<String> keys = deviceActionMap.keySet().stream().filter(key -> key.contains(deviceId)).collect(Collectors.toList());
            return keys;
        }
        return new ArrayList<>();
    }

    public static void deleteDeviceTaskByTaskId(String taskId) {
        //        String key = deviceEntity.getId()+"-task-"+actionCode+"-task-"+taskId;
        if (StringUtils.isEmpty(taskId) || CollectionUtils.isEmpty(deviceActionMap)) return;
        deviceActionMap.keySet().removeIf(k -> k.contains(taskId));
    }

    public static void addDeviceAdapterModel(DeviceAdapterModel deviceAdapterModel) {
        deviceAdapterMap.put(deviceAdapterModel.getConnectType(), deviceAdapterModel);
    }

    public static List<DeviceAdapterModel> getDeviceAdapterModel() {
        return new ArrayList<>(deviceAdapterMap.values());
    }

    public static ConnectionType getConnectTypeByAdapterCode(String code) {
        if (StringUtils.isEmpty(code)) return null;
        DeviceAdapterModel model = deviceAdapterMap.values().stream().filter(x -> x.getAdapterCode().equals(code)).findFirst().orElse(null);
        if (model != null) {
            return model.getConnectType();
        }
        return null;
    }

    public static String getAdapterCodeByConnectType(ConnectionType type) {
        DeviceAdapterModel model = deviceAdapterMap.get(type);
        return model.getAdapterCode();
    }

    public static void addDeviceCategory(DeviceCategory category) {
        DeviceAdapterModel model = deviceAdapterMap.get(category.getConnectType());
        if (model != null) {
            List<DeviceCategory> supportCategory = model.getSupportCategory();
            if (org.apache.commons.collections.CollectionUtils.isEmpty(supportCategory)) {
                supportCategory = new ArrayList<>();
            }
            DeviceCategory c = supportCategory.stream().filter(item -> category.getCode().equals(item.getCode())).findFirst().orElse(null);
            if (c != null) {
                supportCategory.set(supportCategory.indexOf(c), category);
            } else {
                supportCategory.add(category);
            }
        }
    }

    public static void deleteDeviceCategory(String categoryId, ConnectionType connectionType) {
        DeviceAdapterModel model = deviceAdapterMap.get(connectionType);
        if (model != null) {
            List<DeviceCategory> supportCategory = model.getSupportCategory();
            if (!org.apache.commons.collections.CollectionUtils.isEmpty(supportCategory)) {
                supportCategory.removeIf(x -> categoryId.equals(x.getId()));
            }
        }
    }
}
