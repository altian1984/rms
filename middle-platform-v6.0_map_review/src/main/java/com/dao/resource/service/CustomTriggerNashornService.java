package com.dao.resource.service;

import com.dao.common.Program;
import com.dao.common.ProgramConstant;
import com.dao.common.log.RMSLogService;
import com.dao.entity.device.DeviceEntity;
import com.dao.program.*;
import com.dao.util.Constant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import sun.reflect.generics.reflectiveObjects.ParameterizedTypeImpl;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.*;

@Slf4j
@Component(Constant.PROGRAM_NASHORN + "CustomTrigger")
public class CustomTriggerNashornService implements NashornParamsAndMethodService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Override
    public List<SupportParam> getParams() {
        return null;
    }

    @Override
    public List<SupportMethod> getMethods() {
        Method[] methods = DeviceEntity.class.getDeclaredMethods();
        Variable script = new Variable();
        script.setCode("customTrigger");
        script.setName("customTrigger");
        script.setType("object");
        script.setDesc("自定义触发器");
        List<SupportMethod> supportMethods = new ArrayList<>();
        for (Method method : methods) {
            if (method.getName().contains("get")) {
                SupportMethod supportMethod = new SupportMethod();
                supportMethod.setCode(method.getName());
                supportMethod.setName(method.getName());
                SupportParam supportParam = new SupportParam();
                String code = method.getName().replace("get", "");
                code = Character.toLowerCase(code.charAt(0)) + code.substring(1);
                supportParam.setCode(code);
                if (method.getName().contains("Container")) {
                    supportParam.setType(ProgramConstant.LIST);
                    supportParam.setDesc("container数组");
                } else {
                    supportParam.setType(ProgramConstant.LIST);
                    supportParam.setDesc(code);
                }
                supportMethod.setReturnParam(supportParam);
                supportMethods.add(supportMethod);
            }
        }
        return supportMethods;
    }

    @Override
    public ParamAndMethodDTO getParamAndMethod() {
        ParamAndMethodDTO paramAndMethodDTO = new ParamAndMethodDTO();
        Map<String, Variable> params = new HashMap<>();
        Map<String, Variable> supports = new HashMap<>();
        // 获取状态
        Variable requestParams = new Variable();
        requestParams.setCode(CustomTriggerParserParam.requestParams);
        requestParams.setName(CustomTriggerParserParam.requestParams);
        requestParams.setType(ProgramConstant.MAP);
        requestParams.setDesc("方法请求参数");
        supports.put(requestParams.getCode(), requestParams);

        Variable service = new Variable();
        service.setCode(CustomTriggerFunctionService.class.getName());
        service.setName(CustomTriggerParserParam.service);
        service.setType("object");
        service.setDesc("内存方法");
        List<SupportMethod> memorySupports = new ArrayList<>();

        SupportMethod deleteLoadByLocationId = new SupportMethod();
        deleteLoadByLocationId.setCode("deleteLoadByLocationId");
        deleteLoadByLocationId.setName("deleteLoadByLocationId");
        deleteLoadByLocationId.setDesc("删除点位上载具");

//        SupportParam siteIdParam = new SupportParam();
//        siteIdParam.setCode("siteId");
//        siteIdParam.setDesc("siteId");
//        siteIdParam.setType(ProgramConstant.INTEGER);
//        siteIdParam.setName("siteId");
//        siteIdParam.setIsRequired(true);

        SupportParam locationIdParam = new SupportParam();
        locationIdParam.setCode("locationId");
        locationIdParam.setDesc("locationId点位");
        locationIdParam.setType(ProgramConstant.STRING);
        locationIdParam.setName("locationId");
        locationIdParam.setIsRequired(true);
        deleteLoadByLocationId.setNeedParams(Arrays.asList(locationIdParam));
        memorySupports.add(deleteLoadByLocationId);

        SupportMethod getLoadByLocationId = new SupportMethod();
        getLoadByLocationId.setCode("getLoadByLocationId");
        getLoadByLocationId.setName("getLoadByLocationId");
        getLoadByLocationId.setDesc("获取点位上载具");

        SupportParam loadCodeParam = new SupportParam();
        loadCodeParam.setCode("loadCode");
        loadCodeParam.setDesc("loadCode");
        loadCodeParam.setType(ProgramConstant.STRING);
        loadCodeParam.setName("loadCodeParam");
        getLoadByLocationId.setReturnParam(loadCodeParam);

        getLoadByLocationId.setNeedParams(Arrays.asList(locationIdParam));
        memorySupports.add(getLoadByLocationId);

        //判断 完成
        SupportMethod getTriggerMemory = new SupportMethod();
        getTriggerMemory.setCode("getTriggerMemory");
        getTriggerMemory.setName("getTriggerMemory");
        getTriggerMemory.setDesc("获取触发器内存");

//        SupportParam triggerIdParam = new SupportParam();
//        triggerIdParam.setCode("triggerId");
//        triggerIdParam.setDesc("触发器内存");
//        triggerIdParam.setType(ProgramConstant.STRING);
//        triggerIdParam.setName("triggerId");
//        triggerIdParam.setIsRequired(true);
        memorySupports.add(getTriggerMemory);

        SupportMethod saveTriggerMemory = new SupportMethod();
        saveTriggerMemory.setCode("saveTriggerMemory");
        saveTriggerMemory.setName("saveTriggerMemory");
        saveTriggerMemory.setDesc("保存触发器内存");

        SupportParam keyParam = new SupportParam();
        keyParam.setCode("key");
        keyParam.setDesc("保存数据key");
        keyParam.setType(ProgramConstant.STRING);
        keyParam.setName("key");
        keyParam.setIsRequired(true);

        SupportParam valueParam = new SupportParam();
        valueParam.setCode("value");
        valueParam.setDesc("保存数据value");
        valueParam.setType(ProgramConstant.OBJECT);
        valueParam.setName("value");
        valueParam.setIsRequired(true);


        saveTriggerMemory.setNeedParams(Arrays.asList(keyParam, valueParam));
        memorySupports.add(saveTriggerMemory);

        SupportMethod removeTriggerMemory = new SupportMethod();
        removeTriggerMemory.setCode("removeTriggerMemory");
        removeTriggerMemory.setName("removeTriggerMemory");
        removeTriggerMemory.setDesc("删除触发器内存");

        removeTriggerMemory.setNeedParams(Arrays.asList(keyParam));
        memorySupports.add(removeTriggerMemory);

        SupportMethod runCustomTask = new SupportMethod();
        runCustomTask.setCode("runCustomTask");
        runCustomTask.setName("runCustomTask");
        runCustomTask.setDesc("运行自定义任务");

        SupportParam codeParam = new SupportParam();
        codeParam.setCode("taskCode");
        codeParam.setDesc("自定义任务code");
        codeParam.setType(ProgramConstant.STRING);
        codeParam.setName("taskCode");
        codeParam.setIsRequired(true);

        SupportParam taskParam = new SupportParam();
        taskParam.setCode("params");
        taskParam.setDesc("自定义任务传参");
        taskParam.setType(ProgramConstant.OBJECT);
        taskParam.setName("params");
        taskParam.setIsRequired(false);
        runCustomTask.setNeedParams(Arrays.asList(codeParam, taskParam));

        SupportMethod getSimulatorSpeed = new SupportMethod();
        getSimulatorSpeed.setCode("getSimulatorSpeed");
        getSimulatorSpeed.setName("getSimulatorSpeed");
        getSimulatorSpeed.setDesc("获取模拟器倍速");

        memorySupports.add(getSimulatorSpeed);

        service.setSupportMethods(memorySupports);
        supports.put(service.getCode(), service);

        paramAndMethodDTO.setSupports(supports.values());
        paramAndMethodDTO.setParams(params.values());
        return paramAndMethodDTO;
    }

    public void getSupport(Class tClass, String name, String desc, Map<String, Variable> variableMap, Map<String, Variable> supports, String type) {
        if (!supports.containsKey(tClass.getName()) && !supports.containsKey(name)) {
            Variable result = variableMap.get(tClass.getName());
            if (result == null) {
                result = variableMap.get(name);
            }
            if (result != null) {
                variableMap.remove(tClass.getName());
            } else {
                result = getVariable(tClass, name, desc, variableMap, supports);
            }
            if (type != null) {
                result.setType(type);
            }
            if (ProgramConstant.PARAM.equals(result.getType())) {
                variableMap.put(result.getCode(), result);
            } else {
                supports.put(result.getCode(), result);
            }
        }
    }

    public Variable getVariable(Class tClass, String name, String desc, Map<String, Variable> variableMap, Map<String, Variable> supports) {
        List<Field> fields = new ArrayList<>(Arrays.asList(tClass.getDeclaredFields()));
        Class m = tClass;
        while (m.getSuperclass() != null) {
            fields.addAll(Arrays.asList(m.getSuperclass().getDeclaredFields()));
            m = m.getSuperclass();
        }
        Variable script = new Variable();
        script.setCode(tClass.getName());
        script.setType("object");
        if (tClass.getAnnotation(Program.class) != null) {
            Program program = (Program) tClass.getAnnotation(Program.class);
            script.setName(program.name());
            script.setDesc(program.desc());
        } else {
            script.setName(name);
            script.setDesc(desc);
        }
        List<SupportMethod> supportMethods = new ArrayList<>();
        for (Field field : fields) {
            SupportMethod supportMethod = new SupportMethod();
            supportMethod.setCode(field.getName());
            SupportParam supportParam = new SupportParam();
            Program program = field.getAnnotation(Program.class);
            String fieldCode = null;
            String fieldName = null;
            String fieldDesc = null;
            String fieldType = null;
            boolean required = false;
            if (program != null) {
                fieldCode = program.code();
                fieldName = program.name();
                fieldDesc = program.desc();
                fieldType = program.type();
                required = program.required();
            } else {
                continue;
            }

            if (ProgramConstant.MAP.equals(fieldType) || ProgramConstant.LIST.equals(fieldType)) {
                try {
                    ParameterizedTypeImpl type = (ParameterizedTypeImpl) field.getGenericType();
                    if (type.getActualTypeArguments() != null) {
                        for (Type t : type.getActualTypeArguments()) {
                            if (!t.getTypeName().contains("java.lang")) {
                                String sonName = null;
                                String sonDesc = null;
                                Class sonClass = Class.forName(t.getTypeName());
                                if (sonClass.getAnnotation(Program.class) != null) {
                                    Program sonProgram = (Program) sonClass.getAnnotation(Program.class);
                                    sonName = sonProgram.name();
                                    sonDesc = sonProgram.desc();
                                } else {
                                    sonName = fieldName;
                                    if (fieldName.endsWith("s")) {
                                        sonName = fieldName.substring(0, fieldName.length() - 1);
                                    }
                                    int index = fieldDesc.indexOf("数组");
                                    sonDesc = fieldDesc;
                                    if (index > 0) {
                                        sonDesc = fieldDesc.substring(0, index);
                                    }
                                }
                                if (!variableMap.containsKey(fieldCode) && !variableMap.containsKey(sonClass.getName()) && !supports.containsKey(fieldCode) && !supports.containsKey(sonClass.getName())) {
                                    Variable son = getVariable(sonClass, sonName, sonDesc, variableMap, supports);
                                    if (son != null) {
                                        variableMap.put(son.getName(), son);
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {

                }
            }
            if (ProgramConstant.OBJECT.equals(fieldType)) {
                Class sonClass = field.getType();
                if (!variableMap.containsKey(fieldCode) && !variableMap.containsKey(sonClass.getName()) && !supports.containsKey(fieldCode) && !supports.containsKey(sonClass.getName())) {
                    Variable t = getVariable(field.getType(), fieldName, fieldDesc, variableMap, supports);
                    if (t != null) {
                        variableMap.put(t.getCode(), t);
                    }
                }
            }
            supportParam.setCode(fieldCode);
            supportParam.setName(fieldName);
            supportParam.setDesc(fieldDesc);
            supportParam.setType(fieldType);
            supportParam.setIsRequired(required);

            supportMethod.setName(field.getName());
            supportMethod.setReturnParam(supportParam);
            supportMethod.setDesc(fieldDesc);
            supportMethod.setType(ProgramConstant.PROPERTY);
            supportMethods.add(supportMethod);
        }
        script.setSupportMethods(supportMethods);
        return script;
    }


    public static void main(String[] args) {

    }
}
