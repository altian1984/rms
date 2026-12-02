package com.dao.device;

import com.dao.certificate.dto.LimitValidationDTO;
import com.dao.certificate.service.SystemInfoService;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.exception.SsoException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.device.*;
import com.dao.entity.device.action.DeviceAction;
import com.dao.entity.device.action.DeviceActionFinishCondition;
import com.dao.device.action.DeviceActionRepository;
import com.dao.device.adapter.AbstractDeviceAdapter;
import com.dao.device.adapter.DeviceAdapterDispatcher;
import com.dao.device.dto.*;
import com.dao.device.entity.DeviceEntityRepository;
import com.dao.device.type.*;
import com.dao.entity.device.action.DeviceActionOperateFlow;
import com.dao.entity.device.connect.*;
import com.dao.entity.resource.ResourceGroup;
import com.dao.memory.GlobalMemory;
import com.dao.resource.service.ResourceGroupService;
import com.dao.sso.constant.StatusConstant;
import com.dao.translate.I18nService;
import com.dao.util.PasswordUtil;
import com.dao.util.Util;
import com.dao.webhook.service.WebHookPushService;
import com.dao.webhook.service.WebHookService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static com.dao.util.PasswordUtil.makeRandomStr;

@Service
@Slf4j
@DependsOn(value = {"RMSLogService", "STOMPoverWebsocket"})
public class DeviceService {

    private RMSLogService rmsLogService;

    @Autowired
    void init(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    ApplicationContext context;

    @Autowired
    private DeviceEntityRepository deviceEntityRepository;

    @Autowired
    private DeviceConnectionInfoRepository deviceConnectionInfoRepository;

    @Autowired
    private DeviceAdapterDispatcher deviceAdapterDispatcher;

    @Autowired
    private DeviceActionRepository deviceActionRepository;

    @Autowired
    private DeviceCategoryRepository deviceCategoryRepository;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private WebHookPushService webHookPushService;

    @Autowired
    private SystemInfoService systemInfoService;


    //TODO 启动的时候，或者服务器变主的时候，要重新加载 DeviceEntity 缓存

    /**
     * 查找所有设备 （注册和未注册的） 前端自己用是否注册的flag来判断逻辑
     */
    public List<DeviceEntity> findAllDevices(Integer siteId) {
        List<DeviceEntity> result = new ArrayList<>(GlobalMemory.deviceMap.values());
        List<DeviceEntity> resultDevice = new ArrayList<>();
        if (!CollectionUtils.isEmpty(result)) {
            result = result.stream().filter(item -> siteId.equals(item.getSiteId())).collect(Collectors.toList());
            for (DeviceEntity deviceEntity : result) {
                if (siteId.equals(deviceEntity.getSiteId())) {
                    List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.DEVICE.toString(), deviceEntity.getId(), siteId);
                    List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                    deviceEntity.setGroupNames(groupNames);
                    resultDevice.add(deviceEntity);
                }
            }
            resultDevice.sort(Comparator.comparing(DeviceEntity::getDeviceCode));
        }
        return resultDevice;
    }

    /**
     * 查找所有设备 （注册和未注册的） 前端自己用是否注册的flag来判断逻辑
     */
    public List<PLCConnectionInfo> getAllPLCInfo(Integer siteId) {
        List<PLCConnectionInfo> result = new ArrayList<>(GlobalMemory.connectionMap.values());
//        result.addAll(GlobalMemory.unRegisterConnectionMap.values());
        if (!CollectionUtils.isEmpty(result)) {
            result = result.stream().filter(x -> siteId.equals(x.getSiteId())).collect(Collectors.toList());
            result.forEach(item -> {
                List<PLCAddress> operableAddress = item.getOperableAddress();
                if (!CollectionUtils.isEmpty(operableAddress)) {
                    List<PLCAddress> currentAddress = new ArrayList<>();
                    operableAddress.forEach(x -> {
                        PLCAddress plcAddress = new PLCAddress();
                        plcAddress.setAddress(x.getAddress());
                        plcAddress.setSlaveId(x.getSlaveId());
                        plcAddress.setType(x.getType());
                        plcAddress.setCurrentValue(x.getCurrentValue());
                        plcAddress.setAddressName(x.getAddressName());
                        currentAddress.add(plcAddress);
                    });
                    item.setCurrentAddress(currentAddress);
                }
            });
        }
        return result;
    }

    /**
     * 查找所有设备 （注册和未注册的） 前端自己用是否注册的flag来判断逻辑
     */
    public PLCConnectionInfo getPLCInfoByPlcId(String plcId) {
        PLCConnectionInfo result = GlobalMemory.getPLCConnectionInfoById(plcId);
        if (result != null) {
            List<PLCAddress> operableAddress = result.getOperableAddress();
            if (!CollectionUtils.isEmpty(operableAddress)) {
                List<PLCAddress> currentAddress = new ArrayList<>();
                operableAddress.forEach(x -> {
                    PLCAddress plcAddress = new PLCAddress();
                    plcAddress.setAddress(x.getAddress());
                    plcAddress.setSlaveId(x.getSlaveId());
                    plcAddress.setType(x.getType());
                    plcAddress.setCurrentValue(x.getCurrentValue());
                    plcAddress.setDbNumber(x.getDbNumber());
                    plcAddress.setAddressName(x.getAddressName());
                    plcAddress.setIntValues(x.getIntValues());
                    plcAddress.setIdentifier(x.getIdentifier());
                    plcAddress.setNameSpaceIndex(x.getNameSpaceIndex());
                    currentAddress.add(plcAddress);
                });
                result.setCurrentAddress(currentAddress);
            }
        }
        return result;
    }


    /**
     * 查找所有设备 （注册和未注册的） 前端自己用是否注册的flag来判断逻辑
     */
    public List<PLCConnectionInfo> getPLCInfos(List<String> plcIds, List<Integer> address) {
        List<PLCConnectionInfo> result = new ArrayList<>(GlobalMemory.connectionMap.values());
        //读取当前的值
        if (!CollectionUtils.isEmpty(result)) {
            if (!CollectionUtils.isEmpty(plcIds)) {
                result = result.stream().filter(x -> plcIds.contains(x.getId())).collect(Collectors.toList());
            }
            result.forEach(item -> {
                if (!CollectionUtils.isEmpty(item.getOperableAddress())) {
                    List<PLCAddress> plcAddresses = item.getOperableAddress();
                    if (!CollectionUtils.isEmpty(address)) {
                        plcAddresses = plcAddresses.stream().filter(x -> address.contains(x.getAddress())).collect(Collectors.toList());
                    }
                    if (!CollectionUtils.isEmpty(plcAddresses)) {
                        item.setCurrentAddress(plcAddresses);
                    } else {
                        item.setCurrentAddress(new ArrayList<>());
                    }
                }
            });
        }
        return result;
    }

    /**
     * 查找所有设备 （注册和未注册的） 前端自己用是否注册的flag来判断逻辑
     */
    public Short getSinglePLCInfo(String plcId, Integer address) {
        if (StringUtils.isEmpty(plcId) || address == null) return null;
        PLCConnectionInfo plcConnectionInfo = GlobalMemory.connectionMap.values().stream().filter(x -> plcId.equals(x.getId())).findFirst().orElse(null);
        if (plcConnectionInfo == null) return null;
        //读取当前的值
        Short currentValue = null;
        PLCAddress plcAddress = plcConnectionInfo.getOperableAddress().stream().filter(item -> address.equals(item.getAddress())).findFirst().orElse(null);
        if (plcAddress != null && plcAddress.getCurrentValue() != null) {
            currentValue = plcAddress.getCurrentValue().shortValue();
        }
        return currentValue;
    }

    public void updatePLCAddressValue(PLCAddressUpdateDTO plcAddressUpdateDTO) throws Exception {
        String plcId = plcAddressUpdateDTO.getPlcId();
        Integer address = plcAddressUpdateDTO.getAddress();
        Integer value = plcAddressUpdateDTO.getValue();
        String identifier = plcAddressUpdateDTO.getIdentifier();
        deviceAdapterDispatcher.readWriteDispatcher(plcId, address, value, identifier, PLCAddressOperateType.WRITE);
    }


    public void addPLCToScanList(PlcScanInfo plcScanInfo) {
        ConnectionType connectionType = plcScanInfo.getConnectionType();
        String adapterCode = GlobalMemory.getAdapterCodeByConnectType(connectionType);
        AbstractDeviceAdapter deviceAdapter = deviceAdapterDispatcher.getDeviceAdapterByCode(adapterCode);
        Boolean bool = deviceAdapter.judgeExist(plcScanInfo.getParams());
        if (bool) {
            throw new RMSException(ResultCode.FAILED.getCode(), "plc已存在!");
        }
        PLCConnectionInfo plcConnectionInfo = deviceAdapter.scanAndConnection(plcScanInfo);
        plcConnectionInfo.setSiteId(plcScanInfo.getSiteId());
        savePLC(plcConnectionInfo);
    }

    /**
     * 注册plc
     */
    public void savePLC(PLCConnectionInfo plcConnectionInfo) {
        if (plcConnectionInfo == null) return;
        String id = plcConnectionInfo.getId();
        plcConnectionInfo.setHasRegistered(true);
        List<PLCAddress> operableAddress = plcConnectionInfo.getOperableAddress();
        if (!CollectionUtils.isEmpty(operableAddress)) {
            operableAddress.sort(Comparator.comparing(PLCAddress::getAddress));
            plcConnectionInfo.setSortAddressList(groupConsecutiveElements(operableAddress));
        }
        plcConnectionInfo.setUpdateTime(LocalDateTime.now());
        if (id != null) {
            plcConnectionInfo.setUpdateFlag(true);
            deviceConnectionInfoRepository.save(plcConnectionInfo);
        } else {
            id = deviceConnectionInfoRepository.save(plcConnectionInfo).getId();
        }
        if (id != null) {
            GlobalMemory.addConnectInfo(id, plcConnectionInfo);
        }
    }

    /**
     * 注册plc
     */
    public void updatePLC(PLCConnectionInfo plcConnectionInfo) {
        if (plcConnectionInfo == null || plcConnectionInfo.getId() == null) return;
        ConnectionType connectionType = plcConnectionInfo.getConnectionType();
        String adapterCode = GlobalMemory.getAdapterCodeByConnectType(connectionType);
        AbstractDeviceAdapter deviceAdapter = deviceAdapterDispatcher.getDeviceAdapterByCode(adapterCode);
        plcConnectionInfo = deviceAdapter.updateConnectInfo(plcConnectionInfo);
        List<PLCAddress> operableAddress = plcConnectionInfo.getOperableAddress();
        if (!CollectionUtils.isEmpty(operableAddress)) {
            operableAddress.sort(Comparator.comparing(PLCAddress::getAddress));
            plcConnectionInfo.setSortAddressList(groupConsecutiveElements(operableAddress));
        }

        plcConnectionInfo.setUpdateFlag(true);
        deviceConnectionInfoRepository.save(plcConnectionInfo);
        GlobalMemory.addConnectInfo(plcConnectionInfo.getId(), plcConnectionInfo);
    }

    public static List<List<PLCAddress>> groupConsecutiveElements(List<PLCAddress> arr) {
        List<List<PLCAddress>> groupedArrays = new ArrayList<>();
        if (arr == null || arr.size() == 0) {
            return groupedArrays;
        }
        List<PLCAddress> temp = new ArrayList<>();
        temp.add(arr.get(0));
        for (int i = 1; i < arr.size(); i++) {
            if (arr.get(i).getAddress() == arr.get(i - 1).getAddress() + 1) {
                temp.add(arr.get(i));
            } else {
                List<PLCAddress> list = new ArrayList<>(temp);
                groupedArrays.add(list);
                temp.clear();
                temp.add(arr.get(i));
            }
        }
        List<PLCAddress> lastList = new ArrayList<>(temp);
        groupedArrays.add(lastList);
        return groupedArrays;
    }

    /**
     * 注销 device
     */
    public void unRegisterPLC(List<String> plcIds) {

        if (CollectionUtils.isEmpty(plcIds)) return;
        boolean execute = true;
        for (String plcId : plcIds) {
            PLCConnectionInfo info = GlobalMemory.getPLCConnectionInfoById(plcId);
            if (info != null) {
                //判断是否有绑定这个连接的设备 有的话不能删。
                if (existUseDevice(info)) {
                    execute = false;
                    break;
                }
            } else {
                execute = false;
                break;
            }
        }
        if (execute) {
            plcIds.forEach(item -> {
                PLCConnectionInfo info = GlobalMemory.getPLCConnectionInfoById(item);
                if (info != null) {
                    info.setHasRegistered(false);
                    GlobalMemory.deleteConnectInfo(item);
                    deviceConnectionInfoRepository.delete(info);
                    //todo 删除相关联的 设备动作
                    //todo 调用适配器删除
                }
            });
        } else {
            throw new RMSException(ResultCode.FAILED.getCode(), "存在绑定当前plc的设备请先删除设备!");
        }
    }

    public boolean existUseDevice(PLCConnectionInfo PLCConnectionInfo) {
        Collection<DeviceEntity> allDevice = GlobalMemory.deviceMap.values();
        boolean result = false;
        if (!CollectionUtils.isEmpty(allDevice)) {
            for (DeviceEntity deviceEntity : allDevice) {
                if (!CollectionUtils.isEmpty(deviceEntity.getPlcIds())) {
                    for (String id : deviceEntity.getPlcIds()) {
                        if (id.equals(PLCConnectionInfo.getId())) {
                            result = true;
                            break;
                        }
                    }
                }
                if (result) {
                    break;
                }
            }
        }
        return result;
    }

    /**
     * 新增修改设备
     *
     * @param deviceEntity
     */
    public void saveDevice(DeviceEntity deviceEntity) {
        String id = Util.createId(deviceEntity.getSiteId(), deviceEntity.getDeviceCode());
        deviceEntity.setId(id);
//        deviceEntity.setNeedMonitor(refreshMonitorStatus(id));
        deviceEntity.setUpdateFlag(true);
//        deviceEntity.setDeviceAdapterCode("ADAPTER_HANDLER_ModbusDeviceAdapter");
        if(!GlobalMemory.deviceMap.containsKey(id)){
            try {
                LimitValidationDTO message = systemInfoService.checkDevice(deviceEntity.getDeviceTypeCode());
                if(message != null && !message.isValid()){
                    throw new RMSException(ResultCode.FAILED.getCode(), message.getMessage());
                }
            }catch (Exception e){
                throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
            }
        }
        GlobalMemory.deviceMap.put(id, deviceEntity);
        deviceEntityRepository.save(deviceEntity);
    }

    /**
     * 新增修改设备
     */
    public List<DeviceEntity> getDeviceByDeviceType(String deviceType) {
        if (StringUtils.isEmpty(deviceType)) return null;
        List<DeviceEntity> devices = new ArrayList<>(GlobalMemory.deviceMap.values());
        List<DeviceEntity> result = new ArrayList<>();
        if (!CollectionUtils.isEmpty(devices)) {
            result = devices.stream().filter(item -> item.getDeviceTypeCode().equals(deviceType)).collect(Collectors.toList());
        }
        return result;
    }

    /**
     * 删除设备
     */
    public void deleteDevice(List<String> ids, Integer siteId) {
        if (CollectionUtils.isEmpty(ids)) return;
        //删除设备和设备关联的动作
        ids.forEach(id -> {
            DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(id);
            if (deviceEntity != null) {
                GlobalMemory.deviceMap.remove(id);
                deviceEntityRepository.delete(deviceEntity);
            } else {
                deviceEntityRepository.deleteById(id);
            }
            deviceActionRepository.deleteAllBySiteIdAndDeviceId(siteId, id);
        });
    }

    /**
     * 判断当前设备是否有监听动作
     */
    public boolean refreshMonitorStatus(String id) {
        if (StringUtils.isEmpty(id)) return false;
        List<DeviceAction> deviceActions = deviceActionRepository.findAllByDeviceId(id);
        boolean result = false;
        for (DeviceAction deviceAction : deviceActions) {
            if (deviceAction.getIsMonitor()) {
                result = true;
                break;
            }
        }
        DeviceEntity device = GlobalMemory.deviceMap.get(id);
        if (device != null) {
            device.setNeedMonitor(result);
            GlobalMemory.deviceMap.put(id, device);
            deviceEntityRepository.save(device);
        }
        return result;
    }

    /**
     * 保存设备动作
     *
     * @return
     */
    public void saveDeviceType(DeviceCategory deviceType, Integer siteId) {
        if (deviceType == null) return;
        //查询是否有绑定的设备
        String deviceTypeCode = deviceType.getCode();
        List<DeviceAction> nowList = deviceType.getSupportActions();
        DeviceCategory deviceCategory = deviceCategoryRepository.findByCode(deviceTypeCode);
        List<DeviceEntity> result = deviceEntityRepository.findAllBySiteIdAndDeviceTypeCode(siteId, deviceTypeCode);
        //如果无绑定 随便改  有绑定则原先已有动作 判断现有动作是否完全包含之前的动作
        String adapterCode = GlobalMemory.getAdapterCodeByConnectType(deviceType.getConnectType());
        deviceType.setDeviceAdapterType(adapterCode);
        if (!CollectionUtils.isEmpty(result)) {
            if (deviceCategory != null) {
                List<DeviceAction> oldList = deviceCategory.getSupportActions();
                if (CollectionUtils.isEmpty(nowList)) {
                    throw new RMSException(ResultCode.FAILED.getCode(), "存在绑定设备请先删除!");
                } else {
                    if (!CollectionUtils.isEmpty(oldList)) {
                        List<String> oldCodes = oldList.stream().map(DeviceAction::getCode).collect(Collectors.toList());
                        List<String> nowCodes = nowList.stream().map(DeviceAction::getCode).collect(Collectors.toList());
                        //如果新的对老的进行了删减 则不通过
                        if (!nowCodes.containsAll(oldCodes)) {
                            List<String> newCodes = oldCodes.stream().filter(x -> !nowCodes.contains(x)).collect(Collectors.toList());
                            if (!CollectionUtils.isEmpty(newCodes)) {
                                List<DeviceAction> actions = deviceActionRepository.findAllByCodeIn(newCodes);
                                if (!CollectionUtils.isEmpty(actions)) {
                                    throw new RMSException(ResultCode.FAILED.getCode(), "存在绑定设备请先删除!");
                                }
                            }
                        }
                    }
                    //如果更新了触发间隔 需要更新到deviceAction
                    updateTriggerInterval(nowList);
                }
            }
        }
        deviceType = deviceCategoryRepository.save(deviceType);
        //加到模型类中
        GlobalMemory.addDeviceCategory(deviceType);
    }

    public void updateTriggerInterval(List<DeviceAction> nowList) {
        for (DeviceAction deviceAction : nowList) {
            String deviceCode = deviceAction.getCode();
            for (String s : GlobalMemory.deviceActions.keySet()) {
                List<DeviceAction> list = GlobalMemory.deviceActions.get(s);
                if (!CollectionUtils.isEmpty(list)) {
                    for (DeviceAction action : list) {
                        if (action.getCode().equals(deviceCode)) {
                            action.setTriggerInterval(deviceAction.getTriggerInterval());
                            action.setIsStatusAction(deviceAction.getIsStatusAction());
                            deviceActionRepository.save(action);
                        }
                    }
                }
            }
        }


    }

    /**
     * 删除设备类型
     *
     * @return
     */
    public void deleteDeviceType(List<String> ids, Integer siteId) {
        if (CollectionUtils.isEmpty(ids)) return;
        //查询是否有绑定的设备
        ConnectionType connectionType = null;
        for (String id : ids) {
            if (deviceCategoryRepository.findById(id).isPresent()) {
                DeviceCategory deviceCategory = deviceCategoryRepository.findById(id).get();
                String code = deviceCategory.getCode();
                connectionType = deviceCategory.getConnectType();
                List<DeviceEntity> result = deviceEntityRepository.findAllBySiteIdAndDeviceTypeCode(siteId, code);
                if (!CollectionUtils.isEmpty(result)) {
                    throw new RMSException(ResultCode.FAILED.getCode(), "存在绑定设备请先删除!");
                }
            }
        }
        deviceCategoryRepository.deleteByIdIn(ids);
        for (String id : ids) {
            //加到模型类中
            GlobalMemory.deleteDeviceCategory(id, connectionType);
        }
    }

    /**
     * 删除设备类型
     *
     * @return
     */
    public List<DeviceCategory> getAllDeviceTypes(Integer siteId) {
        List<DeviceCategory> result = deviceCategoryRepository.findAll();
        if (!CollectionUtils.isEmpty(result)) {
            result.forEach(item -> {
                String translateName = i18nService.getValueFromI18n(item.getName());
                String translateDesc = i18nService.getValueFromI18n(item.getDesc());
                item.setTranslateName(translateName);
                item.setTranslateDesc(translateDesc);
                List<DeviceAction> supportActions = item.getSupportActions();
                if (!CollectionUtils.isEmpty(supportActions)) {
                    supportActions.forEach(x -> {
                        x.setTranslateName(i18nService.getValueFromI18n(x.getName()));
                        x.setTranslateDesc(i18nService.getValueFromI18n(x.getDesc()));
                    });
                }
            });
        }
        return result;

    }

    /**
     * 保存设备动作
     */
    public void saveDeviceActions(List<DeviceAction> deviceActionList, Integer siteId) {
        if (CollectionUtils.isEmpty(deviceActionList)) return;
        String deviceId = deviceActionList.get(0).getDeviceId();
        DeviceEntity device = GlobalMemory.deviceMap.get(deviceId);
        ConnectionType connectionType = GlobalMemory.getConnectTypeByAdapterCode(device.getDeviceAdapterCode());

        if (connectionType != null) {
            deviceActionList.forEach(item -> {
                //todo 处理js代码块更新变量
                item.setSiteId(siteId);
                String id = item.getDeviceId() + "_" + item.getCode();
                item.setId(id);
                if (item.getArriveLogic() != null) {
                    item.setNeedSwitchLock(true);
                }
                List<DeviceActionOperateFlow> operateFlow = item.getOperateFlow();
                if (!CollectionUtils.isEmpty(operateFlow)) {
                    operateFlow.forEach(x -> {
                        String data = x.getData();
                        String code = x.getCode();
                        if (StringUtils.isEmpty(code)) {
                            code = x.getType().toString() + "_" + PasswordUtil.makeRandomStr(6);
                            x.setCode(code);
                        }
                        if (!StringUtils.isEmpty(data)) {
                            data = data.replace("@deviceId", deviceId).replace("@actionCode", item.getCode()).replace("@flowCode", x.getCode());
                            x.setData(data);
                        }
                    });
                }
                // 没有流程的操作
                List<PLCOperationInfo> details = item.getDetails();
                boolean isMonitor = false;
                if (!CollectionUtils.isEmpty(details)) {
                    for (PLCOperationInfo detail : details) {
                        if (detail.getIsMonitor()) {
                            //判断是否有完成条件 有完成条件则不需要监听
                            if (CollectionUtils.isEmpty(item.getDeviceActionFinishConditions())) {
                                isMonitor = true;
                            }
                        }
                        if (deviceConnectionInfoRepository.findById(detail.getPlcId()).isPresent()) {
                            PLCConnectionInfo plcConnectionInfo = deviceConnectionInfoRepository.findById(detail.getPlcId()).get();
                            //判断是否有绑定这个连接的设备 有的话不能删。
                            if (!CollectionUtils.isEmpty(plcConnectionInfo.getOperableAddress())) {
                                List<PLCAddress> operableAddress = plcConnectionInfo.getOperableAddress();
                                List<PLCAddress> matchList = operableAddress.stream().filter(x -> detail.getAddress() == x.getAddress()).collect(Collectors.toList());
                                if (!CollectionUtils.isEmpty(matchList)) {
                                    detail.setSlaveId(matchList.get(0).getSlaveId());
                                }
                            }
                        }
                    }
                }
                item.setIsMonitor(isMonitor);
                List<DeviceActionFinishCondition> conditions = item.getDeviceActionFinishConditions();
                if (!CollectionUtils.isEmpty(conditions)) {
                    conditions.forEach(condition -> {
                        if (deviceConnectionInfoRepository.findById(condition.getPlcId()).isPresent()) {
                            PLCConnectionInfo plcConnectionInfo = deviceConnectionInfoRepository.findById(condition.getPlcId()).get();
                            //判断是否有绑定这个连接的设备 有的话不能删。
                            if (!CollectionUtils.isEmpty(plcConnectionInfo.getOperableAddress())) {
                                List<PLCAddress> operableAddress = plcConnectionInfo.getOperableAddress();
                                List<PLCAddress> matchList = operableAddress.stream().filter(x -> condition.getAddress() == x.getAddress()).collect(Collectors.toList());
                                if (!CollectionUtils.isEmpty(matchList)) {
                                    condition.setSlaveId(matchList.get(0).getSlaveId());
                                }
                            }
                        }
                    });
                }
            });
        }
        //todo 需要更新 address 增删
        deviceActionRepository.deleteAllBySiteIdAndDeviceId(siteId, deviceId);
        deviceActionRepository.saveAll(deviceActionList);
        GlobalMemory.deviceActions.put(deviceId, deviceActionList);
        refreshMonitorStatus(deviceId);
    }

    public List<DeviceAction> getDeviceActionByDeviceId(String deviceId, Integer siteId) {
        if (StringUtils.isEmpty(deviceId)) return new ArrayList<>();
        List<DeviceAction> actions = GlobalMemory.deviceActions.get(deviceId);
        if (actions == null) {
            actions = new ArrayList<>();
        }
        DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(deviceId);
        if (deviceEntity != null) {
            DeviceCategory deviceCategory = deviceCategoryRepository.findByCodeAndDeviceAdapterType(deviceEntity.getDeviceTypeCode(), deviceEntity.getDeviceAdapterCode());
            if (deviceCategory != null) {
                List<DeviceAction> supportActions = deviceCategory.getSupportActions();
                List<DeviceAction> otherActions = new ArrayList<>();
                if (!CollectionUtils.isEmpty(supportActions)) {
                    supportActions = supportActions.stream().filter(DeviceAction::getIsUserVisible).collect(Collectors.toList());
                }
                if (CollectionUtils.isEmpty(actions)) {
                    otherActions = supportActions;
                } else {
                    List<String> actionCodes = actions.stream().map(DeviceAction::getCode).collect(Collectors.toList());
                    if (!CollectionUtils.isEmpty(supportActions)) {
                        otherActions = supportActions.stream().filter(item -> !actionCodes.contains(item.getCode())).collect(Collectors.toList());
                    }
                }
                if (!CollectionUtils.isEmpty(otherActions)) {
                    otherActions.forEach(action -> {
                        String id = deviceId + "_" + action.getCode();
                        action.setId(id);
                        action.setDeviceId(deviceId);
                        action.setSiteId(siteId);
                    });
                }
                actions.addAll(otherActions);
            }
        }
        if (!CollectionUtils.isEmpty(actions)) {
            actions.forEach(x -> {
                if (x.getTranslateName() == null) {
                    x.setTranslateName(i18nService.getValueFromI18n(x.getName()));
                    x.setTranslateDesc(i18nService.getValueFromI18n(x.getDesc()));
                }
            });
        }
        return actions;
    }

    /**
     * 根据 设备绑定locationCode和类型获取绑定设备
     */
    public String getDeviceByLocationCode(String locationType, String locationCode) {
        if (CollectionUtils.isEmpty(GlobalMemory.deviceMap.values()) || StringUtils.isEmpty(locationType) || StringUtils.isEmpty(locationCode))
            return null;
        List<DeviceEntity> devices = GlobalMemory.deviceMap.values().stream().filter(item -> item.getLocationType() != null && locationType.equals(item.getLocationType().toString())
                && item.getDeviceLocation() != null && locationCode.equals(item.getDeviceLocation())).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(devices)) {
            return devices.get(0).getId();
        } else {
            return null;
        }
    }

    /**
     * 查找设备类型关联的设备动作
     */
    public ElevatorInfoDTO getElevatorInfo(String locationCode) {
        if (StringUtils.isEmpty(locationCode)) return null;
        ElevatorInfoDTO elevatorInfoDTO = new ElevatorInfoDTO();
        List<DeviceEntity> deviceEntities = GlobalMemory.deviceMap.values().stream().filter(deviceEntity -> locationCode.equals(deviceEntity.getDeviceLocation())).collect(Collectors.toList());
        if (!CollectionUtils.isEmpty(deviceEntities)) {
            String deviceId = deviceEntities.get(0).getId();
            if (!StringUtils.isEmpty(deviceId)) {
                DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(deviceId);
                if (deviceEntity != null) {
                    Map<String, Object> deviceStatusMap = deviceEntity.getDeviceStatusMap();
                    elevatorInfoDTO.setLocationCode(locationCode);
                    elevatorInfoDTO.setDeviceId(deviceId);
                    elevatorInfoDTO.setDeviceCode(deviceEntity.getDeviceCode());
                    elevatorInfoDTO.setDeviceTypeCode(deviceEntity.getDeviceTypeCode());
                    if (!CollectionUtils.isEmpty(deviceStatusMap)) {
                        if (deviceStatusMap.get("isArrive") != null) {
                            elevatorInfoDTO.setArrive((Boolean) deviceStatusMap.get("isArrive"));
                        }
                        if (deviceStatusMap.get("isRun") != null) {
                            elevatorInfoDTO.setRun((Boolean) deviceStatusMap.get("isRun"));
                        }
                        if (deviceStatusMap.get("isMalfunction") != null) {
                            elevatorInfoDTO.setMalfunction((Boolean) deviceStatusMap.get("isMalfunction"));
                        }
                        if (deviceStatusMap.get("isLeisure") != null) {
                            elevatorInfoDTO.setLeisure((Boolean) deviceStatusMap.get("isLeisure"));
                        }
                        if (deviceStatusMap.get("isVehicleIn") != null) {
                            elevatorInfoDTO.setVehicleIn((Boolean) deviceStatusMap.get("isVehicleIn"));
                        }
                        if (deviceStatusMap.get("isAuto") != null) {
                            elevatorInfoDTO.setAuto((Boolean) deviceStatusMap.get("isAuto"));
                        }
                        if (deviceStatusMap.get("currentFloor") != null) {
                            elevatorInfoDTO.setCurrentFloor((Integer) deviceStatusMap.get("currentFloor"));
                        }
                        if (deviceStatusMap.get("doorStatus") != null) {
                            elevatorInfoDTO.setDoorStatus((Boolean) deviceStatusMap.get("doorStatus"));
                        }
                    }
                }
            }
        }

        return elevatorInfoDTO;
    }

    /**
     * 添加或更新绑定关系
     */
    public void addOrUpdateBinding(DeviceBindDTO deviceBindDTO) {

        //TODO 更新数据库  siteId级别
        if (deviceBindDTO.getSiteId() == null
                || deviceBindDTO.getDeviceCode() == null
                || deviceBindDTO.getDeviceLocation() == null) {
            return;
        }
        String id = Util.createId(deviceBindDTO.getSiteId(), deviceBindDTO.getDeviceCode());
        DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(id);
        if (deviceEntity != null) {
            deviceEntity.setLocationType(deviceBindDTO.getLocationType());
            deviceEntity.setDeviceLocation(deviceBindDTO.getDeviceLocation());
            deviceEntityRepository.save(deviceEntity);
        }
    }

    /**
     * 添加或更新绑定关系
     */
    public List<DeviceBindDTO> getDeviceBinding(Integer siteId) {
        List<DeviceEntity> devices = new ArrayList<>(GlobalMemory.deviceMap.values());
        List<DeviceBindDTO> result = new ArrayList<>();
        if (!CollectionUtils.isEmpty(devices)) {
            devices = devices.stream().filter(item -> !StringUtils.isEmpty(item.getDeviceLocation())).collect(Collectors.toList());
            if (!CollectionUtils.isEmpty(devices)) {
                for (DeviceEntity device : devices) {
                    DeviceBindDTO bindDTO = new DeviceBindDTO();
                    bindDTO.setDeviceCode(device.getDeviceCode());
                    bindDTO.setDeviceLocation(device.getDeviceLocation());
                    bindDTO.setDeviceCategory(device.getDeviceTypeCode());
                    bindDTO.setLocationType(device.getLocationType());
                    bindDTO.setSiteId(device.getSiteId());
                    result.add(bindDTO);
                }
            }
        }
        if (!CollectionUtils.isEmpty(result)) {
            result = result.stream().filter(item -> siteId.equals(item.getSiteId())).collect(Collectors.toList());
        }
        return result;
    }

    /**
     * 删掉指定deviceID的所有绑定信息
     */
    public void removeBindingsByDeviceId(List<String> deviceCodes, Integer siteId) {
        if (CollectionUtils.isEmpty(deviceCodes)) {
            return;
        }
        deviceCodes.forEach(code -> {
            String deviceId = Util.createId(siteId, code);
            DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(deviceId);
            if (deviceEntity == null) {
                throw new RMSException(ResultCode.FAILED.getCode(), "获取设备信息失败!");
            }
        });
        deviceCodes.forEach(code -> {
            String deviceId = Util.createId(siteId, code);
            DeviceEntity deviceEntity = GlobalMemory.deviceMap.get(deviceId);
            if (deviceEntity != null) {
                deviceEntity.setLocationType(null);
                deviceEntity.setDeviceLocation(null);
                deviceEntityRepository.save(deviceEntity);
            }
        });
    }

    public Object executeModbusCommand(ModbusExecuteDTO executeDTO) throws Exception {
        Object result = null;
        String ip = executeDTO.getIp();
        if (StringUtils.isEmpty(ip)) return null;
        PLCConnectionInfo plcConnectionInfo = GlobalMemory.getPLCConnectionInfoByIp(ip);
        if (plcConnectionInfo == null) return null;
        String plcId = plcConnectionInfo.getId();
        if (executeDTO.getType() == 0 || executeDTO.getType() == 1) {
            result = deviceAdapterDispatcher.readWriteDispatcher(plcId, executeDTO.getAddress(), null, executeDTO.getIdentifier(), PLCAddressOperateType.READ);
        } else if (executeDTO.getType() == 2 || executeDTO.getType() == 3) {
            result = deviceAdapterDispatcher.readWriteDispatcher(plcId, executeDTO.getAddress(), executeDTO.getValue(), executeDTO.getIdentifier(), PLCAddressOperateType.WRITE);
        }
        return result;
    }

    /**
     * 查找所有设备 （注册和未注册的） 前端自己用是否注册的flag来判断逻辑
     */
    public List<PLCAddressInfoDTO> getPLCAddressInfo(Boolean withAddressValue, PLCGroupType type, String plcId, String deviceId, Integer siteId) {
        List<PLCConnectionInfo> connectionInfos = new ArrayList<>(GlobalMemory.connectionMap.values());
        if (CollectionUtils.isEmpty(connectionInfos)) {
            return null;
        }
        if (type == null) {
            type = PLCGroupType.PLC;
        }
        List<PLCAddressInfoDTO> result = new ArrayList<>();
        // 如果类型是plc 未传plcId 则查所有  传了plcId 则查对应的
        if (PLCGroupType.PLC.equals(type)) {
            List<PLCConnectionInfo> matchPLCs = null;
            if (StringUtils.isEmpty(plcId)) {
                matchPLCs = new ArrayList<>(GlobalMemory.connectionMap.values());
            } else {
                matchPLCs = GlobalMemory.connectionMap.values().stream().filter(item -> plcId.equals(item.getId())).collect(Collectors.toList());
            }

            if (!CollectionUtils.isEmpty(matchPLCs)) {
                matchPLCs.forEach(item -> {
                    if (!CollectionUtils.isEmpty(item.getOperableAddress())) {
                        item.getOperableAddress().forEach(x -> {
                            PLCAddressInfoDTO plcAddressInfoDTO = new PLCAddressInfoDTO();
                            plcAddressInfoDTO.setPlcId(item.getId());
                            plcAddressInfoDTO.setPlcCode(item.getCode());
                            //todo  找到设备
//                            plcAddressInfoDTO.setDeviceId();
                            plcAddressInfoDTO.setType(PLCGroupType.PLC);
                            plcAddressInfoDTO.setAddressType(x.getType());
                            plcAddressInfoDTO.setAddress(x.getAddress());
                            plcAddressInfoDTO.setAddressName(x.getAddressName());
                            plcAddressInfoDTO.setSlaveId(x.getSlaveId());
                            result.add(plcAddressInfoDTO);
                        });
                    } else {
                        PLCAddressInfoDTO plcAddressInfoDTO = new PLCAddressInfoDTO();
                        plcAddressInfoDTO.setPlcId(item.getId());
                        plcAddressInfoDTO.setPlcCode(item.getCode());
                        //todo  找到设备
//                            plcAddressInfoDTO.setDeviceId();
                        plcAddressInfoDTO.setType(PLCGroupType.PLC);
                        plcAddressInfoDTO.setAddressType(null);
                        plcAddressInfoDTO.setAddress(null);
                        plcAddressInfoDTO.setAddressName(null);
                        plcAddressInfoDTO.setSlaveId(null);
                        result.add(plcAddressInfoDTO);
                    }
                });
            }
        } else if (PLCGroupType.DEVICE.equals(type)) {
            //todo 根据设备id 查询关联 寄存器地址
            List<DeviceAction> matchActions = null;
            if (StringUtils.isEmpty(deviceId)) {
                matchActions = deviceActionRepository.findAllBySiteId(siteId);
            } else {
                matchActions = deviceActionRepository.findAllByDeviceId(deviceId);
            }
            if (!CollectionUtils.isEmpty(matchActions)) {
                matchActions.forEach(item -> {
                    List<PLCOperationInfo> details = item.getDetails();
                    if (!CollectionUtils.isEmpty(details)) {
                        details.forEach(x -> {
                            PLCAddressInfoDTO plcAddressInfoDTO = new PLCAddressInfoDTO();
                            plcAddressInfoDTO.setPlcId(x.getPlcId());
                            plcAddressInfoDTO.setDeviceId(item.getDeviceId());
                            plcAddressInfoDTO.setType(PLCGroupType.DEVICE);
                            plcAddressInfoDTO.setAddress(x.getAddress());
                            plcAddressInfoDTO.setSlaveId(x.getSlaveId());
                            PLCConnectionInfo connectionInfo = null;
                            if (!StringUtils.isEmpty(x.getPlcId()) && !CollectionUtils.isEmpty(GlobalMemory.connectionMap.values())) {
                                List<PLCConnectionInfo> connectionInfoList = GlobalMemory.connectionMap.values().stream().filter(s -> x.getPlcId().equals(s.getId())).collect(Collectors.toList());
                                if (!CollectionUtils.isEmpty(connectionInfoList)) {
                                    connectionInfo = connectionInfoList.get(0);
                                }
                            }
                            PLCAddress plcAddress = connectionInfo.getOperableAddress().stream()
                                    .filter(z -> z.getAddress().equals(x.getAddress())).collect(Collectors.toList()).get(0);
                            plcAddressInfoDTO.setAddressType(plcAddress.getType());
                            plcAddressInfoDTO.setAddressName(plcAddress.getAddressName());
                            plcAddressInfoDTO.setPlcCode(connectionInfo.getCode());
                            result.add(plcAddressInfoDTO);
                        });
                    }
                    List<DeviceActionFinishCondition> conditions = item.getDeviceActionFinishConditions();
                    if (!CollectionUtils.isEmpty(conditions)) {
                        conditions.forEach(y -> {
                            PLCAddressInfoDTO plcAddressInfoDTO = new PLCAddressInfoDTO();
                            plcAddressInfoDTO.setPlcId(y.getPlcId());
                            plcAddressInfoDTO.setDeviceId(item.getDeviceId());
                            plcAddressInfoDTO.setType(PLCGroupType.DEVICE);
                            plcAddressInfoDTO.setAddress(y.getAddress());
                            plcAddressInfoDTO.setSlaveId(y.getSlaveId());
                            PLCConnectionInfo connectionInfo = null;
                            if (!StringUtils.isEmpty(y.getPlcId()) && !CollectionUtils.isEmpty(GlobalMemory.connectionMap.values())) {
                                List<PLCConnectionInfo> connectionInfoList = GlobalMemory.connectionMap.values().stream().filter(s -> y.getPlcId().equals(s.getId())).collect(Collectors.toList());
                                if (!CollectionUtils.isEmpty(connectionInfoList)) {
                                    connectionInfo = connectionInfoList.get(0);
                                }
                            }
                            PLCAddress plcAddress = connectionInfo.getOperableAddress().stream()
                                    .filter(z -> z.getAddress().equals(y.getAddress())).collect(Collectors.toList()).get(0);
                            plcAddressInfoDTO.setAddressType(plcAddress.getType());
                            plcAddressInfoDTO.setAddressName(plcAddress.getAddressName());
                            plcAddressInfoDTO.setPlcCode(connectionInfo.getCode());
                            result.add(plcAddressInfoDTO);
                        });
                    }
                });
            }
        }
        return result;
    }


    public void addPLCAddress(List<PLCAddressDTO> addressDTO) {
        if (CollectionUtils.isEmpty(addressDTO)) return;
        for (PLCAddressDTO plcAddressDTO : addressDTO) {
            PLCConnectionInfo plcConnectionInfo = null;
            if (!CollectionUtils.isEmpty(GlobalMemory.connectionMap.values())) {
                List<PLCConnectionInfo> matchConnections = GlobalMemory.connectionMap.values().stream().filter(item -> item.getId().equals(plcAddressDTO.getPlcId())).collect(Collectors.toList());
                if (!CollectionUtils.isEmpty(matchConnections)) {
                    plcConnectionInfo = matchConnections.get(0);
                }
            }
            if (plcConnectionInfo != null) {
                List<PLCAddress> plcAddresses = plcConnectionInfo.getOperableAddress();
                if (plcAddresses == null) {
                    plcAddresses = new ArrayList<>();
                }
                boolean add = true;
                PLCAddress old = null;
                if (!CollectionUtils.isEmpty(plcAddresses)) {
                    List<PLCAddress> matchList = plcAddresses.stream().filter(item -> plcAddressDTO.getAddress().equals(item.getAddress())).collect(Collectors.toList());
                    if (!CollectionUtils.isEmpty(matchList)) {
                        add = false;
                        old = matchList.get(0);
                    }
                }
                if (add) {
                    PLCAddress plcAddress = new PLCAddress();
                    plcAddress.setSlaveId(plcAddressDTO.getSlaveId());
                    plcAddress.setAddress(plcAddressDTO.getAddress());
                    plcAddress.setAddressName(plcAddressDTO.getAddressName());
                    plcAddress.setType(plcAddressDTO.getAddressType());
                    plcAddresses.add(plcAddress);
                    plcConnectionInfo.setOperableAddress(plcAddresses);
                    String key = plcConnectionInfo.getId();
                    GlobalMemory.addConnectInfo(key, plcConnectionInfo);
                    deviceConnectionInfoRepository.save(plcConnectionInfo);
                } else {
                    old.setSlaveId(plcAddressDTO.getSlaveId());
                    old.setAddress(plcAddressDTO.getAddress());
                    old.setAddressName(plcAddressDTO.getAddressName());
                    old.setType(plcAddressDTO.getAddressType());
//                    plcAddresses.add(plcAddress);
                    plcConnectionInfo.setOperableAddress(plcAddresses);
                    String key = plcConnectionInfo.getId();
                    GlobalMemory.addConnectInfo(key, plcConnectionInfo);
                    deviceConnectionInfoRepository.save(plcConnectionInfo);
                }

            }
        }
    }

    public void deletePLCAddress(List<PLCAddressUpdateDTO> addressDTO) {
        //删除需确认是否绑定了设备
        if (CollectionUtils.isEmpty(addressDTO)) return;
        for (PLCAddressUpdateDTO dto : addressDTO) {
            PLCConnectionInfo plcConnectionInfo = null;
            if (!CollectionUtils.isEmpty(GlobalMemory.connectionMap.values())) {
                plcConnectionInfo = GlobalMemory.connectionMap.values().stream().filter(item -> item.getId().equals(dto.getPlcId())).findFirst().orElse(null);
            }
            if (plcConnectionInfo != null) {
                List<PLCAddress> plcAddresses = plcConnectionInfo.getOperableAddress();
                if (!CollectionUtils.isEmpty(plcAddresses)) {
                    List<PLCAddress> matchAddress = plcAddresses.stream().filter(item -> dto.getAddress().equals(item.getAddress())).collect(Collectors.toList());
                    if (CollectionUtils.isEmpty(matchAddress)) {
                        throw new RMSException(ResultCode.FAILED.getCode(), "删除地址不存在!");
                    } else {
                        PLCAddress plcAddress = matchAddress.get(0);
                        plcAddresses.remove(plcAddress);
                        plcConnectionInfo.setOperableAddress(plcAddresses);
                        plcConnectionInfo.setUpdateFlag(true);
                        String key = plcConnectionInfo.getId();
                        GlobalMemory.addConnectInfo(key, plcConnectionInfo);
                        deviceConnectionInfoRepository.save(plcConnectionInfo);
                    }
                }
            }
        }
    }

    /**
     * 查询所有注册的适配器
     *
     * @return
     */
    public List<AbstractDeviceAdapter> findAllAdapter() {
        Map<String, AbstractDeviceAdapter> deviceAdapterMap = context.getBeansOfType(AbstractDeviceAdapter.class);
        List<AbstractDeviceAdapter> result = new ArrayList<>();
        if (!CollectionUtils.isEmpty(deviceAdapterMap)) {
            result.addAll(deviceAdapterMap.values());
        }
        return result;
    }

    public Map<String, List<DeviceAction>> getDeviceActionByDeviceIds(List<String> deviceIds, Integer siteId) {
        if (CollectionUtils.isEmpty(deviceIds)) return new HashMap<>();
        Map<String, List<DeviceAction>> result = new HashMap<>();
        for (String deviceId : deviceIds) {
            List<DeviceAction> actions = deviceActionRepository.findAllByDeviceId(deviceId);
            result.put(deviceId, actions);
        }
        return result;
    }

    /**
     * 注册plc
     */
    public void savePLCs(List<PLCConnectionInfo> plcConnectionInfos, Integer siteId) {
        if (CollectionUtils.isEmpty(plcConnectionInfos)) return;
        for (PLCConnectionInfo plcConnectionInfo : plcConnectionInfos) {
            plcConnectionInfo.setSiteId(siteId);
            String key = plcConnectionInfo.getId();
            String id = plcConnectionInfo.getId();
            if (!StringUtils.isEmpty(id)) {
                if (deviceConnectionInfoRepository.findById(id).isPresent()) {
                    GlobalMemory.deleteConnectInfo(key);
                }
            }
            plcConnectionInfo.setHasRegistered(true);
            if (ConnectionType.MODBUS_TCP.equals(plcConnectionInfo.getConnectionType()) || ConnectionType.TCP_RTU.equals(plcConnectionInfo.getConnectionType())) {
                plcConnectionInfo.setCommPortId(null);
                plcConnectionInfo.setBaudRate(0);
                plcConnectionInfo.setDataBits(0);
                plcConnectionInfo.setStopBits(0);
            }
            List<PLCAddress> operableAddress = plcConnectionInfo.getOperableAddress();
            if (!CollectionUtils.isEmpty(operableAddress)) {
                operableAddress.sort(Comparator.comparing(PLCAddress::getAddress));
                plcConnectionInfo.setSortAddressList(groupConsecutiveElements(operableAddress));
            }
            plcConnectionInfo.setUpdateTime(LocalDateTime.now());
            plcConnectionInfo.setUpdateFlag(true);
            deviceConnectionInfoRepository.save(plcConnectionInfo);
//            GlobalMemory.unRegisterConnectionMap.remove(key);
            GlobalMemory.addConnectInfo(key, plcConnectionInfo);
        }
    }

    /**
     * 查询所有注册的适配器
     *
     * @return
     */
    public List<DeviceAdapterModel> getAllDeviceAdapterModel() {
        List<DeviceAdapterModel> models = GlobalMemory.getDeviceAdapterModel();
        if (!CollectionUtils.isEmpty(models)) {
            models.forEach(item -> {
                List<DeviceCategory> supportCategory = item.getSupportCategory();
                if (!CollectionUtils.isEmpty(supportCategory)) {
                    supportCategory.forEach(x -> {
                        //如果 自建的直接保存
                        if (x.isReadOnly()) {
                            String translateName = i18nService.getValueFromI18n(x.getName());
                            String translateDesc = i18nService.getValueFromI18n(x.getDesc());
                            x.setTranslateName(translateName);
                            x.setTranslateDesc(translateDesc);
                            List<DeviceAction> supportActions = x.getSupportActions();
                            if (!CollectionUtils.isEmpty(supportActions)) {
                                supportActions.forEach(y -> {
                                    y.setTranslateName(i18nService.getValueFromI18n(y.getName()));
                                    y.setTranslateDesc(i18nService.getValueFromI18n(y.getDesc()));
                                });
                            }
                        }
                    });
                }
            });
        }
        return models;
    }

    public Map<String, List<DeviceConnectionParam>> getConnectParams() {
        Map<String, List<DeviceConnectionParam>> result = new HashMap<>();
        List<DeviceAdapterModel> models = GlobalMemory.getDeviceAdapterModel();
        if (!CollectionUtils.isEmpty(models)) {
            models.forEach(item -> {
                result.put(item.getConnectType().toString(), item.getConnectParams());
            });
        }
        return result;
    }

    public void pushDeviceStatus(Integer siteId) {
        //todo 轮询设备状态 推送设备状态变化
        List<DeviceEntity> list = GlobalMemory.deviceMap.values().stream().filter(x -> siteId.equals(x.getSiteId())).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(list)) return;
        list.forEach(l -> {
            DeviceStatus lastDeviceStatus = l.getLastDeviceStatus();
            DeviceStatus deviceStatus = l.getDeviceStatus();
            if (!deviceStatus.equals(lastDeviceStatus)) {
                webHookPushService.pushDeviceStatus(l);
                if(lastDeviceStatus == null){
                    l.setLastDeviceStatus(deviceStatus);
                }
            }
        });
    }
}
