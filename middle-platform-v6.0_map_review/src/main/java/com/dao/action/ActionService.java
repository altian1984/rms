package com.dao.action;

import com.dao.common.BasicConstant;
import com.dao.dto.base.vda5050.ActionParameter;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.simulator.service.AbstractVehicleActionService;
import com.dao.simulator.service.SimulatorVehicleActionService;
import com.dao.sysaction.service.ActionParamService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.google.gson.reflect.TypeToken;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ActionModel;
import com.dao.entity.action.ActionTemplate;
import com.dao.entity.action.ActionType;
import com.dao.entity.action.ParamType;
import com.dao.memory.GlobalMemory;
import com.dao.translate.I18nService;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Slf4j
@Service
public class ActionService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ActionModelRepository actionModelRepository;

    @Autowired
    private ActionTemplateRepository actionTemplateRepository;

    @Autowired
    private I18nService i18nService;
    @Autowired
    private ActionParamService actionParamService;
    @Autowired
    private AbstractVehicleActionService abstractVehicleActionService;

    public Map<String,String> getActionParamTypeByTranslation(){
        List<ParamType> paramTypes = Arrays.asList(ParamType.values());
        Map<String,String> translation = new HashMap<>();
        for(ParamType paramType : paramTypes){
            String key = paramType.toString();
            translation.put(key,i18nService.getValueFromI18n(key));
        }
        return translation;
    }

    public Map<String,String> getActionTypeByTranslation(){
        List<ActionType> actionTypeTypes = Arrays.asList(ActionType.values());
        Map<String,String> translation = new HashMap<>();
        for(ActionType actionType : actionTypeTypes){
            String key = actionType.toString();
            translation.put(key,i18nService.getValueFromI18n(key));
        }
        return translation;
    }


    public void addActionModel(Integer siteId, ActionModel model){
        if(model.getActionCode() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "动作模型code无法为null!");
        }
        if(model.getActionName() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "动作模型name无法为null!");
        }
        if(model.getVehicleAction() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "动作模型vehicleAction参数无法为null!");
        }

        actionModelRepository.save(model);
    }

    public void batchAddActionModel(Integer siteId, List<ActionModel> models){
        for(ActionModel actionModel : models){
            try {
                addActionModel(siteId,actionModel);
            }catch (Exception e){

            }
        }
    }

    public void addActionTemplate(Integer siteId, ActionTemplate actionTemplate){
        if(actionTemplate.getActionModels() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "动作模版model无法为null!");
        }
        if(actionTemplate.getCode() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "动作模版code无法为null!");
        }
        if(actionTemplate.getName() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "动作模版name无法为null!");
        }
        actionTemplateRepository.save(actionTemplate);
    }

    /**
     * 查询默认小车动作
     *
     * @return
     */
    public Collection<ActionModel> getDefaultVehicleActions(String adapterType) {
        Collection<ActionModel> result = null;
        String name = Constant.VEHICLE_ACTION+adapterType;
        SimulatorVehicleActionService simulatorVehicleActionService = null;
        try {
            simulatorVehicleActionService = SpringUtil.getBean(name,SimulatorVehicleActionService.class);
        }catch (Exception e){
            simulatorVehicleActionService = abstractVehicleActionService;
        }
        if(simulatorVehicleActionService == null){
            simulatorVehicleActionService = abstractVehicleActionService;
        }
        result = simulatorVehicleActionService.getDefaultVehicleActions();
        //国际化
        if(!CollectionUtils.isEmpty(result)){
            for(ActionModel actionModel : result){
                String key = actionModel.getActionCode();
                actionModel.setActionName(i18nService.getValueFromI18n(key));
                VehicleAction vehicleAction = actionModel.getVehicleAction();
                if(vehicleAction != null){
                    vehicleAction.setActionDescription(actionParamService.getVehicleActionDesc(vehicleAction));
                    if(!org.springframework.util.CollectionUtils.isEmpty(vehicleAction.getActionParameters())){
                        for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                            actionParameter.setName(i18nService.getValueFromI18n(actionParameter.getName()));
                            actionParameter.setDescription(i18nService.getValueFromI18n(actionParameter.getDescription()));
                        }
                    }
                }
            }
        }
        return result;
    }
}