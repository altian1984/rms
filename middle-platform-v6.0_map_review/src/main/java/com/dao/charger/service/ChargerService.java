package com.dao.charger.service;

import com.dao.common.annotation.LazyInjectOnce;
import com.dao.util.*;
import com.google.gson.reflect.TypeToken;
import com.dao.alert.entity.AlertCenter;
import com.dao.alert.repository.AlertCenterRepository;
import com.dao.charger.adapter.ChargerAdapterTaskHandler;
import com.dao.charger.ChargerUpdateTypeEnum;
import com.dao.charger.dto.ChargerUpdateDTO;
import com.dao.charger.repository.ChargingRecordRepository;
import com.dao.charger.vo.ChargerVO;
import com.dao.common.ChargerStatusChangeConstant;
import com.dao.common.ChargerStatusEnum;
import com.dao.charger.repository.ChargerRepository;
import com.dao.common.RegisterStatusConstant;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockChargerValue;
import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.charger.ChargerAdapterLoginDTO;
import com.dao.dto.adapter.charger.ChargerDiscoveryDTO;
import com.dao.dto.adapter.charger.ChargerStatusChangeDTO;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.charger.Charger;
import com.dao.entity.action.ParamType;
import com.dao.entity.charger.ChargerAdapterType;
import com.dao.entity.charger.ChargingRecord;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.*;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.matrixMap.entity.logic.LogicMap;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.entity.resource.ResourceGroup;
import com.dao.resource.service.ResourceGroupService;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/06/19
 */
@Service
@Slf4j
public class ChargerService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ChargerRepository chargerRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private MessagePub messagePub;
    @Autowired
    private FormTemplateService formTemplateService;
    @Autowired
    private I18nService i18nService;
    @Autowired
    private ChargingRecordRepository chargingRecordRepository;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;

    @LazyInjectOnce
    private ResourceGroupService resourceGroupService;

    @Autowired
    private AlertCenterRepository alertCenterRepository;
    /**
     * 查询充电桩列表
     *
     * @param adapterType 适配器类型
     * @param filterType  过滤类型：All(全部),UNREGISTER(未注册),REGISTERED(已注册)
     * @return
     */
    public List<ChargerVO> getChargerList(Integer siteId, String adapterType, String filterType) {
        //查询地图充电桩
        Map<String, MapCharger> mapChargerMap = new HashMap<>();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (null != layout) {
            Map<String,LogicMap> logicAreaList = layout.getAreaList();
            if (!CollectionUtils.isEmpty(logicAreaList)) {
                for (LogicMap logicMap : logicAreaList.values()) {
                    if(!CollectionUtils.isEmpty(logicMap.getChargerMap())){
                        mapChargerMap.putAll(logicMap.getChargerMap());
                    }
                }
            }
        }
        List<ChargerVO> chargers;
        if (RegisterStatusConstant.REGISTERED.equals(filterType)) {
            //已注册
            chargers = GlobalMemory.chargerMap.values().stream()
                    .filter(item -> (StringUtils.isEmpty(adapterType) || adapterType.equals(item.getAdapterType()))
                            && Objects.equals(item.getSiteId(), siteId))
                    .map(item -> ChargerVO.transferPO2VO(item, mapChargerMap)).collect(Collectors.toList());
        } else if (RegisterStatusConstant.UNREGISTER.equals(filterType)) {
            //未注册
            chargers = GlobalMemory.chargerMap.values().stream()
                    .filter(item -> (StringUtils.isEmpty(adapterType) || adapterType.equals(item.getAdapterType()))
                            && null == item.getSiteId())
                    .map(item -> ChargerVO.transferPO2VO(item, mapChargerMap)).collect(Collectors.toList());
        } else if (RegisterStatusConstant.ALL.equals(filterType)) {
            chargers = GlobalMemory.chargerMap.values().stream()
                    .filter(item -> (StringUtils.isEmpty(adapterType) || adapterType.equals(item.getAdapterType()))
                            && (null == item.getSiteId() || Objects.equals(item.getSiteId(), siteId)))
                    .map(item -> ChargerVO.transferPO2VO(item, mapChargerMap)).collect(Collectors.toList());
        } else {
            throw new RMSException(ResultCode.FAILED.getCode(), "filterType[{}] Not Exist", filterType);
        }
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (ChargerVO chargerVO : chargers) {
            if (StringUtils.isEmpty(chargerVO.getMapChargerCode())) {
                continue;
            }
            LockChargerValue lockChargerValue = siteMemory.getChargerLockMap().get(chargerVO.getMapChargerCode());
            if (lockChargerValue != null) {
                chargerVO.setVehicleCode(lockChargerValue.getVehicleCode());
            }
            //充电次数(每个充电任务中，实际有充电电流，则认为实际充电1次)
            List<ChargingRecord> chargingRecords = chargingRecordRepository
                    .findAllByChargerIdAndCreateTimeAfter(chargerVO.getChargerId(), chargerVO.getAddTime());
            long chargingRecordCount = chargingRecords.stream().filter(item -> item.getActualChargingTime() != null || item.getActualChargingEndTime() != null).count();
            chargerVO.setChargingRecordCount(chargingRecordCount);
            //故障次数
            List<AlertCenter> alertCenters = alertCenterRepository
                    .findAllByChargerIdAndCreateTimeAfter(chargerVO.getChargerId(), chargerVO.getAddTime());
            long errorCount = alertCenters.stream().filter(item -> {
                long count = item.getAlertDetailMap().values().stream().filter(s -> {
                    Set<String> keySet = s.getAlertItemMap().keySet();
                    for (String key : keySet) {
                        if (key.startsWith(ChargerStatusChangeConstant.OFFLINE_CODE) || key.startsWith("retryCharge")) {
                            return false;
                        }
                    }
                    return true;
                }).count();
                return count > 0;
            }).count();
            chargerVO.setErrorCount(errorCount);
            //对接失败后重试的次数
            long retryChargeCount = alertCenters.stream().filter(item -> {
                long count = item.getAlertDetailMap().values().stream().filter(s -> {
                    Set<String> keySet = s.getAlertItemMap().keySet();
                    for (String key : keySet) {
                        if (key.startsWith("retryCharge")) {
                            return true;
                        }
                    }
                    return false;
                }).count();
                return count > 0;
            }).count();
            chargerVO.setRetryCount(retryChargeCount);
            List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.CHARGER.toString(),chargerVO.getMapChargerCode(),siteId);
            List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
            chargerVO.setGroupNames(groupNames);
        }
        return chargers;
    }

    /**
     * 根据地图充电桩code查询充电桩
     *
     * @param mapChargerCode
     * @return
     */
    public ChargerVO getCharger(Integer siteId, String mapChargerCode) {
        List<Charger> chargers = GlobalMemory.chargerMap.values().stream()
                .filter(item -> Objects.equals(item.getSiteId(), siteId)
                        && Objects.equals(item.getMapChargerCode(), mapChargerCode)).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(chargers)) {
            return null;
        }
        //查询地图充电桩
        Map<String, MapCharger> mapChargerMap = new HashMap<>();
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        if (null != layout) {
            Map<String,LogicMap> logicAreaList = layout.getAreaList();
            if (!CollectionUtils.isEmpty(logicAreaList)) {
                for (LogicMap logicMap : logicAreaList.values()) {
                    if (!CollectionUtils.isEmpty(logicMap.getChargerMap())) {
                        mapChargerMap.putAll(logicMap.getChargerMap());
                    }
                }
            }
        }
        ChargerVO chargerVO = ChargerVO.transferPO2VO(chargers.get(0), mapChargerMap);
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        LockChargerValue lockChargerValue = siteMemory.getChargerLockMap().get(mapChargerCode);
        if (lockChargerValue != null) {
            chargerVO.setVehicleCode(lockChargerValue.getVehicleCode());
        }
        return chargerVO;
    }

    /**
     * 充电桩批量修改（注册/注销/启用/禁用/清除故障/解除占用）
     *
     * @param chargerUpdateDTO
     * @return
     */
    public ResponseEntity<ResultDTO> updateCharger(Integer siteId, ChargerUpdateDTO chargerUpdateDTO) {
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("-1");

        String updateType = chargerUpdateDTO.getUpdateType();

        if (updateType.equals(ChargerUpdateTypeEnum.REGISTER.getName())) {
            //注册
            AssertUtils.checkMandatoryFailed(chargerUpdateDTO.getMapChargerCode(), "mapChargerCode");
            //一次只能注册一个，不能批量注册
            if (chargerUpdateDTO.getIds().size() != 1) {
                throw new RMSException(null, "ChargerId should contain only one:{}", Util.GSON.toJson(chargerUpdateDTO));
            }
            String id = chargerUpdateDTO.getIds().get(0);
            Charger charger = GlobalMemory.chargerMap.get(id);
            if (charger == null) {
                rmsLogService.error(siteId, "updateCharger[{}]:Charger[id={}] not exist", updateType, id);
                throw new RMSException(null, "Charger[id={}] not exist", id);
            }
            if (charger.getSiteId() != null) {
                rmsLogService.error(siteId, "updateCharger[{}]:Charger[id={}] already registered", updateType, id);
                throw new RMSException(null, "Charger[id={}] already registered", id);
            }
            charger.setDisabled(false);
            charger.setRegister(true);
            charger.setSiteId(siteId);
            charger.setUpdateTime(LocalDateTime.now());
            charger.setMapChargerCode(chargerUpdateDTO.getMapChargerCode());
            chargerRepository.save(charger);

            //推送到前端通知绑定
            sendChargerBound(siteId, charger);
        } else if (updateType.equals(ChargerUpdateTypeEnum.LOGOUT.getName())) {
            for (String id : chargerUpdateDTO.getIds()) {
                Charger charger = GlobalMemory.chargerMap.get(id);
                if (charger == null) {
                    rmsLogService.error(siteId, "updateCharger[{}]:Charger[id={}] not exist", updateType, id);
                    continue;
                }
                //注销
                charger.setRegister(false);
                charger.setSiteId(null);
                charger.setMapChargerCode(null);
                //db删除
                chargerRepository.deleteById(id);
                //推送充电桩状态变化消息到前端
                sendChargerChange(siteId, ChargerStatusEnum.UNBOUND, charger);
            }
        } else if (updateType.equals(ChargerUpdateTypeEnum.ENABLE.getName())) {
            //启用
            for (String id : chargerUpdateDTO.getIds()) {
                Charger charger = getCharger(siteId, updateType, id);
                if (charger != null) {
                    charger.setDisabled(false);
                    charger.setUpdateTime(LocalDateTime.now());
                    chargerRepository.save(charger);
                    //推送充电桩状态变化消息到前端
                    sendChargerChange(siteId, ChargerStatusEnum.ENABLE, charger);
                }
            }
        } else if (updateType.equals(ChargerUpdateTypeEnum.DISABLE.getName())) {
            //禁用
            for (String id : chargerUpdateDTO.getIds()) {
                Charger charger = getCharger(siteId, updateType, id);
                if (charger != null) {
                    charger.setDisabled(true);
                    charger.setUpdateTime(LocalDateTime.now());
                    chargerRepository.save(charger);
                    //推送充电桩状态变化消息到前端
                    sendChargerChange(siteId, ChargerStatusEnum.DISABLE, charger);
                }
            }
        } else if (updateType.equals(ChargerUpdateTypeEnum.CLEAR_ERROR.getName())) {
            //清除故障
            for (String id : chargerUpdateDTO.getIds()) {
                sendClearError(siteId, id);
            }
        } else if (updateType.equals(ChargerUpdateTypeEnum.RELEASE_OCCUPATION.getName())) {
            //解除占用
            for (String id : chargerUpdateDTO.getIds()) {
                Charger charger = getCharger(siteId, updateType, id);
                if (charger == null) {
                    continue;
                }
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(charger.getSiteId());

                //解锁充电桩
                Boolean unlockResult = commonSiteMemory.unlockCharger(charger.getMapChargerCode());
                rmsLogService.info(siteId, "解锁充电桩:{},[{}]", charger.getMapChargerCode(),unlockResult);
                if (unlockResult) {
                    charger.setChargerStatus(ChargerStatusEnum.AVAILABLE);
                }
            }
        }
        resultDTO.setCode("0");
        return new ResponseEntity<>(resultDTO, HttpStatus.OK);
    }

    /**
     * 发送充电桩状态变化消息到前端
     *
     * @param siteId
     * @param chargerStatus
     * @param charger
     */
    private void sendChargerChange(Integer siteId, ChargerStatusEnum chargerStatus, Charger charger) {
        try {
            messagePub.sendChargerChange(siteId, charger.getMapChargerCode(), chargerStatus.getIndex(),
                    charger.getMergeStatus().getIndex());
        } catch (Exception e) {
            e.printStackTrace();
            rmsLogService.error(siteId, Util.GSON.toJson(e));
        }
    }

    /**
     * 发送充电桩绑定的消息
     *
     * @param siteId
     * @param charger
     */
    private void sendChargerBound(Integer siteId, Charger charger) {
        try {
            messagePub.sendChargerBound(siteId, charger.getMapChargerCode(), ChargerStatusEnum.BOUND.getIndex(),
                    charger.getChargerId(), charger.getId(), charger.getChargerStatus().getIndex());
        } catch (Exception e) {
            e.printStackTrace();
            rmsLogService.error(siteId, Util.GSON.toJson(e));
        }
    }

    /**
     * 获取充电桩信息
     *
     * @param siteId
     * @param updateType
     * @param id
     * @return
     */
    private Charger getCharger(Integer siteId, String updateType, String id) {
        Charger charger = GlobalMemory.chargerMap.get(id);
        if (charger == null) {
            rmsLogService.error(siteId, "updateCharger[{}]:Charger[id={}] not exist", updateType, id);
            return null;
        }
        if (charger.getSiteId() == null) {
            rmsLogService.error(siteId, "updateCharger[{}]:Charger[id={}] unregistered", updateType, id);
            return null;
        }
        return charger;
    }

    /**
     * 清除故障
     *
     * @param siteId
     * @param id
     */
    private void sendClearError(Integer siteId, String id) {
        Charger charger = GlobalMemory.chargerMap.get(id);
        if (charger == null) {
            rmsLogService.error(siteId, "Clear Error:Charger[id={}] not exist", id);
            return;
        }
        ChargerAdapterTaskHandler chargerAdapterTaskHandler
                = (ChargerAdapterTaskHandler) SpringUtil.getBean(Constant.ADAPTER_HANDLER + charger.getAdapterType());
        if (null == chargerAdapterTaskHandler) {
            return;
        }
        ChargerStatusChangeDTO statusChange = new ChargerStatusChangeDTO();
        statusChange.setStatusChange(ChargerStatusChangeConstant.CLEAR_ERROR);
        statusChange.setChargerId(charger.getChargerId());
        statusChange.setType(charger.getType().toString());
        chargerAdapterTaskHandler.handleChargerStatusChange(statusChange);
    }

    /**
     * 根据小车适配器类型和小车类型过滤匹配的地图充电桩
     *
     * @param vehicleModel
     * @param vehicleType
     * @param layout
     * @return
     */
    private Set<MapCharger> getMapChargersByVehicleModelAndVehicleType(String vehicleModel, String vehicleType,
                                                                             Layout layout) {
        List<MapCharger> mapChargerList = MatrixMapUtil.getAllChargerList(layout);
        if (CollectionUtils.isEmpty(mapChargerList)) {
            return null;
        }
        Set<MapCharger> matchedMapChargerSet = new HashSet<>();
        for (MapCharger mapCharger : mapChargerList) {
            if (CollectionUtils.isEmpty(mapCharger.getChargingCells())) {
                continue;
            }
            for (ChargerCell chargingCell : mapCharger.getChargingCells()) {
                if (CollectionUtils.isEmpty(chargingCell.getSupportTypes())) {
                    continue;
                }
                for (SupportType supportType : chargingCell.getSupportTypes()) {
                    if ((CollectionUtils.isEmpty(supportType.getVehicleModels()) || supportType.getVehicleModels().contains(vehicleModel))
                            && Objects.equals(supportType.getVehicleType(), vehicleType)) {
                        matchedMapChargerSet.add(mapCharger);
                    }
                }
            }
        }
        return matchedMapChargerSet;
    }

    /**
     * 充电桩适配器类型列表
     *
     * @return
     */
    public List<ChargerAdapterLoginDTO> getChargerAdapterTypeList() {
        ArrayList<ChargerAdapterLoginDTO> chargerAdapterLoginDTOS = new ArrayList<>(GlobalMemory.chargerAdapterLoginDTOMap.values());
        String json = Util.GSON.toJson(chargerAdapterLoginDTOS);
        ArrayList<ChargerAdapterLoginDTO> chargerAdapterCopies = Util.GSON.fromJson(json, new TypeToken<ArrayList<ChargerAdapterLoginDTO>>() {
        }.getType());
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        for (ChargerAdapterLoginDTO chargerAdapterCopy : chargerAdapterCopies) {
            String chargerAdapterName = i18nService.getValueFromI18nByLanguage(chargerAdapterCopy.getKey(), userLanguage);
            chargerAdapterCopy.setName(chargerAdapterName);
            List<ChargerAdapterType> chargerAdapterTypes = chargerAdapterCopy.getChargerAdapterTypes();
            for (ChargerAdapterType chargerAdapterType : chargerAdapterTypes) {
                String chargerAdapterTypeName = i18nService.getValueFromI18nByLanguage(chargerAdapterType.getKey(), userLanguage);
                chargerAdapterType.setName(chargerAdapterTypeName);
                Map<String, String> discoveryParameterMap = chargerAdapterType.getDiscoveryParameterMap();
                if (discoveryParameterMap != null && discoveryParameterMap.size() > 0) {
                    for (String key : discoveryParameterMap.keySet()) {
                        String translationName = i18nService.getValueFromI18nByLanguage(discoveryParameterMap.get(key), userLanguage);
                        discoveryParameterMap.put(key,translationName);
                    }
                }
            }
        }
        return chargerAdapterCopies;
    }

    /**
     * 添加发现
     *
     * @param chargerDiscovery
     */
    public ResultDTO addDiscovery(ChargerDiscoveryDTO chargerDiscovery) {
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("-1");
        ChargerAdapterTaskHandler chargerAdapterTaskHandler
                = (ChargerAdapterTaskHandler) SpringUtil.getBean(Constant.ADAPTER_HANDLER + chargerDiscovery.getAdapterCode());
        if (chargerAdapterTaskHandler == null) {
            return resultDTO;
        }
        return chargerAdapterTaskHandler.handleChargerAddDiscovery(chargerDiscovery);
    }

    /**
     * 地图充电桩列表接口
     *
     * @param siteId
     */
    public List<MapCharger> getMapChargerList(Integer siteId) {
        Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
        return MatrixMapUtil.getAllChargerList(layout);
    }

    /**
     * 更新充电桩状态
     *
     * @param mapChargerCode
     * @param chargerStatus
     */
    public void updateChargerStatus(String mapChargerCode, ChargerStatusEnum chargerStatus) {
        if (chargerStatus == null || StringUtils.isEmpty(mapChargerCode)) {
            return;
        }
        List<Charger> chargers = GlobalMemory.chargerMap.values().stream()
                .filter(item -> mapChargerCode.equals(item.getMapChargerCode())).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(chargers)) {
            return;
        }
        Charger charger = chargers.get(0);
        if (!Objects.equals(charger.getChargerStatus(),chargerStatus) && charger.getSiteId() != null) {
            //如果新状态是可用，而旧状态不是已绑定，不需要更新充电桩状态，等待充电桩自行上报
            if(ChargerStatusEnum.AVAILABLE.equals(chargerStatus) && !ChargerStatusEnum.ASSIGNED.equals(charger.getChargerStatus())) {
                return;
            }
            //推送状态变化到前端
            charger.setChargerStatus(chargerStatus);
            messagePub.sendChargerChange(charger.getSiteId(), charger.getMapChargerCode(), null, charger.getMergeStatus().getIndex());
        }
    }
}
