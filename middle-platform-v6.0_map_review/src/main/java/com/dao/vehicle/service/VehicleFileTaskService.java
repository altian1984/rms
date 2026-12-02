package com.dao.vehicle.service;

import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.vehicle.entity.VehicleFileTask;
import com.dao.vehicle.entity.VehicleFileTaskSearchParam;
import com.dao.vehicle.entity.VehicleFileTaskType;
import com.dao.vehicle.repository.VehicleFileTaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-27 15:45
 */
@Service
@Slf4j
public class VehicleFileTaskService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VehicleFileTaskRepository vehicleFileTaskRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    /**
     * 保存文件任务
     */
    public VehicleFileTask saveVehicleFileTask(VehicleFileTask vehicleFileTask){
        vehicleFileTask.setUpdatedByUser(UserThreadLocalManager.getUserName());
        vehicleFileTask.setUpdateTime(LocalDateTime.now());
        VehicleFileTask task = vehicleFileTaskRepository.save(vehicleFileTask);
        return task;
    }

    /**
     * 获取正在执行的任务
     * @return
     */
    public VehicleFileTask getExecutingTask(Integer siteId, String robotId, String fileStatus){
        VehicleFileTask executingTask = vehicleFileTaskRepository.getExecutingTask(siteId, robotId, fileStatus);
        return executingTask;
    }

    /**
     * 修改任务状态
     * @param fileStatus
     * @param vehicleFileTaskId
     */
    public void updateVehicleFileTaskStatus(String vehicleFileTaskId, String fileStatus, Integer fileProgress){
        Optional<VehicleFileTask> vehicleFileTask = vehicleFileTaskRepository.findById(vehicleFileTaskId);
        if (vehicleFileTask != null && vehicleFileTask.isPresent()){
            VehicleFileTask file = vehicleFileTask.get();
            if (fileProgress != null){
                file.setFileProgress(fileProgress);
            }
            file.setFileStatus(fileStatus);
            file.setUpdatedByUser(UserThreadLocalManager.getUserName());
            file.setUpdateTime(LocalDateTime.now());
            vehicleFileTaskRepository.save(file);
        }
    }

    /**
     * 小车重新登录时，判断小车是否存在升级任务，如果存在则将升级任务修改为升级成功
     * @param siteId
     * @param robotId
     */
    public void updateVehicleUpgradeFileTask(Integer siteId, String robotId){
        VehicleFileTask executingTask = vehicleFileTaskRepository.getExecutingTask(siteId, robotId, "1");
        if (executingTask != null && executingTask.getVehicleFileTaskType().equals(VehicleFileTaskType.UPGRADE)){
            executingTask.setFileStatus("0");
            executingTask.setUpdatedByUser(UserThreadLocalManager.getUserName());
            executingTask.setUpdateTime(LocalDateTime.now());
            vehicleFileTaskRepository.save(executingTask);
        }
    }


    /**
     * 修改VehicleFileTask
     * @param vehicleFileTask
     */
    public void updateVehicleFileTask(VehicleFileTask vehicleFileTask){
        VehicleFileTask oldVehicleFileTask = vehicleFileTaskRepository.findById(vehicleFileTask.getFileTaskId()).get();
        if (oldVehicleFileTask != null){
            if (!StringUtils.isEmpty(vehicleFileTask.getFileStatus())){
                oldVehicleFileTask.setFileStatus(vehicleFileTask.getFileStatus());
                oldVehicleFileTask.setUpdatedByUser(UserThreadLocalManager.getUserName());
                oldVehicleFileTask.setUpdateTime(LocalDateTime.now());
                vehicleFileTaskRepository.save(oldVehicleFileTask);
            }
        }
    }

    /**
     * 查询VehicleFileTask
     */
    public List<VehicleFileTask> getVehicleFileTaskList(VehicleFileTaskSearchParam param){
        String  vehicleCode = param.getVehicleCode();
        String  vehicleType = param.getVehicleType();
        Integer siteId = param.getSiteId();
        List<VehicleFileTaskType> taskTypes = param.getFileTaskTypes();
        List<VehicleFileTask> result = vehicleFileTaskRepository.findAllBySiteIdAndVehicleCodeAndVehicleType(siteId,vehicleCode,vehicleType);
        if(!CollectionUtils.isEmpty(result) && !CollectionUtils.isEmpty(taskTypes)){
            result = result.stream().filter(item->taskTypes.contains(item.getVehicleFileTaskType())).collect(Collectors.toList());
        }
        return result;
    }

    /**
     * 获取最新的文件任务
     *
     */
    public VehicleFileTask getLatestVehicleFileTask(Integer siteId, String vehicleCode,String vehicleType, List<VehicleFileTaskType> taskTypes){
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (siteId == null) {
            throw new RuntimeException("siteId不能为空");
        } else {
            c1.and("siteId").is(siteId);
        }
        if (!StringUtils.isEmpty(vehicleCode)) {
            c1.and("vehicleCode").is(vehicleCode);
        }
        if (!StringUtils.isEmpty(vehicleType)) {
            c1.and("vehicleType").is(vehicleType);
        }
        if (!CollectionUtils.isEmpty(taskTypes)){
            c1.and("VehicleFileTaskType").in(taskTypes);
        }
        List<Sort.Order> orders = new ArrayList<Sort.Order>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "createTime"));
        Sort sort = Sort.by(orders);
        query.with(sort);
        query.addCriteria(c1);
        List<VehicleFileTask> list = mongoTemplate.find(query, VehicleFileTask.class);
        if (!CollectionUtils.isEmpty(list)){
            return list.get(0);
        }
        return null;
    }



}
