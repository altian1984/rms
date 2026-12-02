package com.dao.charger.service;

import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.repository.ChargingStrategyRepository;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.memory.GlobalMemory;
import com.dao.vehicle.dto.VehicleWorkStatusDTO;
import com.dao.vehicle.service.VehicleService;
import com.dao.charger.entity.VehicleStandbyPercent;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.dto.IdleHoursQuantumDTO;
import com.dao.charger.entity.IdleHoursStrategy;
import com.dao.charger.repository.VehicleStandbyPercentRepository;
import com.dao.charger.repository.IdleHoursStrategyRepository;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.util.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/05/19
 */
@Service
@Slf4j
public class IdleHoursStrategyService {

    @Autowired
    private IdleHoursStrategyRepository idleHoursStrategyRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private VehicleStandbyPercentRepository vehicleStandbyPercentRepository;

    @Autowired
    private ChargingStrategyRepository chargingStrategyRepository;

    @Autowired
    private VehicleService vehicleService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog( RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    /**
     * 根据siteId查询闲时充电策略
     *
     * @param siteId
     * @return
     */
    public IdleHoursStrategy getIdleHoursBySiteId(Integer siteId, String chargeStrategyId) {
        if(siteId == null){
            return null;
        }
        //String id = IdleHoursStrategy.createId(siteId, null, null);
        IdleHoursStrategy idleHoursStrategy = idleHoursStrategyRepository.getBySiteIdAndChargeStrategyId(siteId, chargeStrategyId);
        if (idleHoursStrategy == null){
            return null;
        }
        return idleHoursStrategy;
    }

    /**
     * 根据siteId查询闲时充电策略
     *
     * @param siteId
     * @return
     */
    public List<IdleHoursStrategy> getIdleHoursBySiteId(Integer siteId) {
        if(siteId == null){
            return null;
        }
        return idleHoursStrategyRepository.findAllBySiteId(siteId);
    }

    /**
     * 更新闲时充电策略
     *
     * @param idleHoursStrategy
     */
//    public void updateIdleHours(IdleHoursStrategy idleHoursStrategy) {
//        IdleHoursStrategy oldIdleHoursStrategy = this.getIdleHoursBySiteId(idleHoursStrategy.getSiteId());
//        if (oldIdleHoursStrategy==null){
//            throw new RMSException(ResultCode.FAILED.getCode(),"wcs.wcsException.idleHoursStrategy.siteNotExist");
//        }
//        if (oldIdleHoursStrategy.getSiteId() == null){
//            throw new RMSException(ResultCode.FAILED.getCode(),"wcs.wcsException.idleHoursStrategy.siteNotExist");
//        }
//        if (!CollectionUtils.isEmpty(idleHoursStrategy.getIdleHoursQuantumDTOS())) {
//            oldIdleHoursStrategy.setIdleHoursQuantumDTOS(idleHoursStrategy.getIdleHoursQuantumDTOS());
//        }
//        if (idleHoursStrategy.getVehicleStandbyMinute() != null) {
//            oldIdleHoursStrategy.setVehicleStandbyMinute(idleHoursStrategy.getVehicleStandbyMinute());
//        }
//        if (idleHoursStrategy.getVehicleStandbyPercent() != null) {
//            oldIdleHoursStrategy.setVehicleStandbyPercent(idleHoursStrategy.getVehicleStandbyPercent());
//        }
//
//        if (idleHoursStrategy.getUseVehicleStandByPercent()!=null) {
//            oldIdleHoursStrategy.setUseVehicleStandByPercent(idleHoursStrategy.getUseVehicleStandByPercent());
//        }
//        if (idleHoursStrategy.getUseIdleHours()!=null) {
//            oldIdleHoursStrategy.setUseIdleHours(idleHoursStrategy.getUseIdleHours());
//        }
//
//        idleHoursStrategyRepository.save(oldIdleHoursStrategy);
//    }

    /**
     * 创建闲时充电策略
     *
     * @param siteId
     */
    public void createIdleHoursBySiteId(Integer siteId, String chargeStrategyId) {
        if(siteId == null){
            throw new RMSException(ResultCode.FAILED.getCode(),"wcs.wcsException.idleHoursStrategy.siteNotExist");
        }
        IdleHoursStrategy idleHoursStrategy = this.getIdleHoursBySiteId(siteId, chargeStrategyId);
        if (idleHoursStrategy == null) {
            idleHoursStrategy = new IdleHoursStrategy();
            idleHoursStrategy.setSiteId(siteId);
            idleHoursStrategy.setUseIdleHours(false);
            idleHoursStrategy.setUseVehicleStandByPercent(false);
            IdleHoursStrategy result = idleHoursStrategyRepository.save(idleHoursStrategy);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            commonSiteMemory.saveIdleHoursStrategy(result);
        }
    }

    /**
     * 获取当前的充电策略类型
     *
     * @param siteId
     * @return
     */
    public ChargingStrategyType getChargingStrategyType(Integer siteId, String chargingStrategyId) {
        ChargingStrategyType chargingStrategyType = ChargingStrategyType.Normal;
        if(siteId == null || chargingStrategyId == null){
            return chargingStrategyType;
        }

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        IdleHoursStrategy idleHoursStrategy = commonSiteMemory.getIdleHoursStrategyMap().get(chargingStrategyId);
        boolean timeBetween = false;
        boolean vehicleStandby = false;
        if (idleHoursStrategy != null) {
            //判断是否使用时间段规则
            if (idleHoursStrategy.getUseIdleHours() != null && idleHoursStrategy.getUseIdleHours()) {
                List<IdleHoursQuantumDTO> idleHoursQuantumDTOS = idleHoursStrategy.getIdleHoursQuantumDTOS();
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
            if (idleHoursStrategy.getUseVehicleStandByPercent()!=null && idleHoursStrategy.getUseVehicleStandByPercent()) {
                //判断vehicle是否空闲
                Integer vehicleStandbyTime = this.getVehicleStandbyValue(siteId, idleHoursStrategy.getId());
                rmsLogService.debug(siteId,"小车空闲比例[{}]",vehicleStandbyTime);
                if (idleHoursStrategy.getVehicleStandbyMinute() != null) {
                    if (vehicleStandbyTime > idleHoursStrategy.getVehicleStandbyMinute()) {
                        vehicleStandby = true;
                    }
                }
            }

            //同时使用则两个条件都满足,其它则只需满足一个条件即可
            boolean allUse = (idleHoursStrategy.getUseIdleHours() != null && idleHoursStrategy.getUseIdleHours()) && (idleHoursStrategy.getUseVehicleStandByPercent() != null && idleHoursStrategy.getUseVehicleStandByPercent());
            if (allUse) {
                if (timeBetween && vehicleStandby) {
                    chargingStrategyType = ChargingStrategyType.IdleHours;
                }
            } else {
                if (timeBetween || vehicleStandby) {
                    chargingStrategyType = ChargingStrategyType.IdleHours;
                }
            }
//            log.info("当前时间符合:[{}],空闲符合:[{}]",timeBetween,vehicleStandby);
        }
        return chargingStrategyType;
    }

    /**
     * 保存小车空闲比例
     * 暂时不考虑分车型保存空闲车比例，后续会考虑
     * @param siteId
     * @param value
     */
    public void setVehicleStandbyPercent(Integer siteId, Integer value, String vehicleStandbyId) {
        if(siteId == null){
            throw new RMSException(ResultCode.FAILED.getCode(),"wcs.wcsException.idleHoursStrategy.siteNotExist");
        }
        VehicleStandbyPercent vehicleStandbyPercent = vehicleStandbyPercentRepository.findById(vehicleStandbyId).orElse(null);
        if (vehicleStandbyPercent==null){
            vehicleStandbyPercent = new VehicleStandbyPercent();
            vehicleStandbyPercent.setId(vehicleStandbyId);
            vehicleStandbyPercent.setSiteId(siteId);
            vehicleStandbyPercent.setVehicleStandbyMinute(value);
        }else {
            vehicleStandbyPercent.setVehicleStandbyMinute(value);
        }
        vehicleStandbyPercentRepository.save(vehicleStandbyPercent);

    }

    /**
     * 获取小车空闲比例
     *
     * @param siteId
     */
    public Integer getVehicleStandbyValue(Integer siteId, String idleStrategyId) {
        if(siteId == null){
            return 0;
        }
        VehicleStandbyPercent vehicleStandbyPercent = vehicleStandbyPercentRepository.findById(idleStrategyId).orElse(null);
        if (vehicleStandbyPercent == null) {
            return 0;
        } else {
            return vehicleStandbyPercent.getVehicleStandbyMinute();
        }
    }

    /**
     * 设置充电桩空闲的值增加
     *
     * @param siteId
     */
    public void setVehicleStandbyPercentAdd(Integer siteId, String vehicleStandbyId) {
        Integer value = this.getVehicleStandbyValue(siteId, vehicleStandbyId);
        if (value == null) {
            value = 1;
        } else {
            value = value + 1;
        }
        this.setVehicleStandbyPercent(siteId, value, vehicleStandbyId);
    }

    /**
     * 统计vehicle空闲占比
     * @param siteId
     */
    public void statisticsVehicleStandbyPercent(Integer siteId){
        //获取空闲和充电的小车数量
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleWorkStatusDTO> allVehicleWorkStatus = siteMemory.getAllVehicleWorkStatus();
        Integer IdleVehicleNumber = 0;
        if (!CollectionUtils.isEmpty(allVehicleWorkStatus)){
            for (VehicleWorkStatusDTO vehicleWorkStatusDTO : allVehicleWorkStatus){
                if (VehicleStatus.Idle.equals(vehicleWorkStatusDTO.getVehicleStatus()) || VehicleStatus.Charging.equals(vehicleWorkStatusDTO.getVehicleStatus())){
                    IdleVehicleNumber ++;
                }
            }
        }
        //获取当前site所有小车数量
        Collection<Vehicle> allVehicle = siteMemory.getVehicleMap().values();
        int currentSiteVehicleNum = allVehicle.stream().filter(vehicle -> siteId.equals(vehicle.getSiteId())).collect(Collectors.toList()).size();

//        Integer standbyAndChargerVehicleNum = vehicleService.getStandbyAndChargeVehicleNumber(siteId);
//        Integer vehicleNum = vehicleService.getVehicleNumberBySiteId(siteId);
        double percent;
        if (currentSiteVehicleNum == 0) {
            percent = 0D;
        }else {
            percent = (IdleVehicleNumber / Integer.valueOf(currentSiteVehicleNum).doubleValue()) * 100;
        }
        //分site记录空闲比
        this.statisticsVehicleStandbyPercent(siteId,percent);
        //rmsLogService.info(siteId,"latent统计vehicle空闲比,总数:[{}],空闲:[{}],百分比:[{}]",currentSiteVehicleNum,IdleVehicleNumber,percent);
    }

    /**
     * 统计vehicle空闲比
     */
    public void statisticsVehicleStandbyPercent(Integer siteId,Double percent) {
        //充电策略空闲车占比
        //获取所有闲时策略
        List<IdleHoursStrategy> allIdleHoursStrategy = idleHoursStrategyRepository.findAllBySiteId(siteId);
        for (IdleHoursStrategy idleHoursStrategy : allIdleHoursStrategy){
            Integer vehicleStandbyPercent = idleHoursStrategy.getVehicleStandbyPercent();
            if (vehicleStandbyPercent == null) {
                this.setVehicleStandbyPercent(siteId, 0, idleHoursStrategy.getId());
                //return;
            }else {
                //统计vehicle空闲比是否满足条件,不满足则将当前空闲的次数清空
                if (percent >= vehicleStandbyPercent) {
                    this.setVehicleStandbyPercentAdd(siteId, idleHoursStrategy.getId());
                } else {
                    this.setVehicleStandbyPercent(siteId, 0, idleHoursStrategy.getId());
                }
            }
        }
        //TODO 目前没有小车类型，后面改
        //清扫车空闲车占比
        /*if (VehicleType.LatentLifting.equals(vehicleType)){
            IdleHoursStrategy idleCleanHoursStrategy = this.getIdleHoursBySiteId(siteId, VehicleType.LatentLifting_Clean);
            if (idleCleanHoursStrategy != null){
                Integer cleanVehicleStandbyPercent = idleCleanHoursStrategy.getVehicleStandbyPercent();
                if (cleanVehicleStandbyPercent == null){
                    this.setVehicleStandbyPercent(siteId, 0,VehicleType.LatentLifting_Clean);
                }else {
                    //统计vehicle空闲比是否满足条件,不满足则将当前空闲的次数清空
                    if (percent >= cleanVehicleStandbyPercent) {
                        this.setVehicleStandbyPercentAdd(siteId,VehicleType.LatentLifting_Clean);
                    } else {
                        this.setVehicleStandbyPercent(siteId, 0,VehicleType.LatentLifting_Clean);
                    }
                }
            }
        }*/
    }


    /**
     * 保存闲时策略
     * @param siteId
     * @param idleHoursStrategy
     */
    public IdleHoursStrategy saveIdleHoursStrategy(Integer siteId,IdleHoursStrategy idleHoursStrategy) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        String chargeStrategyId = idleHoursStrategy.getChargeStrategyId();
        IdleHoursStrategy saveResult = idleHoursStrategyRepository.save(idleHoursStrategy);
        if (chargeStrategyId != null){
            ChargingStrategy chargingStrategy = siteMemory.getChargingStrategyById(chargeStrategyId);
            //ChargingStrategy chargingStrategy = chargingStrategyRepository.findById(chargeStrategyId).orElse(null);
            if (chargingStrategy != null){
                chargingStrategy.setIdleHoursStrategyId(saveResult.getId());
                chargingStrategyRepository.save(chargingStrategy);
                siteMemory.saveChargingStrategy(chargingStrategy);
            }
        }
        siteMemory.saveIdleHoursStrategy(saveResult);
        return saveResult;
    }

    /**
     * 根据siteId和充电策略Id查闲时策略
     * @param siteId
     * @param id
     * @return
     */
    public IdleHoursStrategy getIdleHoursStrategyById(Integer siteId,String id) {
        return idleHoursStrategyRepository.getBySiteIdAndId(siteId, id);
    }
}
