package com.dao.charger.service;

import com.dao.charger.dto.ChargeStrategyDTO;
import com.dao.charger.dto.ChargeStrategyIdleDTO;
import com.dao.charger.entity.ChargingStrategy;
import com.dao.charger.entity.ChargingStrategyType;
import com.dao.charger.entity.ChargingStrategyValue;
import com.dao.charger.entity.IdleHoursStrategy;
import com.dao.charger.repository.ChargingStrategyRepository;
import com.dao.charger.repository.IdleHoursStrategyRepository;
import com.dao.common.PropertyKey;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.entity.resource.ResourceGroup;
import com.dao.resource.entity.ResourceGroupBind;
import com.dao.resource.repository.ResourceGroupBindRepository;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.resource.service.ResourceGroupService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-07-25 15:21
 */
@Slf4j
@Service
public class ChargingStrategyService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ChargingStrategyRepository chargingStrategyRepository;

    @Autowired
    private IdleHoursStrategyService idleHoursStrategyService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private IdleHoursStrategyRepository idleHoursStrategyRepository;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private ResourceGroupBindRepository resourceGroupBindRepository;


    /**
     * 根据siteId创建充电参数
     * @param siteId
     * @return
     */
    public ChargingStrategy initStrategyBySiteId(Integer siteId) {
        if (siteId == null) {
            rmsLogService.debug(siteId, "site[{}]初始充电策略失败，siteId空",siteId);
            return null;
        }
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //创建一条global的充电策略
        //找数据库有没有global的策略，没有创建一条
        String id = Util.createId(siteId, "GLOBAL");
        ChargingStrategy chargingStrategy = chargingStrategyRepository.getById(id);
        if (chargingStrategy == null) {
            chargingStrategy = new ChargingStrategy();
            chargingStrategy.setName("DEFAULT");
            chargingStrategy.setDesc("DEFAULT");
            chargingStrategy.setCode("GLOBAL");
            chargingStrategy.setSiteId(siteId);
            chargingStrategy.setId(id);
            Map<ChargingStrategyType, ChargingStrategyValue> chargingStrategyValueMap = new HashMap<>();
            chargingStrategyValueMap.put(ChargingStrategyType.Normal, new ChargingStrategyValue());
            ChargingStrategyValue idleChargingStrategyValue = new ChargingStrategyValue();
            idleChargingStrategyValue.setVehicleChargingBatteryMinValue(70);
            idleChargingStrategyValue.setVehicleChargingVoltageMinValue(46.5f);
            idleChargingStrategyValue.setVehicleChargingBatteryMaxValue(85);
            idleChargingStrategyValue.setVehicleChargingVoltageMaxValue(53.5f);
            idleChargingStrategyValue.setVehicleChargingBatteryRunnableValue(50);
            chargingStrategyValueMap.put(ChargingStrategyType.IdleHours, idleChargingStrategyValue);
            chargingStrategy.setStrategyValue(chargingStrategyValueMap);
            siteMemory.saveChargingStrategy(chargingStrategy);
            chargingStrategyRepository.save(chargingStrategy);
            rmsLogService.debug(siteId, "site[{}]初始化一条默认充电策略",siteId);
            //保存充电策略到资源组
            ResourceGroup resourceGroup = new ResourceGroup();
            resourceGroup.setId(id);
            resourceGroup.setGroupName(chargingStrategy.getName());
            resourceGroup.setSiteId(siteId);
            resourceGroup.setGroupType(ParamType.CHARGE_STRATEGY.toString());
            resourceGroup.setCode(chargingStrategy.getCode());
            resourceGroup.setDesc(chargingStrategy.getDesc());
            resourceGroup.setCreatedByUser(UserThreadLocalManager.getUserName());
            //更新资源组内存
            resourceGroupService.saveOneResourceGroup(resourceGroup, chargingStrategy.getCode());
        }
        //恢复到内存
        List<ChargingStrategy> allChargingStrategys = chargingStrategyRepository.getAllBySiteId(siteId);
        if (!CollectionUtils.isEmpty(allChargingStrategys)){
            allChargingStrategys.forEach(siteMemory::saveChargingStrategy);
        }
        List<IdleHoursStrategy> idleHoursStrategies = idleHoursStrategyService.getIdleHoursBySiteId(siteId);
        if(!CollectionUtils.isEmpty(idleHoursStrategies)){
            idleHoursStrategies.forEach(siteMemory::saveIdleHoursStrategy);
        }
        return chargingStrategy;
    }

    /**
     * 根据siteId查询充电参数,同时会根据闲时充电策略选择参数类型
     *
     * @param siteId
     * @return
     */
//    public ChargingStrategy getChargingStrategyBysiteId(Integer siteId, String vehicleType, String adapterType) {
//        ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, vehicleType,adapterType);
//        return getChargingStrategyBysiteIdAndType(siteId, chargingStrategyType, vehicleType, adapterType);
//    }

    /**
     * 根据siteId和充电策略类型查询
     *
     * @param siteId
     * @return
     */
//    public ChargingStrategy getChargingStrategyBysiteIdAndType(Integer siteId, ChargingStrategyType chargingStrategyType) {
//        if (siteId == null) {
//            return null;
//        }
//        //String id = ChargingStrategy.createId(siteId, chargingStrategyType, vehicleType, adapterType);
//        List<ChargingStrategy> allChargingStrategy = chargingStrategyRepository.getAllBysiteIdAndChargingStrategyType(siteId, chargingStrategyType);
//        if (CollectionUtils.isEmpty(allChargingStrategy)){
//            return null;
//        }else {
//            List<ChargingStrategy> globalChargingStrategy = allChargingStrategy.stream().filter(chargingStrategy -> StringUtils.isEmpty(chargingStrategy.getAdapterType()) && StringUtils.isEmpty(chargingStrategy.getVehicleGroup())).collect(Collectors.toList());
//            if(CollectionUtils.isEmpty(globalChargingStrategy)){
//                return null;
//            }else {
//                return globalChargingStrategy.get(0);
//            }
//        }
//    }

    /**
     * 修改充电参数
     *
     * @param chargingStrategyDTO
     * @return
     */
//    public void updateChargingStrategy(ChargingStrategy chargingStrategyDTO) {
//        ChargingStrategy oldChargingStrategy = chargingStrategyRepository.findById(chargingStrategyDTO.getId()).orElse(null);
//        if (oldChargingStrategy == null) {
//            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.charger.paramNotExist");
//        }
//        if (chargingStrategyDTO.getSiteId() == null || chargingStrategyDTO.getChargingStrategyType() == null || chargingStrategyDTO.getVehicleType() == null) {
//            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.charger.paramNotExist");
//        }
//        ChargingStrategy chargingStrategy = ChargingStrategyDTOTranslateDO(chargingStrategyDTO, oldChargingStrategy);
//        chargingStrategy.setUpdatedByUser(UserThreadLocalManager.getUserName());
//        chargingStrategy.setUpdateTime(LocalDateTime.now());
//        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(oldChargingStrategy.getSiteId());
//        if (null != commonSiteMemory) {
//            //commonSiteMemory.saveChargingStrategy(chargingStrategy.getVehicleType(), chargingStrategy.getChargingStrategyType(), chargingStrategy);
//        }
//        chargingStrategyRepository.save(chargingStrategy);
//    }

    /**
     * 参数判空并设置值
     *
     * @param chargingStrategyDTO
     * @param chargingStrategyDO
     * @return
     */
//    public ChargingStrategy ChargingStrategyDTOTranslateDO(ChargingStrategy chargingStrategyDTO, ChargingStrategy chargingStrategyDO) {
//        if (StringUtils.isEmpty(chargingStrategyDTO.getId())) {
//            chargingStrategyDO.setId(chargingStrategyDTO.getId());
//        }
//        if (chargingStrategyDTO.getVehicleMinChargingTime() != null) {
//            chargingStrategyDO.setVehicleMinChargingTime(chargingStrategyDTO.getVehicleMinChargingTime());
//        }
//        if (chargingStrategyDTO.getVehicleChargingBatteryMaxValue() != null) {
//            chargingStrategyDO.setVehicleChargingBatteryMaxValue(chargingStrategyDTO.getVehicleChargingBatteryMaxValue());
//        }
//        if (chargingStrategyDTO.getVehicleChargingBatteryMinValue() != null) {
//            chargingStrategyDO.setVehicleChargingBatteryMinValue(chargingStrategyDTO.getVehicleChargingBatteryMinValue());
//        }
//        if (chargingStrategyDTO.getVehicleChargingBatteryRunnableValue() != null) {
//            chargingStrategyDO.setVehicleChargingBatteryRunnableValue(chargingStrategyDTO.getVehicleChargingBatteryRunnableValue());
//        }
//        if (chargingStrategyDTO.getVehicleChargingBatteryWarningValue() != null) {
//            chargingStrategyDO.setVehicleChargingBatteryWarningValue(chargingStrategyDTO.getVehicleChargingBatteryWarningValue());
//        }
//        if (chargingStrategyDTO.getVehicleChargingVoltageMaxValue() != null) {
//            chargingStrategyDO.setVehicleChargingVoltageMaxValue(chargingStrategyDTO.getVehicleChargingVoltageMaxValue());
//        }
//        if (chargingStrategyDTO.getVehicleChargingVoltageMinValue() != null) {
//            chargingStrategyDO.setVehicleChargingVoltageMinValue(chargingStrategyDTO.getVehicleChargingVoltageMinValue());
//        }
//        if (chargingStrategyDTO.getVehicleFullChargingBatteryMaxValue() != null) {
//            chargingStrategyDO.setVehicleFullChargingBatteryMaxValue(chargingStrategyDTO.getVehicleFullChargingBatteryMaxValue());
//        }
//        if (chargingStrategyDTO.getVehicleFullChargingDuration() != null) {
//            chargingStrategyDO.setVehicleFullChargingDuration(chargingStrategyDTO.getVehicleFullChargingDuration());
//        }
//        if (chargingStrategyDTO.getVehicleFullChargingVoltageMaxValue() != null) {
//            chargingStrategyDO.setVehicleFullChargingVoltageMaxValue(chargingStrategyDTO.getVehicleFullChargingVoltageMaxValue());
//        }
//        if (chargingStrategyDTO.getVehicleNormalChargingMaxTimes() != null) {
//            chargingStrategyDO.setVehicleNormalChargingMaxTimes(chargingStrategyDTO.getVehicleNormalChargingMaxTimes());
//        }
//        if (chargingStrategyDTO.getVehicleTaskAcceptableBatteryMinValue() != null) {
//            chargingStrategyDO.setVehicleTaskAcceptableBatteryMinValue(chargingStrategyDTO.getVehicleTaskAcceptableBatteryMinValue());
//        }
//        if (chargingStrategyDTO.getVehicleTaskAcceptableVoltageMinValue() != null) {
//            chargingStrategyDO.setVehicleTaskAcceptableVoltageMinValue(chargingStrategyDTO.getVehicleTaskAcceptableVoltageMinValue());
//        }
//        if (chargingStrategyDTO.getVehicleCancelChargerAndReceiveTaskBattery() != null) {
//            chargingStrategyDO.setVehicleCancelChargerAndReceiveTaskBattery(chargingStrategyDTO.getVehicleCancelChargerAndReceiveTaskBattery());
//        }
//        if (chargingStrategyDO.getId() == null) {
//            chargingStrategyDO.setId(ChargingStrategy.createId(chargingStrategyDTO.getSiteId(), chargingStrategyDTO.getChargingStrategyType(), chargingStrategyDTO.getVehicleType(), chargingStrategyDTO.getAdapterType()));
//        }
//        return chargingStrategyDO;
//    }

    /**
     * 看vehicle有没有绑定组，获取充电策略
     * @param vehicleUniqueId
     * @param siteId
     * @param vehicleType
     * @return
     */
    public List<ChargingStrategy> getChargingStrategysByVehicleUniqueId(String vehicleUniqueId, Integer siteId, String vehicleType) {
        //根据vehicleUniqueId看有没有分组
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<ResourceGroup> allCustomGroups = siteMemory.getAllResourceGroups();
        List<ResourceGroup> chargeStrategyGroup = null;
        List<ChargingStrategy> allChargingStrategy = new ArrayList<>();
        if (!CollectionUtils.isEmpty(allCustomGroups)){ //有绑定组 看看当前小车是不是绑定了组，绑定了有限按照组的充电策略，否则按照车类型充电
            List<ResourceGroup> filterResource = allCustomGroups.stream().filter(resourceGroup -> resourceGroup.getMembers() != null).collect(Collectors.toList());
            List<ResourceGroup> vehicleGroups = filterResource.stream().filter(customGroup -> customGroup.getMembers().contains(vehicleUniqueId)).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(vehicleGroups)){ //小车有绑定组
//                List<String> groupCodes = vehicleGroups.stream().map(ResourceGroup::getCode).collect(Collectors.toList());
                chargeStrategyGroup = siteMemory.getBindResourceGroups(ParamType.VEHICLE.toString(), vehicleUniqueId, ParamType.CHARGE_STRATEGY.toString());

            }
            if(CollectionUtils.isEmpty(chargeStrategyGroup)){ //空的说明小车组没有充电策略绑定 按照小车类型看有没有绑定策略
                //看小车类型有没有绑定充电策略
                chargeStrategyGroup = siteMemory.getBindResourceGroupsByCode(vehicleType, ParamType.CHARGE_STRATEGY.toString());

            }

            if (!CollectionUtils.isEmpty(chargeStrategyGroup)){
                List<String> chargeStrategyIds = chargeStrategyGroup.stream().map(ResourceGroup::getId).collect(Collectors.toList());
                allChargingStrategy = siteMemory.getChargingStrategyByIds(chargeStrategyIds);
            }

        }else { //没有自定义资源组，按照小车类型拿充电策略
            //TODO 待检查
            chargeStrategyGroup = siteMemory.getBindResourceGroupsByCode(vehicleType,  ParamType.CHARGE_STRATEGY.toString());
            if (!CollectionUtils.isEmpty(chargeStrategyGroup)){
                List<String> chargeStrategyIds = chargeStrategyGroup.stream().map(ResourceGroup::getId).collect(Collectors.toList());
                allChargingStrategy = siteMemory.getChargingStrategyByIds(chargeStrategyIds);
            }
        }
        if (CollectionUtils.isEmpty(allChargingStrategy)){
            String id = Util.createId(siteId, "GLOBAL");
            ChargingStrategy chargingStrategyById = siteMemory.getChargingStrategyById(id);
            if (chargingStrategyById == null){ //查不到充电策略，init一条默认策略
                ChargingStrategy chargingStrategy = this.initStrategyBySiteId(siteId);
                allChargingStrategy.add(chargingStrategy);
            }else{
                allChargingStrategy.add(chargingStrategyById);
            }
        }

        //按照优先级排序
        allChargingStrategy.sort(Comparator.comparing(ChargingStrategy::getPriority).reversed());
        return allChargingStrategy;
    }

    /**
     *检查充电策略
     */
    public void checkChargeStrategy(Integer siteId){
        //检查充电参数
        this.initStrategyBySiteId(siteId);

        //闲时充电策略初始化
        //idleHoursStrategyService.createIdleHoursBysiteId(siteId);
    }

    /**
     * 根据siteId获取所有的充电策略
     * @param siteId
     */
    public List<ChargeStrategyDTO> getAllChargingStrategy(Integer siteId) {
        List<ChargeStrategyDTO> chargeStrategyDTOS = new ArrayList<>();
        List<ChargingStrategy> allBysiteId = chargingStrategyRepository.getAllBySiteId(siteId);
        if (!CollectionUtils.isEmpty(allBysiteId)){
            ChargeStrategyDTO chargeStrategyDTO;
            for (ChargingStrategy chargingStrategy : allBysiteId){
                chargeStrategyDTO = new ChargeStrategyDTO();
                chargeStrategyDTO.setId(chargingStrategy.getId());
                chargeStrategyDTO.setName(chargingStrategy.getName());
                chargeStrategyDTO.setDesc(chargingStrategy.getDesc());
                chargeStrategyDTO.setCode(chargingStrategy.getCode());
                chargeStrategyDTO.setIsGlobal(chargingStrategy.getIsGlobal());
                chargeStrategyDTO.setCreatedByUser(chargingStrategy.getCreatedByUser());
                chargeStrategyDTO.setCreateTime(chargingStrategy.getCreateTime());
                chargeStrategyDTO.setUpdatedByUser(chargingStrategy.getUpdatedByUser());
                chargeStrategyDTO.setUpdateTime(chargingStrategy.getUpdateTime());
                List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.CHARGE_STRATEGY.toString(),chargingStrategy.getId(),siteId);
                chargeStrategyDTO.setResourceGroups(resourceGroups);
                chargeStrategyDTOS.add(chargeStrategyDTO);
            }
            List<ChargingStrategy> globalStrategy = allBysiteId.stream().filter(chargingStrategy -> chargingStrategy.getCode().equals("GLOBAL")).collect(Collectors.toList());
            if (CollectionUtils.isEmpty(globalStrategy)){
                ChargingStrategy chargingStrategy = new ChargingStrategy();
                chargingStrategy.setName("DEFAULT");
                chargingStrategy.setDesc("DEFAULT");
                chargingStrategy.setSiteId(siteId);
                chargingStrategy.setCode("GLOBAL");
                chargingStrategy.setId(Util.createId(siteId, "GLOBAL"));
                Map<ChargingStrategyType, ChargingStrategyValue> chargingStrategyValueMap = new HashMap<>();
                chargingStrategyValueMap.put(ChargingStrategyType.Normal, new ChargingStrategyValue());
                ChargingStrategyValue idleChargingStrategyValue = new ChargingStrategyValue();
                idleChargingStrategyValue.setVehicleChargingBatteryMinValue(70);
                idleChargingStrategyValue.setVehicleChargingVoltageMinValue(46.5f);
                idleChargingStrategyValue.setVehicleChargingBatteryMaxValue(85);
                idleChargingStrategyValue.setVehicleChargingVoltageMaxValue(53.5f);
                idleChargingStrategyValue.setVehicleChargingBatteryRunnableValue(50);
                chargingStrategyValueMap.put(ChargingStrategyType.IdleHours, idleChargingStrategyValue);
                chargingStrategy.setStrategyValue(chargingStrategyValueMap);
                chargingStrategyRepository.save(chargingStrategy);
                chargeStrategyDTO = new ChargeStrategyDTO();
                chargeStrategyDTO.setId(chargingStrategy.getId());
                chargeStrategyDTO.setName(chargingStrategy.getName());
                chargeStrategyDTO.setCode(chargingStrategy.getCode());
                chargeStrategyDTO.setDesc(chargingStrategy.getDesc());
                chargeStrategyDTO.setIsGlobal(chargingStrategy.getIsGlobal());
                chargeStrategyDTO.setCreatedByUser(chargingStrategy.getCreatedByUser());
                chargeStrategyDTO.setCreateTime(chargingStrategy.getCreateTime());
                chargeStrategyDTO.setUpdatedByUser(chargingStrategy.getUpdatedByUser());
                chargeStrategyDTO.setUpdateTime(chargingStrategy.getUpdateTime());
                chargeStrategyDTOS.add(chargeStrategyDTO);
            }
        }else {
            ChargingStrategy chargingStrategy = new ChargingStrategy();
            chargingStrategy.setName("DEFAULT");
            chargingStrategy.setDesc("DEFAULT");
            chargingStrategy.setSiteId(siteId);
            chargingStrategy.setCode("GLOBAL");
            chargingStrategy.setId(Util.createId(siteId, "GLOBAL"));
            Map<ChargingStrategyType, ChargingStrategyValue> chargingStrategyValueMap = new HashMap<>();
            chargingStrategyValueMap.put(ChargingStrategyType.Normal, new ChargingStrategyValue());
            ChargingStrategyValue idleChargingStrategyValue = new ChargingStrategyValue();
            idleChargingStrategyValue.setVehicleChargingBatteryMinValue(70);
            idleChargingStrategyValue.setVehicleChargingVoltageMinValue(46.5f);
            idleChargingStrategyValue.setVehicleChargingBatteryMaxValue(85);
            idleChargingStrategyValue.setVehicleChargingVoltageMaxValue(53.5f);
            idleChargingStrategyValue.setVehicleChargingBatteryRunnableValue(50);
            chargingStrategyValueMap.put(ChargingStrategyType.IdleHours, idleChargingStrategyValue);
            chargingStrategy.setStrategyValue(chargingStrategyValueMap);
            chargingStrategyRepository.save(chargingStrategy);
            ChargeStrategyDTO chargeStrategyDTO = new ChargeStrategyDTO();
            chargeStrategyDTO.setId(chargingStrategy.getId());
            chargeStrategyDTO.setName(chargingStrategy.getName());
            chargeStrategyDTO.setCode(chargingStrategy.getCode());
            chargeStrategyDTO.setDesc(chargingStrategy.getDesc());
            chargeStrategyDTO.setIsGlobal(chargingStrategy.getIsGlobal());
            chargeStrategyDTO.setCreatedByUser(chargingStrategy.getCreatedByUser());
            chargeStrategyDTO.setCreateTime(chargingStrategy.getCreateTime());
            chargeStrategyDTO.setUpdatedByUser(chargingStrategy.getUpdatedByUser());
            chargeStrategyDTO.setUpdateTime(chargingStrategy.getUpdateTime());
            chargeStrategyDTOS.add(chargeStrategyDTO);
        }
        return chargeStrategyDTOS;
    }

    /**
     * 根据充电策略Id获取充电策略
     * @param id
     */
    public ChargingStrategy getChargingStrategyById(String id, Integer siteId) {
        ChargingStrategy chargingStrategy = chargingStrategyRepository.getById(id);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //chargingStrategy = siteMemory.getChargingStrategyById(id);
        siteMemory.saveChargingStrategy(chargingStrategy);
        return chargingStrategy;
    }

    /**
     * 根据充电策略id查找充电策略和闲时策略
     * @param id
     * @param siteId
     * @return
     */
    public ChargeStrategyIdleDTO getChargingStrategyAndIdleById(String id, Integer siteId) {
        ChargingStrategy chargingStrategy = chargingStrategyRepository.getById(id);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //chargingStrategy = siteMemory.getChargingStrategyById(id);
        siteMemory.saveChargingStrategy(chargingStrategy);

        IdleHoursStrategy idleHoursStrategy = idleHoursStrategyRepository.getBySiteIdAndChargeStrategyId(siteId, id);
        ChargeStrategyIdleDTO chargeStrategyIdleDTO = new ChargeStrategyIdleDTO();
        chargeStrategyIdleDTO.setChargingStrategy(chargingStrategy);
        chargeStrategyIdleDTO.setIdleHoursStrategy(idleHoursStrategy);
        return chargeStrategyIdleDTO;
    }

    /**
     * 保存充电策略
     * @param siteId
     * @param chargeStrategyIdleDTO
     * @return
     */
    public ChargeStrategyIdleDTO saveChargeStrategy(Integer siteId, ChargeStrategyIdleDTO chargeStrategyIdleDTO) {
        ChargingStrategy chargingStrategy = chargeStrategyIdleDTO.getChargingStrategy();
        String chargingStrategyId = Util.createId(siteId, chargingStrategy.getCode());
        chargingStrategy.setId(chargingStrategyId);
        chargingStrategy.setSiteId(siteId);
        IdleHoursStrategy bysiteIdAndChargeStrategyId = idleHoursStrategyRepository.getBySiteIdAndChargeStrategyId(siteId, chargingStrategyId);
        if (bysiteIdAndChargeStrategyId == null){
            bysiteIdAndChargeStrategyId = new IdleHoursStrategy();
            bysiteIdAndChargeStrategyId.setSiteId(siteId);
            bysiteIdAndChargeStrategyId.setUseIdleHours(false);
            bysiteIdAndChargeStrategyId.setUseVehicleStandByPercent(false);
        }
        bysiteIdAndChargeStrategyId.setId(chargingStrategyId);
        bysiteIdAndChargeStrategyId.setChargeStrategyId(chargingStrategyId);
        chargingStrategy.setIdleHoursStrategyId(bysiteIdAndChargeStrategyId.getId());
        idleHoursStrategyRepository.save(bysiteIdAndChargeStrategyId);
        chargingStrategyRepository.save(chargingStrategy);

        //内存保存充电策略
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        siteMemory.saveChargingStrategy(chargingStrategy);
        siteMemory.saveIdleHoursStrategy(bysiteIdAndChargeStrategyId);
        //保存充电策略到资源组
        ResourceGroup resourceGroup = new ResourceGroup();
        resourceGroup.setId(chargingStrategyId);
        resourceGroup.setGroupName(chargingStrategy.getName());
        resourceGroup.setSiteId(siteId);
        resourceGroup.setGroupType(ParamType.CHARGE_STRATEGY.toString());
        resourceGroup.setCode(chargingStrategy.getCode());
        resourceGroup.setDesc(chargingStrategy.getDesc());
        resourceGroup.setCreatedByUser(UserThreadLocalManager.getUserName());
        //更新资源组内存
        resourceGroupService.saveOneResourceGroup(resourceGroup, chargingStrategy.getCode());

        IdleHoursStrategy idleHoursStrategy = chargeStrategyIdleDTO.getIdleHoursStrategy();
        idleHoursStrategy.setId(chargingStrategyId);
        idleHoursStrategy.setSiteId(siteId);
        idleHoursStrategy.setChargeStrategyId(chargingStrategyId);
        IdleHoursStrategy savedIdleHoursStrategy= idleHoursStrategyService.saveIdleHoursStrategy(siteId, idleHoursStrategy);
        ChargeStrategyIdleDTO chargeStrategyIdle = new ChargeStrategyIdleDTO();
        chargeStrategyIdle.setChargingStrategy(chargingStrategy);
        chargeStrategyIdle.setIdleHoursStrategy(savedIdleHoursStrategy);
        return chargeStrategyIdle;
    }

    /**
     * 删除充电策略
     * @param siteId
     * @param ids
     */
    public void deleteChargeStrategy(Integer siteId, List<String> ids) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (String id : ids){
            //删掉充电策略
            chargingStrategyRepository.deleteById(id);
            //把充电策略关联的闲时策略也删掉
            idleHoursStrategyRepository.deleteAllBySiteIdAndChargeStrategyId(siteId, id);
            String chargeStrategyCode = siteMemory.getChargingStrategyById(id).getCode();
            //更新内存
            siteMemory.deleteChargingStrategyById(id);
            //资源组内存删除
            siteMemory.deleteResourceGroupByCode(id);
            //删除db里绑定的资源组
            resourceGroupBindRepository.deleteBySiteIdAndResourceCode(siteId,chargeStrategyCode);
        }
        //资源组db删除
        List<ResourceGroup> allResourceGroup = resourceGroupRepository.findAllByIdIn(ids);
        if (!CollectionUtils.isEmpty(allResourceGroup) ){
            List<String> codes = allResourceGroup.stream().map(ResourceGroup::getCode).collect(Collectors.toList());
            resourceGroupService.batchDeleteResourceGroup(siteId, codes);
        }
        //更新内存的资源组绑定关系
        List<ResourceGroupBind> allBysiteId = resourceGroupBindRepository.findAllBySiteId(siteId);
        siteMemory.updateResourceBindMap(siteId, allBysiteId);
    }


    /**
     * 查数据库有没有global的充电策略
     * @param siteId
     * @return
     */
    private ChargingStrategy getGlobalChargingStrategy(Integer siteId){
        if (siteId == null){
            return null;
        }
        List<ChargingStrategy> allChargingStrategys = chargingStrategyRepository.getAllBySiteId(siteId);
        if (CollectionUtils.isEmpty(allChargingStrategys)){
            return null;
        }else {
            List<ChargingStrategy> globalChargingStrategy = allChargingStrategys.stream().filter(chargingStrategy -> chargingStrategy.getIsGlobal() == true).collect(Collectors.toList());
            if (CollectionUtils.isEmpty(globalChargingStrategy)){
                return null;
            }else {
                return globalChargingStrategy.get(0);
            }
        }
    }

    /**
     * 根据小车id获取充电策略
     * @param siteId
     * @param vehicle
     * @return
     */
    public ChargingStrategy getChargingStrategyByVehicle(Integer siteId, Vehicle vehicle, VehicleInfo vehicleInfo){
        if (vehicleInfo != null){
            List<ChargingStrategy> chargingStrategyList = this.getChargingStrategysByVehicleUniqueId(vehicleInfo.getId(), siteId, vehicleInfo.getVehicleType());
            for (ChargingStrategy chargingStrategy : chargingStrategyList){
                //判断用的什么策略
                ChargingStrategyType chargingStrategyType = idleHoursStrategyService.getChargingStrategyType(siteId, chargingStrategy.getId());
                chargingStrategy.setChargingStrategyType(chargingStrategyType);
                ChargingStrategyValue chargingStrategyValue = chargingStrategy.getStrategyValue().get(chargingStrategyType);
                Boolean isCanCharge = this.checkIsNeedCharge(vehicle, siteId, chargingStrategyValue.getVehicleChargingBatteryMinValue(), chargingStrategyValue.getVehicleChargingVoltageMinValue(), vehicleInfo);
                if (isCanCharge){
                    rmsLogService.debug(siteId, "site[{}]的小车[{}]需要充电，当前电量:[{}],电压:[{}],选用策略[{}]", siteId, vehicle.getVehicleCode(), vehicleInfo.getBattery(), vehicleInfo.getBatteryVoltage(),chargingStrategy.getName());
                    return chargingStrategy;
                }
            }
        }else{
            rmsLogService.debug(siteId, "小车[{}]的VehicleInfo为空，vehicle信息[{}]", vehicle.getVehicleCode(), Util.GSON.toJson(vehicleInfo));
        }
        return null;
    }

    /**
     * 判断是否需要充电
     * @param siteId
     * @param minBattery
     * @param minVoltage
     * @return
     */
    public Boolean checkIsNeedCharge(Vehicle vehicle, Integer siteId, Integer minBattery, Float minVoltage, VehicleInfo vehicleInfo){
        boolean agvDisable = (vehicle.getMaintain() != null && vehicle.getMaintain()) || (vehicle.getAutoCharge() != null && !vehicle.getAutoCharge());
        if (agvDisable) {
            rmsLogService.debug(siteId, "Vehicle[{}]在维护或处于非自动充电状态", vehicle.getVehicleCode());
            return false;
        }
        if(vehicleInfo != null && vehicleInfo.getBattery() != null && vehicleInfo.getBatteryVoltage() != null){
            if (vehicleInfo.getBatteryTemperature() != null && vehicleInfo.getBatteryTemperature() < PropertyKey.FORBID_CHARGER_BATTERY_TEMPERATURE) {
                if ((BigDecimal.valueOf(vehicleInfo.getBattery()).compareTo(new BigDecimal(minBattery)) <= 0 || BigDecimal.valueOf(vehicleInfo.getBatteryVoltage()).compareTo(BigDecimal.valueOf(minVoltage)) <= 0)) {
                    return true;
                }
            } else {
                rmsLogService.info(siteId, "AGV:[{}]当前电池温度:[{}]异常,禁止充电", vehicle.getVehicleCode(), vehicleInfo.getBatteryTemperature());
                return false;
            }
        }
        return false;
    }

}
