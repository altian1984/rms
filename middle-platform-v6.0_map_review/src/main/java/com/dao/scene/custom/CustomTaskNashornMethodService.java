package com.dao.scene.custom;

import com.dao.common.ProgramConstant;
import com.dao.common.lock.LockLoadParam;
import com.dao.common.lock.LockStorageParam;
import com.dao.common.lock.LockTargetLocationParam;
import com.dao.common.Program;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.load.Load;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Layout;
import com.dao.memory.CommonSiteMemory;
import com.dao.program.*;
import com.dao.scene.custom.dto.CustomTaskParserParam;
import com.dao.task.TaskPathService;
import com.dao.task.dto.BuildPathActionParam;
import com.dao.task.dto.BuildPathParam;
import com.dao.task.dto.MapScopeParam;
import com.dao.task.entity.TaskBaseStrategyValue;
import com.dao.traffic.PathActionTask;

import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import sun.reflect.generics.reflectiveObjects.ParameterizedTypeImpl;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.*;

@Slf4j
@Component(Constant.PROGRAM_NASHORN+"CUSTOMTASK")
public class CustomTaskNashornMethodService implements NashornParamsAndMethodService {
    @Override
    public List<SupportParam> getParams() {
        return null;
    }

    @Override
    public List<SupportMethod> getMethods() {
        Method[] methods = VehicleInfo.class.getDeclaredMethods();
        Variable script = new Variable();
        script.setCode("vehicleInfo");
        script.setName("vi");
        script.setType("object");
        script.setDesc("小车详情");
        List<SupportMethod> supportMethods = new ArrayList<>();
        for(Method method : methods){
            if(method.getName().contains("get")){
                SupportMethod supportMethod = new SupportMethod();
                supportMethod.setCode(method.getName());
                supportMethod.setName(method.getName());
                SupportParam supportParam = new SupportParam();
                String code = method.getName().replace("get","");
                code = Character.toLowerCase(code.charAt(0)) + code.substring(1);
                supportParam.setCode(code);
                if(method.getName().contains("Container")){
                    supportParam.setType(ProgramConstant.LIST);
                    supportParam.setDesc("container数组");
                }else{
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
        Map<String,Variable> params = new HashMap<>();
        Map<String,Variable> supports = new HashMap<>();
        Variable requestParams = new Variable();
        requestParams.setCode(CustomTaskParserParam.requestParams);
        requestParams.setName(CustomTaskParserParam.requestParams);
        requestParams.setType(ProgramConstant.MAP);
        requestParams.setDesc("任务请求参数");
        supports.put(requestParams.getCode(),requestParams);

        Variable taskParams = new Variable();
        taskParams.setCode(CustomTaskParserParam.taskParams);
        taskParams.setName(CustomTaskParserParam.taskParams);
        taskParams.setType(ProgramConstant.MAP);
        taskParams.setDesc("任务可用参数");
        supports.put(taskParams.getCode(),taskParams);

        getSupport(VehicleInfo.class, CustomTaskParserParam.vehicle,"小车详情",params,supports,null);

        getSupport(Load.class,CustomTaskParserParam.load,"载具详情",params,supports,ProgramConstant.PARAM);

        getSupport(Storage.class,CustomTaskParserParam.storage,"储位详情",params,supports,ProgramConstant.PARAM);


        Variable loads = new Variable();
        loads.setCode(CustomTaskParserParam.loads);
        loads.setName(CustomTaskParserParam.loads);
        loads.setType(ProgramConstant.LIST);
        loads.setDesc("load数组");
        supports.put(loads.getCode(),loads);

        Variable storages = new Variable();
        storages.setCode(CustomTaskParserParam.storages);
        storages.setName(CustomTaskParserParam.storages);
        storages.setType(ProgramConstant.LIST);
        storages.setDesc("storage数组");
        supports.put(storages.getCode(),storages);

        Variable memory = new Variable();
        memory.setCode(CommonSiteMemory.class.getName());
        memory.setName(CustomTaskParserParam.memory);
        memory.setType("object");
        memory.setDesc("内存方法");
        List<SupportMethod> memorySupports = new ArrayList<>();

        SupportMethod taskTryLockTargetLocation = new SupportMethod();
        taskTryLockTargetLocation.setCode("taskTryLockTargetLocation");
        taskTryLockTargetLocation.setName("taskTryLockTargetLocation");
        taskTryLockTargetLocation.setDesc("任务尝试锁目标点锁");
        SupportParam lockParam = new SupportParam();
        lockParam.setCode("lockTargetLocationParam");
        lockParam.setDesc("lockTargetLocationParam");
        lockParam.setType(ProgramConstant.OBJECT);
        lockParam.setName("lockTargetLocationParam");
        taskTryLockTargetLocation.setNeedParams(Arrays.asList(lockParam));
        taskTryLockTargetLocation.setReturnParam(lockParam);
        taskTryLockTargetLocation.setType(ProgramConstant.FUNCTION);
        memorySupports.add(taskTryLockTargetLocation);

        SupportMethod taskTryLockTargetLocations = new SupportMethod();
        taskTryLockTargetLocations.setCode("taskTryLockTargetLocations");
        taskTryLockTargetLocations.setName("taskTryLockTargetLocations");
        taskTryLockTargetLocations.setDesc("批量任务尝试锁目标点锁");
        SupportParam lockParams = new SupportParam();
        lockParams.setCode("lockTargetLocationParam");
        lockParams.setDesc("lockTargetLocationParam数组");
        lockParams.setType(ProgramConstant.OBJECT);
        lockParams.setName("lockTargetLocationParam");
        taskTryLockTargetLocations.setNeedParams(Arrays.asList(lockParams));
        taskTryLockTargetLocations.setReturnParam(lockParams);
        taskTryLockTargetLocations.setType(ProgramConstant.FUNCTION);
        memorySupports.add(taskTryLockTargetLocations);

        SupportMethod taskTryLockLoad = new SupportMethod();
        taskTryLockLoad.setCode("taskTryLockLoad");
        taskTryLockLoad.setName("taskTryLockLoad");
        taskTryLockLoad.setDesc("任务尝试锁载具锁");
        SupportParam lockLoadParam = new SupportParam();
        lockLoadParam.setCode("lockLoadParam");
        lockLoadParam.setDesc("lockLoadParam");
        lockLoadParam.setType(ProgramConstant.OBJECT);
        lockLoadParam.setName("lockLoadParam");
        taskTryLockLoad.setNeedParams(Arrays.asList(lockLoadParam));
        taskTryLockLoad.setReturnParam(lockLoadParam);
        taskTryLockLoad.setType(ProgramConstant.FUNCTION);
        memorySupports.add(taskTryLockLoad);

        SupportMethod taskTryLockLoads = new SupportMethod();
        taskTryLockLoads.setCode("taskTryLockLoads");
        taskTryLockLoads.setName("taskTryLockLoads");
        taskTryLockLoads.setDesc("批量任务尝试锁载具锁");
        SupportParam lockLoadParams = new SupportParam();
        lockLoadParams.setCode("lockLoadParam");
        lockLoadParams.setDesc("lockLoadParam数组");
        lockLoadParams.setType(ProgramConstant.OBJECT);
        lockLoadParams.setName("lockLoadParam");
        taskTryLockLoads.setNeedParams(Arrays.asList(lockLoadParams));
        taskTryLockLoads.setReturnParam(lockLoadParams);
        taskTryLockLoads.setType(ProgramConstant.FUNCTION);
        memorySupports.add(taskTryLockLoads);

        SupportMethod taskTryLockStorage = new SupportMethod();
        taskTryLockStorage.setCode("taskTryLockStorage");
        taskTryLockStorage.setName("taskTryLockStorage");
        taskTryLockStorage.setDesc("任务尝试锁储位锁");
        SupportParam lockStorageParam = new SupportParam();
        lockStorageParam.setCode("lockStorageParam");
        lockStorageParam.setDesc("lockStorageParam");
        lockStorageParam.setType(ProgramConstant.OBJECT);
        lockStorageParam.setName("lockStorageParam");
        taskTryLockStorage.setNeedParams(Arrays.asList(lockStorageParam));
        taskTryLockStorage.setReturnParam(lockStorageParam);
        taskTryLockStorage.setType(ProgramConstant.FUNCTION);
        memorySupports.add(taskTryLockStorage);

        SupportMethod taskTryLockStorages = new SupportMethod();
        taskTryLockStorages.setCode("taskTryLockStorages");
        taskTryLockStorages.setName("taskTryLockStorages");
        taskTryLockStorages.setDesc("批量任务尝试锁储位锁");
        SupportParam lockStorageParams = new SupportParam();
        lockStorageParams.setCode("lockStorageParam");
        lockStorageParams.setDesc("lockStorageParam数组");
        lockStorageParams.setType(ProgramConstant.OBJECT);
        lockStorageParams.setName("lockStorageParam");
        taskTryLockStorages.setNeedParams(Arrays.asList(lockStorageParams));
        taskTryLockStorages.setReturnParam(lockStorageParams);
        taskTryLockStorages.setType(ProgramConstant.FUNCTION);
        memorySupports.add(taskTryLockStorages);

        SupportMethod unlockTargetLocation = new SupportMethod();
        unlockTargetLocation.setCode("unlockTargetLocationLockedByTask");
        unlockTargetLocation.setName("unlockTargetLocationLockedByTask");
        unlockTargetLocation.setDesc("解除任务目标锁");
        SupportParam unlockLocation = new SupportParam();
        unlockLocation.setCode("locationId");
        unlockLocation.setDesc("locationId");
        unlockLocation.setType(ProgramConstant.STRING);
        unlockLocation.setName("locationId");
        SupportParam unlockTask = new SupportParam();
        unlockTask.setCode("taskId");
        unlockTask.setDesc("taskId");
        unlockTask.setType(ProgramConstant.STRING);
        unlockTask.setName("taskId");
        unlockTargetLocation.setNeedParams(Arrays.asList(unlockLocation,unlockTask));
        SupportParam returnFlag = new SupportParam();
        returnFlag.setCode("returnFlag");
        returnFlag.setDesc("returnFlag");
        returnFlag.setType(ProgramConstant.BOOLEAN);
        returnFlag.setName("returnFlag");
        unlockTargetLocation.setReturnParam(returnFlag);
        unlockTargetLocation.setType(ProgramConstant.FUNCTION);
        memorySupports.add(unlockTargetLocation);

        SupportMethod unlockLoad = new SupportMethod();
        unlockLoad.setCode("unLockLoadByTaskId");
        unlockLoad.setName("unLockLoadByTaskId");
        unlockLoad.setDesc("解除任务载具锁");
        SupportParam unlockLoadCode = new SupportParam();
        unlockLoadCode.setCode("loadCode");
        unlockLoadCode.setDesc("loadCode");
        unlockLoadCode.setType(ProgramConstant.STRING);
        unlockLoadCode.setName("loadCode");
        SupportParam unlockLoadType = new SupportParam();
        unlockLoadType.setCode("loadType");
        unlockLoadType.setDesc("loadType");
        unlockLoadType.setType(ProgramConstant.STRING);
        unlockLoadType.setName("loadType");
        unlockLoad.setNeedParams(Arrays.asList(unlockLoadCode,unlockLoadType,unlockTask));
        unlockLoad.setReturnParam(returnFlag);
        unlockLoad.setType(ProgramConstant.FUNCTION);
        memorySupports.add(unlockLoad);

        SupportMethod unlockStorage = new SupportMethod();
        unlockStorage.setCode("unlockTaskStorage");
        unlockStorage.setName("unlockTaskStorage");
        unlockStorage.setDesc("解除任务储位锁");
        SupportParam unlockStorageCode = new SupportParam();
        unlockStorageCode.setCode("storageCode");
        unlockStorageCode.setDesc("storageCode");
        unlockStorageCode.setType(ProgramConstant.STRING);
        unlockStorageCode.setName("storageCode");
        SupportParam unlockStorageType = new SupportParam();
        unlockStorageType.setCode("storageType");
        unlockStorageType.setDesc("storageType");
        unlockStorageType.setType(ProgramConstant.STRING);
        unlockStorageType.setName("storageType");
        unlockStorage.setNeedParams(Arrays.asList(unlockStorageCode,unlockStorageType,unlockTask));
        unlockStorage.setReturnParam(returnFlag);
        unlockStorage.setType(ProgramConstant.FUNCTION);
        memorySupports.add(unlockStorage);

        memory.setSupportMethods(memorySupports);
        supports.put(memory.getCode(),memory);

        getSupport(LockTargetLocationParam.class,"lockTargetLocationParam","任务目标锁json",params,supports,ProgramConstant.PARAM);

        getSupport(LockLoadParam.class,"lockLoadParam","任务载具锁json",params,supports,ProgramConstant.PARAM);

        getSupport(LockStorageParam.class,"lockStorageParam","任务储位锁json",params,supports,ProgramConstant.PARAM);

        getSupport(PathActionTask.class,CustomTaskParserParam.pathAction,"任务内容",params,supports,null);

        getSupport(VehicleNoChangeDTO.class,CustomTaskParserParam.nochange,"小车任务重算详情",params,supports,null);

        getSupport(Layout.class,CustomTaskParserParam.map,"地图",params,supports,null);

        getSupport(BuildPathParam.class,"buildPathParam","小车计算任务路径参数",params,supports,ProgramConstant.PARAM);

        getSupport(AStarPathDTO.class,"aStarPathDTO","小车计算任务路径结果",params,supports,ProgramConstant.PARAM);

        getSupport(MapScopeParam.class,"mapScopeParam","任务使用的地图路线参数",params,supports,ProgramConstant.PARAM);

        getSupport(BuildPathActionParam.class,"buildPathActionParam","build小车任务动作参数",params,supports,ProgramConstant.PARAM);

        Variable path = new Variable();
        path.setCode(TaskPathService.class.getName());
        path.setName(CustomTaskParserParam.pathApi);
        path.setType("object");
        path.setDesc("任务路径方法");
        List<SupportMethod> pathSupports = new ArrayList<>();

        SupportMethod getMapScopeCode = new SupportMethod();
        getMapScopeCode.setCode("getMapScopeCode");
        getMapScopeCode.setName("getMapScopeCode");
        getMapScopeCode.setDesc("获取地图路线");
        SupportParam getMapScopeCodeParam = new SupportParam();
        getMapScopeCodeParam.setCode("mapScopeParam");
        getMapScopeCodeParam.setDesc("mapScopeParam");
        getMapScopeCodeParam.setType(ProgramConstant.OBJECT);
        getMapScopeCodeParam.setName("mapScopeParam");
        getMapScopeCode.setNeedParams(Arrays.asList(getMapScopeCodeParam));
        SupportParam scopeCode = new SupportParam();
        scopeCode.setCode("mapScopeCode");
        scopeCode.setDesc("mapScopeCode");
        scopeCode.setType(ProgramConstant.STRING);
        scopeCode.setName("mapScopeCode");
        getMapScopeCode.setReturnParam(scopeCode);
        getMapScopeCode.setType(ProgramConstant.FUNCTION);
        pathSupports.add(getMapScopeCode);

        SupportMethod getPaths = new SupportMethod();
        getPaths.setCode("getPaths");
        getPaths.setName("getPaths");
        getPaths.setDesc("小车计算任务路径");
        SupportParam buildPathParam = new SupportParam();
        buildPathParam.setCode("buildPathParam");
        buildPathParam.setDesc("buildPathParam");
        buildPathParam.setType(ProgramConstant.OBJECT);
        buildPathParam.setName("buildPathParam");
        getPaths.setNeedParams(Arrays.asList(buildPathParam));
        SupportParam aStarPathDTO = new SupportParam();
        aStarPathDTO.setCode("aStarPathDTO");
        aStarPathDTO.setDesc("aStarPathDTO");
        aStarPathDTO.setType(ProgramConstant.OBJECT);
        aStarPathDTO.setName("aStarPathDTO");
        getPaths.setReturnParam(aStarPathDTO);
        getPaths.setType(ProgramConstant.FUNCTION);
        pathSupports.add(getPaths);

        SupportMethod buildPathAction = new SupportMethod();
        buildPathAction.setCode("buildPathAction");
        buildPathAction.setName("buildPathAction");
        buildPathAction.setDesc("build小车任务动作");
        SupportParam buildPathActionParam = new SupportParam();
        buildPathActionParam.setCode("buildPathActionParam");
        buildPathActionParam.setDesc("buildPathActionParam");
        buildPathActionParam.setType(ProgramConstant.OBJECT);
        buildPathActionParam.setName("buildPathActionParam");
        buildPathAction.setNeedParams(Arrays.asList(buildPathActionParam));
        SupportParam pathAction = new SupportParam();
        pathAction.setCode("pathAction");
        pathAction.setDesc("pathAction");
        pathAction.setType(ProgramConstant.OBJECT);
        pathAction.setName("pathAction");
        buildPathAction.setReturnParam(pathAction);
        buildPathAction.setType(ProgramConstant.FUNCTION);
        pathSupports.add(buildPathAction);

        SupportMethod buildPathJoint = new SupportMethod();
        buildPathJoint.setCode("buildPathJoint");
        buildPathJoint.setName("buildPathJoint");
        buildPathJoint.setDesc("拼接路径动作");
        SupportParam buildPathJointParam = new SupportParam();
        buildPathJointParam.setCode("buildPathJointParam");
        buildPathJointParam.setDesc("buildPathJointParam");
        buildPathJointParam.setType(ProgramConstant.OBJECT);
        buildPathJointParam.setName("buildPathJointParam");
        buildPathJoint.setNeedParams(Arrays.asList(buildPathJointParam));
        buildPathJoint.setReturnParam(pathAction);
        buildPathJoint.setType(ProgramConstant.FUNCTION);
        pathSupports.add(buildPathJoint);

        SupportMethod getVehicleAction = new SupportMethod();
        getVehicleAction.setCode("getVehicleAction");
        getVehicleAction.setName("getVehicleAction");
        getVehicleAction.setDesc("获取动作");
        SupportParam action = new SupportParam();
        action.setCode("action");
        action.setDesc("action");
        action.setType(ProgramConstant.OBJECT);
        action.setName("action");
        getVehicleAction.setNeedParams(Arrays.asList(action));
        getVehicleAction.setReturnParam(pathAction);
        getVehicleAction.setType(ProgramConstant.FUNCTION);
        pathSupports.add(getVehicleAction);

        path.setSupportMethods(pathSupports);
        supports.put(path.getCode(),path);



        paramAndMethodDTO.setSupports(supports.values());
        paramAndMethodDTO.setParams(params.values());
        return paramAndMethodDTO;
    }

    public void getSupport(Class tClass, String name, String desc, Map<String,Variable> variableMap,Map<String,Variable> supports,String type){
        if(!supports.containsKey(tClass.getName()) && !supports.containsKey(name)){
            Variable result = variableMap.get(tClass.getName());
            if(result == null){
                result = variableMap.get(name);
            }
            if(result != null){
                variableMap.remove(tClass.getName());
            }else{
                result = getVariable(tClass,name,desc,variableMap,supports);
            }
            if(type != null){
                result.setType(type);
            }
            if(ProgramConstant.PARAM.equals(result.getType())){
                variableMap.put(result.getCode(),result);
            }else{
                supports.put(result.getCode(),result);
            }
        }
    }

    public Variable getVariable(Class tClass, String name, String desc, Map<String,Variable> variableMap,Map<String,Variable> supports){
        List<Field> fields = new ArrayList<>(Arrays.asList(tClass.getDeclaredFields()));
        Class m = tClass;
        while (m.getSuperclass() != null){
            fields.addAll(Arrays.asList(m.getSuperclass().getDeclaredFields()));
            m = m.getSuperclass();
        }
        Variable script = new Variable();
        script.setCode(tClass.getName());
        script.setType("object");
        if(tClass.getAnnotation(Program.class) != null){
            Program program = (Program) tClass.getAnnotation(Program.class);
            script.setName(program.name());
            script.setDesc(program.desc());
        }else{
            script.setName(name);
            script.setDesc(desc);
        }
        List<SupportMethod> supportMethods = new ArrayList<>();
        for(Field field : fields){
            SupportMethod supportMethod = new SupportMethod();
            supportMethod.setCode(field.getName());
            SupportParam supportParam = new SupportParam();
            Program program = field.getAnnotation(Program.class);
            String fieldCode = null;
            String fieldName = null;
            String fieldDesc = null;
            String fieldType = null;
            boolean required = false;
            if(program != null){
                fieldCode = program.code();
                fieldName = program.name();
                fieldDesc = program.desc();
                fieldType = program.type();
                required = program.required();
            }else{
                continue;
            }

            if(ProgramConstant.MAP.equals(fieldType) || ProgramConstant.LIST.equals(fieldType)){
                try {
                    ParameterizedTypeImpl type = (ParameterizedTypeImpl)field.getGenericType();
                    if(type.getActualTypeArguments() != null){
                        for(Type t : type.getActualTypeArguments()){
                            if(!t.getTypeName().contains("java.lang")){
                                String sonName = null;
                                String sonDesc = null;
                                Class sonClass = Class.forName(t.getTypeName());
                                if(sonClass.getAnnotation(Program.class) != null){
                                    Program sonProgram = (Program) sonClass.getAnnotation(Program.class);
                                    sonName = sonProgram.name();
                                    sonDesc = sonProgram.desc();
                                }else{
                                    sonName = fieldName;
                                    if(fieldName.endsWith("s")){
                                        sonName = fieldName.substring(0,fieldName.length()-1);
                                    }
                                    int index = fieldDesc.indexOf("数组");
                                    sonDesc = fieldDesc;
                                    if(index > 0){
                                        sonDesc = fieldDesc.substring(0,index);
                                    }
                                }
                                if(!variableMap.containsKey(fieldCode) && !variableMap.containsKey(sonClass.getName()) && !supports.containsKey(fieldCode) && !supports.containsKey(sonClass.getName())){
                                    Variable son = getVariable(sonClass,sonName,sonDesc,variableMap,supports);
                                    if(son != null){
                                        variableMap.put(son.getName(),son);
                                    }
                                }
                            }
                        }
                    }
                }catch (Exception e){

                }
            }
            if(ProgramConstant.OBJECT.equals(fieldType)){
                Class sonClass = field.getType();
                if(!variableMap.containsKey(fieldCode) && !variableMap.containsKey(sonClass.getName()) && !supports.containsKey(fieldCode) && !supports.containsKey(sonClass.getName())){
                    Variable t = getVariable(field.getType(),fieldName,fieldDesc,variableMap,supports);
                    if(t != null){
                        variableMap.put(t.getCode(),t);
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
        CustomTaskNashornMethodService customTaskNashornMethodService = new CustomTaskNashornMethodService();
//        Map<String,Variable> variableMap = new HashMap<>();
//        Variable variable = customTaskNashornMethodService.getVariable(VehicleInfo.class,"aStarPathDTO","小车计算任务路径结果",variableMap,new HashMap<>());
//        variableMap.put(variable.getCode(),variable);
        ParamAndMethodDTO paramAndMethodDTO = customTaskNashornMethodService.getParamAndMethod();
        Map<String, TaskBaseStrategyValue> taskBaseStrategyValueMap = SpringUtil.getApplicationContext().getBeansOfType(TaskBaseStrategyValue.class);

        for(TaskBaseStrategyValue taskBaseStrategyValue : taskBaseStrategyValueMap.values()){
            System.out.println(customTaskNashornMethodService.getVariable(taskBaseStrategyValue.getClass(),"s","s",new HashMap<>(),new HashMap<>()));
        }

        System.out.println();
    }
}
