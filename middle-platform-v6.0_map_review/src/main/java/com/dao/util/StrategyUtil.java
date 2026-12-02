package com.dao.util;

import com.dao.charger.dto.IdleHoursQuantumDTO;
import com.dao.common.StrategyEntity;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.GlobalMemory;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import org.apache.commons.collections.CollectionUtils;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;

public class StrategyUtil {

    public static boolean useTaskHoursStrategy(CommonSiteMemory commonSiteMemory, StrategyEntity strategyEntity){
        if (strategyEntity != null && !strategyEntity.isDisabled()) {
            boolean timeBetween = false;
            boolean vehicleStandby = false;
            //判断是否使用时间段规则
            if (strategyEntity.getUseIdleHours() == null){
                timeBetween = true;
            }else if (strategyEntity.getUseIdleHours()) {
                List<IdleHoursQuantumDTO> idleHoursQuantumDTOS = strategyEntity.getIdleHoursQuantumDTOS();
                if (!CollectionUtils.isEmpty(idleHoursQuantumDTOS)) {
//                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//                    String timeZoneId = commonSiteMemory.getTimeZoneId();
                    String timeZoneId = GlobalMemory.timeZoneId;
                    LocalDateTime localDateTime = LocalDateTime.now();
                    localDateTime = DateUtil.getLocalDateTimeByTineZone(localDateTime, timeZoneId);
                    List<DayOfWeek> weeks;
                    for (IdleHoursQuantumDTO idleHoursQuantumDTO : idleHoursQuantumDTOS) {
                        weeks = idleHoursQuantumDTO.getWeeks();
                        //判断当前星期日期是否一样
                        if (weeks.contains(localDateTime.getDayOfWeek())) {
                            //判断当前时间是否一致
                            boolean isTimeRange = DateUtil.isTimeRange(localDateTime.toLocalTime(), idleHoursQuantumDTO.getStartTime(), idleHoursQuantumDTO.getEndTime());
                            if (isTimeRange) {
                                //rmsLogService.debug(siteId,"是否是在闲时时间[{}]",isTimeRange);
                                timeBetween = true;
                                break;
                            }
                        }
                    }
                }
            }

            //判断是否使用vehicle空闲规则
            if (strategyEntity.getUseVehicleStandByPercent() == null){
                vehicleStandby = true;
            }else if (strategyEntity.getUseVehicleStandByPercent()) {
                //判断vehicle是否空闲
                List<VehicleWorkStatusDTO> allVehicleWorkStatus = commonSiteMemory.getAllVehicleWorkStatus();
                long IdleVehicleNumber = allVehicleWorkStatus.stream().filter(vehicleWorkStatusDTO-> VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) || VehicleStatus.Charging.equals(vehicleWorkStatusDTO.getVehicleStatus())).count();

                //获取当前site所有小车数量
                int currentSiteVehicleNum = allVehicleWorkStatus.size();
                double percent;
                if (currentSiteVehicleNum == 0) {
                    percent = 0D;
                }else {
                    percent = (IdleVehicleNumber / Integer.valueOf(currentSiteVehicleNum).doubleValue()) * 100;
                }

                if(percent > strategyEntity.getVehicleStandbyPercent()){
                    vehicleStandby = true;
                }
            }

            //同时使用则两个条件都满足,其它则只需满足一个条件即可
            boolean allUse = (strategyEntity.getUseIdleHours() != null && strategyEntity.getUseIdleHours()) && (strategyEntity.getUseVehicleStandByPercent() != null && strategyEntity.getUseVehicleStandByPercent());
            if (allUse) {
                return timeBetween && vehicleStandby;
            } else {
                return timeBetween || vehicleStandby;
            }
//            log.info("当前时间符合:[{}],空闲符合:[{}]",timeBetween,vehicleStandby);
        }
        return false;
    }
}
