package com.dao.traffic.log;

import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.tasklog.LogLevel;
import com.dao.traffic.PathActionTask;
import com.dao.translate.I18nService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class RunningLogService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    /**
     * 保存交通管控锁格任务路径运行实时日志
     *
     * @param siteId
     * @param vehicleUniqueId
     * @param logLevel
     * @param pathActionTask
     * @param detailFormat
     * @param arguments
     * @param solution
     */
    public void saveTrafficLockRunningLog(int siteId, String vehicleUniqueId, LogLevel logLevel, PathActionTask pathActionTask,
                                          String detailFormat, List<String> arguments, String solution) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);

        Map<String, TrafficLockRunningLogDTO> trafficLockRunningLogDTOMap = siteMemory.getTrafficLockRunningLogMap();
        if (trafficLockRunningLogDTOMap.containsKey(vehicleUniqueId)) {
            TrafficLockRunningLogDTO agvRunningInfoDTO = trafficLockRunningLogDTOMap.get(vehicleUniqueId);
//            if (null != detailFormat && null != arguments) {
//                 if(detailFormat.equals(trafficLockRunningLogDTO.getDetailFormat())
//                        && arguments.equals(trafficLockRunningLogDTO.getArguments())) {
//                     trafficLockRunningLogDTO.setLogUpdateTime(System.currentTimeMillis());
//                 }
//            }
            agvRunningInfoDTO.setLogLevel(logLevel);
            agvRunningInfoDTO.setArguments(arguments);
//            agvRunningInfoDTO.setLocationId(locationId);
//            agvRunningInfoDTO.setLoadIds(loadIds);
            agvRunningInfoDTO.setVehicleUniqueId(vehicleUniqueId);
            if (null != pathActionTask) {
                agvRunningInfoDTO.setVehicleCode(pathActionTask.getVehicleCode());
                agvRunningInfoDTO.setTaskId(pathActionTask.getTaskId());
                agvRunningInfoDTO.setStepId(pathActionTask.getStep());
                agvRunningInfoDTO.setTaskStatus(pathActionTask.getTaskStatus());
            }
            agvRunningInfoDTO.setDetailFormat(detailFormat);
            agvRunningInfoDTO.setSolution(solution);
            agvRunningInfoDTO.setSiteId(siteId);
            agvRunningInfoDTO.setLogUpdateTime(System.currentTimeMillis());
            trafficLockRunningLogDTOMap.put(vehicleUniqueId, agvRunningInfoDTO);
        } else {
            TrafficLockRunningLogDTO agvRunningInfoDTO = new TrafficLockRunningLogDTO();
            agvRunningInfoDTO.setLogLevel(logLevel);
            agvRunningInfoDTO.setArguments(arguments);
//            agvRunningInfoDTO.setLocationId(locationId);
//            agvRunningInfoDTO.setLoadIds(loadIds);
            agvRunningInfoDTO.setVehicleUniqueId(vehicleUniqueId);
            if (null != pathActionTask) {
                agvRunningInfoDTO.setVehicleCode(pathActionTask.getVehicleCode());
                agvRunningInfoDTO.setTaskId(pathActionTask.getTaskId());
                agvRunningInfoDTO.setStepId(pathActionTask.getStep());
                agvRunningInfoDTO.setTaskStatus(pathActionTask.getTaskStatus());
            }
            agvRunningInfoDTO.setDetailFormat(detailFormat);
            agvRunningInfoDTO.setSolution(solution);
            agvRunningInfoDTO.setSiteId(siteId);
            agvRunningInfoDTO.setLogUpdateTime(System.currentTimeMillis());
            trafficLockRunningLogDTOMap.put(vehicleUniqueId, agvRunningInfoDTO);
        }
    }

    /**
     * 删除交通管控锁格任务路径运行实时日志
     *
     * @param vehicleUniqueId
     * @param siteMemory
     */
    public void removeTrafficLockRunningLog(String vehicleUniqueId, CommonSiteMemory siteMemory) {
        if (null != siteMemory) {
            Map<String, TrafficLockRunningLogDTO> trafficLockRunningLogDTOMap = siteMemory.getTrafficLockRunningLogMap();
            if (null != trafficLockRunningLogDTOMap) {
                trafficLockRunningLogDTOMap.remove(vehicleUniqueId);
            }
        }
    }

    /**
     * 查询交通管控锁格任务路径运行实时日志
     *
     * @param siteId
     * @param vehicleUniqueId
     */
    public TrafficLockRunningLogDTO getTrafficLockLogByVehicleUniqueId(int siteId, String vehicleUniqueId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (null != siteMemory) {
            Map<String, TrafficLockRunningLogDTO> trafficLockRunningLogDTOMap = siteMemory.getTrafficLockRunningLogMap();
            if (null != trafficLockRunningLogDTOMap) {
                TrafficLockRunningLogDTO trafficLockRunningLogDTO = trafficLockRunningLogDTOMap.get(vehicleUniqueId);
                if (null != trafficLockRunningLogDTO && null != trafficLockRunningLogDTO.getDetailFormat()) {
                    if (null != trafficLockRunningLogDTO.getArguments() && !trafficLockRunningLogDTO.getArguments().isEmpty()) {
                        String value = i18nService.getValueWithParamFromI18n(trafficLockRunningLogDTO.getDetailFormat(), trafficLockRunningLogDTO.getArguments());
                        trafficLockRunningLogDTO.setRunningLogTypeI18n(value);
                        return trafficLockRunningLogDTO;
                    } else {
                        String value = i18nService.getValueFromI18n(trafficLockRunningLogDTO.getDetailFormat());
                        trafficLockRunningLogDTO.setRunningLogTypeI18n(value);
                        return trafficLockRunningLogDTO;

                    }

                }
            }
        }
        return null;
    }

    /**
     * 查询区域所有交通管控锁格任务路径运行实时日志
     *
     * @param siteId
     */
    public Map<String, TrafficLockRunningLogDTO> getTrafficLockLogs(int siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        return siteMemory.getTrafficLockRunningLogMap();
    }

}
