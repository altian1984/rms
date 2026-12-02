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
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.vehicle.adapter.impl.AdapterPathActionTaskService;
import io.vertx.core.AbstractVerticle;
import io.vertx.core.Vertx;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

/**
 * @author Jie.Tan
 * @date 2025/4/30 10:54
 */
@Slf4j
public class VehicleComputationVerticle extends AbstractVerticle {

    Integer siteId;

    String vehicleId;

    private RMSLogService rmsLogService;

    public VehicleComputationVerticle(Integer siteId, String vehicleId) {
        this.siteId = siteId;
        this.vehicleId = vehicleId;

        RMSLogService logService = SpringUtil.getBean(RMSLogService.class);
        logService.setLog(log);
        this.rmsLogService = logService;
    }

    @Override
    public void start() throws Exception {
        super.start();
        initVerticle();
    }

    @Override
    public void stop() throws Exception {
        super.stop();
    }

    public void initVerticle(){

        String key = AdapterTaskDistributeHandler.getSimulatorKey(siteId, vehicleId);
        Vertx vertx1 = AdapterTaskDistributeHandler.getVertx(siteId);

        vertx1.eventBus().localConsumer(key, message -> {
            doTask();
        });
    }

    private CommonSiteMemoryManager commonSiteMemoryManager;

    private CommonSiteMemory getCommonSiteMemory() {
        if (commonSiteMemoryManager == null) {
            commonSiteMemoryManager = SpringUtil.getBean(CommonSiteMemoryManager.class);
        }
        assert commonSiteMemoryManager != null;
        return commonSiteMemoryManager.getSiteMemory(siteId);
    }

    private long lastTime = 0;

    private void doTask(){
        if (System.currentTimeMillis() - lastTime <= 15) {
            // rmsLogService.debug(siteId, "车辆[{}]计算任务过于频繁，跳过", vehicleId);
            return;
        }

        // printThreadName();
        long start = System.currentTimeMillis();
        handleComputationTask();
        long end = System.currentTimeMillis();
        if (end - start > 50) {
            rmsLogService.debug(siteId, "车辆[{}]计算任务耗时:{}ms, 线程名[{}]", vehicleId, end - start, getThreadName());
        }
        lastTime = System.currentTimeMillis();
    }

    private void handleComputationTask() {

        long[] timeRecord = new long[6];
        long[] timeInterval = new long[5];
        timeRecord[0] = System.currentTimeMillis();

        CommonSiteMemory commonSiteMemory = getCommonSiteMemory();
        VehicleInfo item = commonSiteMemory.getVehicleInfoMap().get(vehicleId);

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
        timeRecord[1] = System.currentTimeMillis();

        try {
            PathActionTask pathActionTask = commonSiteMemory.getPathActionTaskMap().get(item.getId());
            timeRecord[2] = System.currentTimeMillis();

            pathActionTaskService.handleVehiclePathActionTask(siteId, item.getId(), pathActionTask);
            timeRecord[3] = System.currentTimeMillis();

            if(pathActionTask != null){
                pathActionTaskService.setTaskRemainTime(siteId, item.getId(), pathActionTask);
            }
            timeRecord[4] = System.currentTimeMillis();
        } catch (Exception e) {
            rmsLogService.error(siteId, e, e.getMessage());
        }
        timeRecord[5] = System.currentTimeMillis();

        for (int i = 1; i < timeRecord.length; i++) {
            timeInterval[i - 1] = timeRecord[i] - timeRecord[i - 1];
        }

        boolean hasOverTime = false;
        boolean[] overFlags = new boolean[timeInterval.length];
        for (int i = 0; i < timeInterval.length; i++) {
            overFlags[i] = timeInterval[i] > 15;
            hasOverTime = hasOverTime || overFlags[i];
        }

        if (hasOverTime) {
            rmsLogService.debug(siteId, "车辆[{}]计算任务超时标识[{}]], 详细[{}]", vehicleId, Util.GSON.toJson(overFlags), Util.GSON.toJson(timeInterval));
        }

    }

    private long lastPrintTime = 0; // 上次打印时间
    private static final long PRINT_INTERVAL = 1000 * 30; // 打印间隔时间，单位毫秒
    // 抽样打印当前计算使用的线程名字
    private void printThreadName() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastPrintTime < PRINT_INTERVAL) {
            return;
        }

        String threadName = getThreadName();
        rmsLogService.debug(siteId, "小车[{}]VehicleComputation运行的线程名称: {}", this.vehicleId, threadName);

        this.lastPrintTime = System.currentTimeMillis();
    }

    private static String getThreadName() {
        Thread thread = Thread.currentThread();
        return thread.getName();
    }

}
