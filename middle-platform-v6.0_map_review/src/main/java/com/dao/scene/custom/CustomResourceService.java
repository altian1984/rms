package com.dao.scene.custom;

import com.dao.common.SortType;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.resource.MemberDTO;
import com.dao.entity.storage.Storage;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.entity.CustomLimit;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.scene.custom.entity.ResourceScore;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.TaskLimiter;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskPrepare;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface CustomResourceService {

    /**
     * 获取任务可用载具
     * @param taskLimiters 限流器
     * @param codes 可用载具范围
     * @param vehicleContainers 小车容器
     * @param fetchLoad 取载具动作
     * @param actionCode 任务节点code
     * @param nextActionCode 下一个任务节点code
     * @param needLockStore 是否需要锁载具所在储位
     * @param needLockTarget 是否需要锁载具所在点位
     * @param needLockLoad 是否需要锁载具
     * @param commonSiteMemory site内存
     * @param vehicleTask 任务
     * @param vehicleInfo 小车信息
     * @param memoryNeedLockDTO 当前任务需要锁的资源信息
     * @param replaceParams 替换变换
     * @param appointTarget 当前已有变量
     * @param scopeCode 任务使用的地图路线
     * @param vehicleTaskPrepare 任务使用情况-如果当前任务节点未能获取可用载具，需要将不能使用的原因记录到该参数内
     * @return
     */
    Load getTaskCanUseLoad(List<TaskLimiter> taskLimiters,List<String> codes,List<CustomLoadParam> vehicleContainers,CustomLoadParam fetchLoad,
                           String actionCode,String nextActionCode,String type,String paramType,String currentLocationId,
                           Boolean needLockStore,Boolean needLockTarget,Boolean needLockLoad,
                           CommonSiteMemory commonSiteMemory,VehicleTask vehicleTask,VehicleInfo vehicleInfo,
                           MemoryNeedLockDTO memoryNeedLockDTO,
                           Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare);


    /**
     * 获取任务可用储位
     * @param taskLimiters 限流器
     * @param codes 可用储位范围
     * @param modelType 储位/储位
     * @param vehicleContainers 小车容器
     * @param fetchLoad 取载具动作
     * @param putLoad 放载具动作
     * @param actionCode 任务节点code
     * @param nextActionCode 下一个任务节点code
     * @param target 目标资源
     * @param currentLocationId 小车当前点
     * @param needLockStore 是否需要锁储位
     * @param needLockTarget 是否需要锁储位所在点
     * @param needLockLoad 是否需要锁储位内的载具
     * @param commonSiteMemory site内存
     * @param vehicleTask 任务
     * @param vehicleInfo 小车信息
     * @param memoryNeedLockDTO 当前任务需要锁的资源信息
     * @param replaceParams 替换参数
     * @param appointTarget 当前已有参数
     * @param scopeCode 任务使用的地图路线
     * @param vehicleTaskPrepare 任务使用情况-如果当前任务节点未能获取可用载具，需要将不能使用的原因记录到该参数内
     * @return
     */
    Storage getTaskCanUseStorage(List<TaskLimiter> taskLimiters,
                                 List<String> codes, String modelType,
                                 List<CustomLoadParam> vehicleContainers,
                                 CustomLoadParam fetchLoad, CustomLoadParam putLoad,
                                 String actionCode, String nextActionCode,
                                 AppointResource target, String currentLocationId,
                                 Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad,LoadSpecification loadSpecification,
                                 CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo,
                                 MemoryNeedLockDTO memoryNeedLockDTO,
                                 Map<String,Object> replaceParams, Map<String,Object> appointTarget,
                                 String scopeCode, VehicleTaskPrepare vehicleTaskPrepare);

    /**
     * 获取任务可用位置
     * @param taskLimiters 限流器
     * @param fetchLoad 取载具动作
     * @param putLoad 放载具动作
     * @param containerLoads 小车容器
     * @param codes 可用位置范围
     * @param type 位置/组
     * @param needLockTarget 是否需要锁位置所在点
     * @param needLockStore 是否需要锁位置上的储位
     * @param needLockLoad 是否需要锁位置上的载具
     * @param actionCode 任务节点code
     * @param nextActionCode 下一个任务节点code
     * @param commonSiteMemory site内存
     * @param vehicleTask 任务
     * @param vehicleInfo 小车信息
     * @param currentLocationId 小车当前点
     * @param memoryNeedLockDTO 当前任务需要锁的资源信息
     * @param replaceParams 替换参数
     * @param appointTarget 当前已有参数
     * @param paramType 位置类型-休息点/安全区/旋转点等
     * @param scopeCode 任务使用的地图路线
     * @param vehicleTaskPrepare 任务使用情况-如果当前任务节点未能获取可用载具，需要将不能使用的原因记录到该参数内
     * @return
     */
    String getTaskCanUseLocation(List<TaskLimiter> taskLimiters,CustomLoadParam fetchLoad,CustomLoadParam putLoad,List<CustomLoadParam> containerLoads,
                                 List<String> codes,String type,
                                 Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,LoadSpecification loadSpecification,
                                 String actionCode,String nextActionCode,CommonSiteMemory commonSiteMemory,
                                 VehicleTask vehicleTask,VehicleInfo vehicleInfo,String currentLocationId,MemoryNeedLockDTO memoryNeedLockDTO,
                                 Map<String,Object> replaceParams,Map<String,Object> appointTarget,ParamType paramType,String scopeCode,VehicleTaskPrepare vehicleTaskPrepare);

    /**
     * 计算资源使用分数
     * @param paramType 具体资源分类-载具中的潜伏顶升载具类型/料想类型等
     * @param codes 资源范围
     * @param type 资源类型-载具/储位/点位。。。。
     * @param vehicleType 小车类型
     * @param commonSiteMemory site内存
     * @param currentCell 小车当前点
     * @param computeVehicle
     * @param sortType
     * @return
     */
    List<ResourceScore> computeScore(String paramType, List<String> codes, ParamType type, VehicleType vehicleType, CommonSiteMemory commonSiteMemory, SysCell currentCell, List<CustomLoadParam> loadParams, VehicleInfo vehicleInfo, String scopeCode, String taskId, VehicleTaskPrepare vehicleTaskPrepare, String actionCode, boolean computeVehicle, SortType sortType);

    /**
     * 选择存储方式
     * @param taskLimiters
     * @param actionCode
     * @param nextActionCode
     * @param vehicleContainers
     * @param putLoad
     * @param storages
     * @param commonSiteMemory
     * @param needLockTarget
     * @param needLockStore
     * @param loadSpecification
     * @param taskId
     * @param vehicleTask
     * @param vehicleInfo
     * @param siteId
     * @param memoryNeedLockDTO
     * @param replaceParams
     * @param requestParams
     * @param appointTarget
     * @param scopeCode
     * @param vehicleTaskPrepare
     * @param currentCell
     * @param needBalance
     * @return
     */
    Storage switchStorage(List<TaskLimiter> taskLimiters, String actionCode, String nextActionCode, List<CustomLoadParam> vehicleContainers, CustomLoadParam putLoad,
                          List<String> storages, CommonSiteMemory commonSiteMemory, CustomLimit customLimit,
                          Boolean needLockTarget, Boolean needLockStore, LoadSpecification loadSpecification,
                          String taskId, VehicleTask vehicleTask, VehicleInfo vehicleInfo, Integer siteId, MemoryNeedLockDTO memoryNeedLockDTO,
                          Map<String,Object> replaceParams, Map<String,Object> requestParams, Map<String,Object> appointTarget, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare, SysCell currentCell, boolean needBalance);

    /**
     * 获取载具
     * @param taskLimiters
     * @param loads
     * @param vehicleContainers
     * @param fetchLoad
     * @param actionCode
     * @param nextActionCode
     * @param needLockStore
     * @param needLockTarget
     * @param needLockLoad
     * @param commonSiteMemory
     * @param vehicleTask
     * @param vehicleInfo
     * @param memoryNeedLockDTO
     * @param replaceParams
     * @param appointTarget
     * @param scopeCode
     * @param vehicleTaskPrepare
     * @param currentCell
     * @param needBalance
     * @return
     */
    Load getCanUseLoad(List<TaskLimiter> taskLimiters, List<String> loads, List<CustomLoadParam> vehicleContainers, CustomLoadParam fetchLoad, String actionCode, String nextActionCode, Boolean needLockStore, Boolean needLockTarget, Boolean needLockLoad, CommonSiteMemory commonSiteMemory, VehicleTask vehicleTask, VehicleInfo vehicleInfo, MemoryNeedLockDTO memoryNeedLockDTO, Map<String, Object> replaceParams, Map<String, Object> appointTarget, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare,SysCell currentCell,boolean needBalance);

    /**
     * 获取可用停车区
     * @param taskLimiters
     * @param paramKey
     * @param containerLoads
     * @param fetchLoad
     * @param putLoad
     * @param loadSpecification
     * @param appointTargetMap
     * @param type
     * @param resourceCodes
     * @param targetResource
     * @param currentCell
     * @param vehicleInfo
     * @param vehicleTask
     * @param vehicleTaskPrepare
     * @param commonSiteMemory
     * @param needLockTarget
     * @param needLockStore
     * @param needLockLoad
     * @param memoryNeedLockDTO
     * @param code
     * @param nextActionCode
     * @param name
     * @param stepResource
     * @param stepResourceType
     * @param stepTargetLocation
     * @param stepTargetAngle
     * @param stepTargetLogic
     * @param replaceParams
     * @param appointTarget
     * @param scopeCode
     * @return
     */
    String getCanUseRestLocation(List<TaskLimiter> taskLimiters,String paramKey,List<CustomLoadParam> containerLoads,CustomLoadParam fetchLoad,CustomLoadParam putLoad,LoadSpecification loadSpecification,
                                 Map<String,Object> appointTargetMap,String type,List<String> resourceCodes,AppointResource targetResource,SysCell currentCell,
                                 VehicleInfo vehicleInfo,VehicleTask vehicleTask,VehicleTaskPrepare vehicleTaskPrepare,CommonSiteMemory commonSiteMemory,
                                 Boolean needLockTarget,Boolean needLockStore,Boolean needLockLoad,MemoryNeedLockDTO memoryNeedLockDTO,
                                 String code,String nextActionCode,String name,String stepResource,String stepResourceType,String stepTargetLocation,String stepTargetAngle,String stepTargetLogic,
                                 Map<String,Object> replaceParams,Map<String,Object> appointTarget,String scopeCode);

    /**
     * 获取地面储位的休息区
     * @param vehicleInfo
     * @param vehicleTask
     * @param commonSiteMemory
     * @return
     */
    String getOtherRestLocation(List<TaskLimiter> taskLimiters, CustomLoadParam fetchLoad, CustomLoadParam putLoad, List<CustomLoadParam> containerLoads,
                                List<String> codes, String type,
                                Boolean needLockTarget, Boolean needLockStore, Boolean needLockLoad, LoadSpecification loadSpecification,
                                String actionCode, String nextActionCode, CommonSiteMemory commonSiteMemory,
                                VehicleTask vehicleTask, VehicleInfo vehicleInfo, String currentLocationId, MemoryNeedLockDTO memoryNeedLockDTO,
                                Map<String,Object> replaceParams, Map<String,Object> appointTarget, ParamType paramType, String scopeCode, VehicleTaskPrepare vehicleTaskPrepare);
}
