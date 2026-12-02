package com.dao.sysaction.service;

import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ActionModel;
import com.dao.entity.device.DeviceCategory;
import com.dao.entity.device.DeviceEntity;
import com.dao.entity.device.action.DeviceAction;
import com.dao.device.type.DeviceCategoryRepository;
import com.dao.entity.device.connect.LocationType;
import com.dao.dto.base.vda5050.*;
import com.dao.entity.action.ActionTemplate;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadSpecificationRepository;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.sysaction.SystemAction;
import com.dao.task.QuickTaskRepository;
import com.dao.task.entity.QuickTask;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
@Slf4j
public class ActionParamService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private QuickTaskRepository quickTaskRepository;

    @Autowired
    private LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private DeviceCategoryRepository deviceCategoryRepository;

    public Map<AdapterType, List<VehicleAction>> getAllActionParam(Integer siteId,String scene) {
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        Map<AdapterType, List<VehicleAction>> actionParamMap = new HashMap<>();
        Map<String, SystemAction> allSystemAction = SpringUtil.getApplicationContext().getBeansOfType(SystemAction.class);

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        if (!allSystemAction.isEmpty()) {
            List<VehicleAction> sysVehicleActions = new ArrayList<>();
            VehicleAction vehicleAction;
            for (SystemAction systemAction : allSystemAction.values()) {
                if(systemAction.getCode() == null){
                    continue;
                }
                if(!Constant.system_scene.equals(scene) && (systemAction.getSystemScene() == null || !systemAction.getSystemScene().contains(scene))){
                    continue;
                }
                vehicleAction = new VehicleAction();
                vehicleAction.setActionType(systemAction.getCode());
                vehicleAction.setActionId(systemAction.getCode());
                vehicleAction.setAdapterType(AdapterType.SYSTEM);
                vehicleAction.setActionDescription(i18nService.getValueFromI18nByLanguage(systemAction.getDesc(), userLanguage));
                vehicleAction.setBlockingType(systemAction.getBlockingType());
                vehicleAction.setIsReadOnly(systemAction.getIsReadOnly());
                vehicleAction.setIsUserVisible(systemAction.getIsUserVisible());
                List<SystemAction.SystemActionParam> systemActionParamList = systemAction.getSystemActionParamList();
                List<ActionParameter> actionParameters = new ArrayList<>();
                ActionParameter actionParameter;
                for (SystemAction.SystemActionParam systemActionParam : systemActionParamList) {
                    actionParameter = new ActionParameter();
                    actionParameter.setDescription(i18nService.getValueFromI18nByLanguage(systemActionParam.getDesc(), userLanguage));
                    actionParameter.setCode(systemActionParam.getCode());
                    actionParameter.setName(i18nService.getValueFromI18nByLanguage(systemActionParam.getName(), userLanguage));
                    actionParameter.setValueDataType(systemActionParam.getType());
                    actionParameter.setIsOptional(systemActionParam.getIsOptional());
                    actionParameter.setIsSupportVariable(systemActionParam.getIsSupportVariable());
                    if (systemActionParam.getOptions() != null && !systemActionParam.getOptions().isEmpty()) {
                        actionParameter.setOptions(systemActionParam.getOptions());
                    }
                    if (systemAction.getCode().contains("CustomTaskAction")) {
                        List<QuickTask> allQuickTask = quickTaskRepository.findAllBySiteId(siteId);
                        Map<String, String> options = new HashMap<>();
                        for (QuickTask quickTask : allQuickTask) {
                            options.put(quickTask.getId(), quickTask.getName());
                        }
                        actionParameter.setOptions(options);
                    }
                    if ((systemAction.getCode().contains("AddLoadAction") || systemAction.getCode().contains("AddDesignateLoadAction")) && ParamType.TYPE.toString().equals(systemActionParam.getCode())) {
                        List<LoadSpecification> loadSpecifications = loadSpecificationRepository.findBySiteId(siteId);
                        Map<String, String> options = new HashMap<>();
                        for (LoadSpecification specification : loadSpecifications) {
                            options.put(specification.getCode(), specification.getName());
                        }
                        actionParameter.setOptions(options);
                    }
                    if (systemAction.getCode().contains("RecordTimeAction") && ParamType.TYPE.toString().equals(systemActionParam.getCode())) {
                        Map<String, String> options = new HashMap<>();
                        options.put("start", "开始");
                        options.put("end", "结束");
                        actionParameter.setOptions(options);
                    }
                    if (systemAction.getCode().contains("AddLockCellAction") && "lockLevel".equals(systemActionParam.getCode())) {
                        Map<String, String> options = new HashMap<>();
                        for (LockLevel lockLevel : LockLevel.values()) {
                            options.put(lockLevel.name(), lockLevel.name());
                        }
                        actionParameter.setOptions(options);
                    }
                    actionParameters.add(actionParameter);
                    if (systemAction.getCode().contains("NotifyAction") && ParamType.OBJECT_TYPE.toString().equals(systemActionParam.getCode())) {
                        List<BlockingType> blockingTypes = Arrays.asList(BlockingType.values());
                        Map<String, String> options = new HashMap<>();
                        for (BlockingType blockingType : blockingTypes) {
                            options.put(blockingType.toString(), blockingType.toString());
                        }
                        actionParameter.setOptions(options);
                    }
                }
                vehicleAction.setActionParameters(actionParameters);
                sysVehicleActions.add(vehicleAction);
            }
            actionParamMap.put(AdapterType.SYSTEM, sysVehicleActions);
        }

        List<DeviceCategory> allDeviceCategory = deviceCategoryRepository.findAllBySiteId(siteId);

        if (CollectionUtils.isNotEmpty(allDeviceCategory)) {
            List<VehicleAction> adviceVehicleActions = new ArrayList<>();
            VehicleAction vehicleAction;
            for (DeviceCategory deviceCategory : allDeviceCategory) {
                List<DeviceAction> actionCodes = deviceCategory.getSupportActions();
                String deviceTypeCode = deviceCategory.getCode();
                List<DeviceEntity> devices = GlobalMemory.deviceMap.values().stream().filter(x->deviceTypeCode.equals(x.getDeviceTypeCode())).collect(Collectors.toList());
                if (!CollectionUtils.isEmpty(actionCodes)) {
                    for (DeviceAction action : actionCodes) {
                        if(!Constant.system_scene.equals(scene) && (action.getSystemScene() == null || !action.getSystemScene().contains(scene))){
                            continue;
                        }
                        vehicleAction = new VehicleAction();
                        vehicleAction.setActionType(action.getCode());
                        vehicleAction.setActionId(action.getCode());
                        vehicleAction.setActionDescription(action.getName());
                        vehicleAction.setAdapterType(AdapterType.DEVICE);
                        vehicleAction.setDeviceType(deviceCategory.getCode());
                        vehicleAction.setDeviceName(deviceCategory.getName());
                        vehicleAction.setBlockingType(action.getBlockingType());
                        List<ActionParameter> actionParameters = new ArrayList<>();
                        ActionParameter actionParameter = new ActionParameter();
                        actionParameter.setCode("locationType");
                        //todo 翻译
                        actionParameter.setDescription(i18nService.getValueFromI18n("platform.device.action.param.locationType.name"));
                        actionParameter.setName(i18nService.getValueFromI18n("platform.device.action.param.locationType.name"));

                        actionParameter.setValueDataType(ValueDataType.STRING);
                        Map<String, String> options = new HashMap<>();
                        List<LocationType> locationTypes = Arrays.asList(LocationType.values());
                        for (LocationType locationType : locationTypes) {
                            options.put(locationType.toString(), locationType.toString());
                        }
                        actionParameter.setOptions(options);
                        actionParameters.add(actionParameter);

                        ActionParameter actionParameter2 = new ActionParameter();
                        actionParameter2.setCode("deviceId");
                        //todo 翻译
                        actionParameter2.setDescription(i18nService.getValueFromI18n("platform.device.action.param.deviceCode.name"));
                        actionParameter2.setName(i18nService.getValueFromI18n("platform.device.action.param.deviceCode.name"));
                        actionParameter2.setValueDataType(ValueDataType.STRING);

                        if(!CollectionUtils.isEmpty(devices)){
                            Map<String, String> options2 = new HashMap<>();
                            for (DeviceEntity device : devices) {
                                options2.put(device.getId(),device.getDeviceName());
                            }
                            actionParameter2.setOptions(options2);
                        }
                        actionParameters.add(actionParameter2);
                        vehicleAction.setActionParameters(actionParameters);
                        adviceVehicleActions.add(vehicleAction);
                    }
                }
            }
            actionParamMap.put(AdapterType.DEVICE, adviceVehicleActions);
        }

        List<VehicleAction> vehicleActions = new ArrayList<>();


        for (Map.Entry<String, VehicleModel> vehicleTypeEntry : commonSiteMemory.getAllVehicleModels().entrySet()) {
            VehicleModel vehicleModel = vehicleTypeEntry.getValue();
            String code = vehicleModel.getCode();
            VehicleModel memoryModel = GlobalMemory.vehicleModelMap.get(code);
            if (memoryModel != null) {
                vehicleModel = memoryModel;
            }
            String vehicleType = vehicleModel.getVehicleType();
            ActionTemplate actionTemplate = vehicleModel.getActionTemplate();
            if (actionTemplate != null && actionTemplate.getActionModels() != null) {
                String templateJson = Util.GSON.toJson(actionTemplate);
                ActionTemplate copyTemplate = Util.GSON.fromJson(templateJson, ActionTemplate.class);
                translateActionTemplate(copyTemplate);
                List<VehicleAction> actions = copyTemplate.getActionModels().values().stream().map(action -> {
                    VehicleAction vehicleAction = action.getVehicleAction();
                    vehicleAction.setVehicleModel(code);
                    vehicleAction.setVehicleType(vehicleType);
                    return vehicleAction;
                }).collect(Collectors.toList());
                for (VehicleAction vehicleAction : actions) {
                    vehicleAction.setVehicleType(vehicleModel.getVehicleType());
                    vehicleAction.setVehicleModel(vehicleModel.getCode());
                    vehicleAction.setAdapterType(AdapterType.VEHICLE);
                }
                vehicleActions.addAll(actions);
            }
        }
        actionParamMap.put(AdapterType.VEHICLE, vehicleActions);
        return actionParamMap;
    }

    public String getVehicleActionDesc(VehicleAction vehicleAction){
        String desc = null;
        if(vehicleAction.getActionDescription() != null){
            desc = i18nService.getValueFromI18n(vehicleAction.getActionDescription());
        }
        if(desc == null || (desc.equals(vehicleAction.getActionDescription()) && desc.contains(MessageConstant.ADAPTER_ACTION_DESC))){
            desc = i18nService.getValueFromI18n(vehicleAction.getActionType());
        }
        return desc;
    }

    public void translateActionTemplate(ActionTemplate actionTemplate){
        if(actionTemplate != null && actionTemplate.getActionModels() != null){
            for(ActionModel actionModel : actionTemplate.getActionModels().values()){
                String key = actionModel.getActionCode();
                actionModel.setActionName(i18nService.getValueFromI18n(key));
                VehicleAction vehicleAction = actionModel.getVehicleAction();
                if(vehicleAction != null){
                    vehicleAction.setActionDescription(getVehicleActionDesc(vehicleAction));
                    if(!org.springframework.util.CollectionUtils.isEmpty(vehicleAction.getActionParameters())){
                        for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                            actionParameter.setName(i18nService.getValueFromI18n(actionParameter.getName()));
                            actionParameter.setDescription(i18nService.getValueFromI18n(actionParameter.getDescription()));
                        }
                    }
                }
            }
        }
    }

}
