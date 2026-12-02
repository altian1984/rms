package com.dao.vehicle.adapter;

import com.dao.common.log.RMSLogService;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.traffic.PathActionTask;
import com.dao.util.Constant;
import com.dao.util.CpuUtil;
import com.dao.util.SpringUtil;
import com.dao.vehicle.adapter.impl.AdapterPathActionTaskService;
import io.vertx.core.DeploymentOptions;
import io.vertx.core.Vertx;
import io.vertx.core.VertxOptions;
import io.vertx.core.WorkerExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 分发任务触发器
 *
 * @author wallen
 * @date 2024/7/26 11:51
 */
@Slf4j
@Service
public class AdapterTaskDistributeHandler {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    public static final Map<Integer, Vertx> vertxMap = new HashMap<>();

    private static final Map<String, VehicleComputationVerticle> verticleMap = new HashMap<>();

    public static final String Worker_Executor_Key = "vehicle_worker_pool";

    private static WorkerExecutor executor;

    public static void initExecutor() {
        if (executor == null) {
            executor = GlobalMemory.vertx.createSharedWorkerExecutor(Worker_Executor_Key,
                    CpuUtil.getVertxPoolSize(),
                    1000, TimeUnit.MILLISECONDS);
        }
    }

    private static VertxOptions getDefaultVertxOptions() {
        VertxOptions options = new VertxOptions();
        options.setWorkerPoolSize(CpuUtil.getVertxPoolSize());
        return options;
    }

    public static Vertx getVertx(Integer siteId) {
        return GlobalMemory.vertx;
//        Vertx vertx = vertxMap.computeIfAbsent(siteId, key -> Vertx.vertx(getDefaultVertxOptions()));
//        return vertx;
    }

    public static String getSimulatorKey(Integer siteId, String vehicleId) {
        return "sim_calc_" + siteId + "_" + vehicleId;
    }

    private void createVehicleComputationVerticle(Integer siteId, String vehicleId) {
        Vertx vertx = getVertx(siteId);
        String key = getSimulatorKey(siteId, vehicleId);

        VehicleComputationVerticle vehicleComputationVerticle = new VehicleComputationVerticle(siteId, vehicleId);
        DeploymentOptions deploymentOptions = new DeploymentOptions().setWorker(true);
        deploymentOptions.setWorkerPoolName(Worker_Executor_Key);
        vertx.deployVerticle(vehicleComputationVerticle, deploymentOptions);

        verticleMap.put(key, vehicleComputationVerticle);
    }

    public static void removeVehicleComputationVerticle(Integer siteId, String vehicleId) {
        Vertx vertx = getVertx(siteId);
        String key = getSimulatorKey(siteId, vehicleId);

        VehicleComputationVerticle vehicleComputationVerticle = verticleMap.get(key);
        if (vehicleComputationVerticle.deploymentID() != null) {
            vertx.undeploy(vehicleComputationVerticle.deploymentID());
        }
        verticleMap.remove(key);
    }

    public void distributeTask(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Collection<VehicleInfo> vehicleInfos = commonSiteMemory.getVehicleInfoMap().values();
        if (vehicleInfos.isEmpty()) {
            return;
        }

        initExecutor();

        Vertx vertx = getVertx(siteId);
        for (VehicleInfo item : vehicleInfos) {
            String vehicleId = item.getId();
            if (StringUtils.isEmpty(vehicleId)) {
                continue;
            }

            String key = getSimulatorKey(siteId, vehicleId);
            // 判断小车是否存在，不存在则创建
            if (!verticleMap.containsKey(key)) {
                createVehicleComputationVerticle(siteId, item.getId());
            }
            vertx.eventBus().send(key, "");
        }

        //查询内存中的模拟车
//        commonSiteMemory.getVehicleInfoMap().values().parallelStream().forEach(item -> {
//            handleVehicleInfo(siteId, item);
//        });
    }

    private void handleVehicleInfo(Integer siteId, VehicleInfo item) {

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        //校验小车是否急停，检查小车模型参数
        if (item.isEmergencyStop() || StringUtils.isEmpty(item.getVehicleModel())) {
            return;
        }
        Vehicle vehicle = commonSiteMemory.getVehicleMap().get(item.getId());
        if (vehicle == null) {
            return;
        }

        VehicleModel vehicleModel = commonSiteMemory.getVehicleModel(item.getVehicleModel());
        if (vehicleModel == null) {
            return;
        }
        String adapterType = vehicleModel.getAdapterType(vehicle);
        if (StringUtils.isEmpty(adapterType)) {
            return;
        }
        AdapterPathActionTaskService pathActionTaskService = null;
        try {
            pathActionTaskService = SpringUtil.getBean(Constant.ADAPTER_PATH_ACTION_TASK_ABUTMENT + adapterType,
                    AdapterPathActionTaskService.class);
        } catch (Exception e) {
            rmsLogService.error(siteId, "当前未找到适配器[{}]任务实现类", adapterType);
        }
        if (pathActionTaskService == null) {
            rmsLogService.debug(siteId, "当前未找到适配器[{}]任务实现类", adapterType);
            return;
        }
        try {
            PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskMap().get(item.getId());
            pathActionTaskService.handleVehiclePathActionTask(siteId, item.getId(), pathActionTask);
            if(pathActionTask != null){
                pathActionTaskService.setTaskRemainTime(siteId, item.getId(), pathActionTask);
            }
        } catch (Exception e) {
            rmsLogService.error(siteId, e, e.getMessage());
        }
    }
}
