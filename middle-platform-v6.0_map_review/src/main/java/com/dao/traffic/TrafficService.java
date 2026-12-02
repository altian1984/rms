package com.dao.traffic;



import com.dao.common.log.RMSLogService;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.path.TaskStatus;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapRepository;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.ScopeRepository;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;


/**
 * @author：wangrifeng
 * @date: 2020/3/24
 */
@Slf4j
@Service
public class TrafficService {


    private static final String COORDINATOR_TRAFFIC_RCS_PATH_ACTION = "COORDINATOR_TRAFFIC_RCS_PATH_ACTION";

    private static final String COORDINATOR_TRAFFIC_WCS_EVENT = "COORDINATOR_TRAFFIC_WCS_EVENT";

    private static final String TOTE_WCS_VEHICLE_RT_STATUS = "TOTE_WCS_VEHICLE_RT_STATUS";

    private static final String LATENT_LIFTING_WCS_VEHICLE_RT_STATUS = "LATENT_LIFTING_WCS_VEHICLE_RT_STATUS";


    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private TrafficLockPreLockService trafficLockPreLockService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    @Autowired
    private MongoTemplate mongoTemplate;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @Autowired
    private MatrixMapRepository matrixMapRepository;

    @Autowired
    private ScopeRepository scopeRepository;



    @Transactional
    public PathActionTask saveTask(PathActionTask pathActionTask) {
        //todo 判断rcsTask和vehicleStatus
        //todo 判断必填字段，缺少则throwexception
        if (pathActionTask != null && pathActionTask.getVehicleCode() != null && pathActionTask.getSiteId() != null) {
            pathActionTask.setTaskStepId(pathActionTask.getTaskId() + Constant.HYPHEN + pathActionTask.getStep());
            pathActionTask.setStartTime(System.currentTimeMillis());
            Integer siteId = pathActionTask.getSiteId();
            String vehicleCode = pathActionTask.getVehicleCode();
            String vehicleModel = pathActionTask.getVehicleModel();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            //Map<String, VehicleInfo> vehicleInfoMap = commonSiteMemory.getVehicleInfoMap();

            //Map<String, PathActionTask> pathActionTaskMap = memoryCacheService.getPathActionTasksBysiteId(siteId);
            PathActionTask task = commonSiteMemory.getPathActionTaskByVehicle(vehicleCode,vehicleModel);
            String cloneTask = Util.GSON.toJson(task);
            PathActionTask oldTask = Util.GSON.fromJson(cloneTask, PathActionTask.class);
            //如果小车有正在执行中的任务，不予替换新任务
            if (oldTask != null && (oldTask.getTaskStatus().equals(TaskStatus.New) || oldTask.getTaskStatus().getCode().equals(TaskStatus.Executing.getCode()))) {
                rmsLogService.debug(siteId, "小车[{}]当前存在任务[{}]-[{}]", vehicleCode, oldTask.getTaskId(), oldTask.getStep());
                return oldTask;
            }
            //小车没有正在执行的任务
            //小车当前的任务已经finished
            //小车当前的任务需要reExecuting
            //小车当前的任务已经canceled
            Vehicle vehicle = commonSiteMemory.getVehicleByVehicleCode(vehicleCode,vehicleModel);
            VehicleInfo vehicleInfo = commonSiteMemory.getVehicleInfoByVehicleCode(vehicleCode,vehicleModel);
            if (vehicle == null || vehicleInfo == null) {
                return null;
            }


            //System.out.println("保存小车"+pathActionTask.getVehicleCode()+"任务"+pathActionTask.getTaskId()+"-"+pathActionTask.getStep()+"，时间:"+System.currentTimeMillis());
            pathActionTask.setArriveCurrentCellTime(System.currentTimeMillis());
            pathActionTask.setStartTime(System.currentTimeMillis());
            //pathActionTask.setSendFlag(false);
            pathActionTask.setAdapterReloadPath(false);
            //如果是重算后的新任务，需要记住重算之前的index和重算时间
            if (null != oldTask) {
                pathActionTask.setReExecuteTime(oldTask.getReExecuteTime());
                pathActionTask.setReExecuteSequence(oldTask.getReExecuteSequence());
                //老任务已经下发过 OrderUpdateId必须保存到新任务里面
                pathActionTask.setOrderUpdateId(oldTask.getOrderUpdateId());
            }
//            pathActionTask.setEndIndex(null);
//            pathActionTask.setEndActionIndex(null);
//            pathActionTask.setStartIndex(null);
//            pathActionTask.setStartActionIndex(null);
            pathActionTask.setTaskStatus(TaskStatus.New);
            commonSiteMemory.addPathActionTask(pathActionTask);

            try {
                trafficLockPreLockService.preLockOrderNodes(pathActionTask, vehicleInfo);
            } catch (Exception exception) {

            }

            rmsLogService.debug(pathActionTask.getSiteId(), "保存小车[{}]任务[{}]-[{}]", pathActionTask.getVehicleCode(), pathActionTask.getTaskId(), pathActionTask.getStep());

            return pathActionTask;
        }
        return null;
    }

    public void updateTask(){

    }

    /**
     * 获取小车的当前任务路径
     *
     * @param siteId
     * @param vehicleCode
     * @return
     */
    public PathActionTask getPathActionTaskByVehicleCode(Integer siteId, String vehicleCode, String vehicleModel){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            return  commonSiteMemory.getPathActionTaskByVehicle(vehicleCode,vehicleModel);
        } else {
            return null;
        }
    }

    /**
     * 获取当前site任务列表
     *
     * @param siteId
     * @return
     */
    public Map<String, PathActionTask> getPathActionTasks(Integer siteId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != commonSiteMemory) {
            return  commonSiteMemory.getPathActionTaskMap();
        } else {
            return null;
        }
    }
}
