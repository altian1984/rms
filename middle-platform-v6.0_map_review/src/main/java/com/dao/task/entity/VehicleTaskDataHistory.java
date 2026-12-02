package com.dao.task.entity;

import com.dao.entity.path.TaskStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.CustomGlobalParam;
import com.dao.task.dto.PathTaskDTO;
import com.dao.task.dto.PrepareTaskDTO;
import com.dao.util.CompressionUtil;
import com.dao.util.DateUtil;
import com.dao.util.Util;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.google.gson.reflect.TypeToken;
import lombok.Data;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.IOException;
import java.io.Serializable;
import java.lang.reflect.Type;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Document(collection = "DaoVehicleTaskDataHistory")
@Data
@CompoundIndexes(
        {
                @CompoundIndex(name = "taskDataSearchIndexs", def = "{siteId : 1, updateTime : 1 , taskStatus : 1}"),
                @CompoundIndex(name = "taskDataSearchIndexs1", def = "{siteId : 1, updateTime : 1}")
        })
public class VehicleTaskDataHistory implements Comparable<VehicleTaskDataHistory>, Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务Id
     */
    @Id
    private String taskId;

    //自定义code
    private String customCode;

    private String customName;

    //外部code
    private String customTaskCode;

    /**
     * 客户运单号
     */
    private String customOrderCode;

    /**
     * 区域Id
     */
    private Integer siteId;

    //任务请求参数
    private CustomTaskDTO customTaskDTO;

    /**
     * 维护工具 人工指定Vehicle appointedVehicleUniqueId
     */
    private String appointedVehicleUniqueId;



    /**
     * 当前执行任务的vehicleCode
     */
    private String currentVehicleCode;

    /**
     * 小车类型
     */
    private String vehicleType;

    /**
     * 小车模型
     */
    private String vehicleModel;

    /**
     * 小车名称
     */
    private String vehicleTypeName;

    /**
     * 最终目标点
     */
    private String targetLocationId;


    /**
     * 是否指定了目标点
     */
    private Boolean appointTarget = true;


    /**
     * 可选项，当前任务关联的所需货物或货物地点
     */
    private List<String> loads;

    /**
     * 载具类型,一个任务只可以做一个载具类型的任务
     */
    private String loadType;

    /**
     * 载具名称
     */
    private String loadTypeName;

    /**
     * 货物角度
     */
    private Integer loadAngle;

    /**
     * 站点
     */
    private String station;

    /**
     * 目标方向-有货物则是货物方向，没有货物则是小车方向
     */
    private Integer targetDirection;

    /**
     * 可选项，当前任务关联的充电桩Id
     */
    private String chargerCode;

    /**
     * 充电桩内存id
     */
    private String chargerId;

    /**
     * 是否满充
     */
    private Boolean isFullCharge = false;

    /**
     * 错误原因
     */
    private String errorReason = "";

    /**
     * 总的步骤数
     */
    private Integer totalSteps;

    /**
     * 任务执行状态
     */
    private TaskStatus taskStatus;


    /**
     * 任务开始时间
     */
    private Long startTime;

    /**
     * 任务结束时间
     */
    private Long endTime;


    /**
     * 过期时间
     */
    private Long expiredTimestamp;

    /**
     * 任务优先级
     */
    private Integer jobPriority = 5;

    //批次号
    private Long batchTaskNum;

    //批次内排序
    private Integer batchTaskSortNum;

    //任务组号
    private String totalTaskNum;

    //任务组内排序
    private Integer totalTaskSortNum;

    /**
     * 任务类型
     */
    private String vehicleTaskType;


    /**
     * 子任务
     */
    private Map<Integer,Map<String, PathTaskDTO>> vehicleStepTasks;

    private Map<Integer,Map<String,Boolean>> firstActionFinish;

    private Map<Integer,Map<String,Boolean>> secondActionFinish;

    private List<String> createLink = new ArrayList<>();

    /**
     * 创建用户名
     */
    private String createdByUser = UserThreadLocalManager.getUserName();

    /**
     * 创建时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "vehicleTaskCreateTime", direction = IndexDirection.DESCENDING)
    private LocalDateTime createTime = LocalDateTime.now();

    /**
     * 任务创建的时间戳
     */
    private Long createTimeMilliseconds = System.currentTimeMillis();

    /**
     * 修改用户名
     */
    private String updatedByUser;

    /**
     * 操作用户
     */
    private String operator;

    /**
     * 修改时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "vehicleTaskUpdatetime", direction = IndexDirection.DESCENDING)
    private LocalDateTime updateTime = LocalDateTime.now();

    /**
     * 地图的Scope
     */
    private String mapScopeCode;


    /**
     * 返回区域-可以是区域/点位/组
     */
    private Set<String> backZone;

    /**
     * 任务结束切换下一任务
     */
    private List<AppointResource> nextTarget;

    /**
     * 下一个任务的货物角度
     */
    private Integer nextGoodsAngle;

    /**
     * 任务结束是否回休息点
     */
    private Boolean isBackToRest;

    /**
     * 速度
     */
    private Integer vehicleSpeed;

    /**
     * vehicle 的 clusterIndex
     */
    private String clusterIndex;

    /**
     * 触发器id
     */
    private String triggerId;
    /**
     * 累积尝试次数。
     */
    @Transient
    private Integer triedTimes = 0;


    /**
     * execute阶段最高尝试次数
     */
    @Transient
    private Integer executeMaxTry = 30;

    /**
     * 延迟多少毫秒执行，任务提交时指定，若尝试一次失败，会按此时间延时后尝试, 只用在execute阶段，默认10秒
     */
    @Transient
    private Integer delayMS = 10000;

    /**
     * 累积尝试次数。
     */
    @Transient
    private Long lastExecutedTimestamp;

    /**
     * 下次执行时间戳， 下次执行时间，必须>=nextExecutedTimestamp,如果为空，就不判断
     */
    @Transient
    private Long nextExecuteTimestamp;

    /**
     * 用于工作站记录，任务是否被释放
     */
    private Boolean isReleased;

    /**
     * 锁定的目标点
     */
    private Map<String,List<String>> targetLocationIds = new HashMap<>();

    /**
     * 锁定的存储点
     */
    private Map<String,List<String>> storeCellIds = new HashMap<>();

    /**
     * 节点依赖储位
     */
    private Map<String,List<String>> relyStorages = new HashMap<>();

    /**
     * 锁定的存储点（前段显示用）
     */
    private Map<String,List<String>> storeCellIdsName = new HashMap<>();

    private Map<String,List<String>> loadIds = new HashMap<>();

    /**
     * 任务是否已经执行过
     */
    @Transient
    private Boolean isExecuted = false;


    /**
     * 当前的任务步数
     */
    private Integer currentStepId = 0;

    /**
     * 当前的任务节点
     */
    private String currentActionCode;


    //取

    //放


    private long waitOutLoadTime = 0;

    private String finishWaitTaskId;

    private boolean restAfterCancel = false;

    private String switchTaskId;

    //依赖任务
    private String relationTaskId;

    //依赖任务完成
    private String relationFinishTaskId;

    //依赖任务完成的步骤
    private Integer relationTaskStep;


    /**
     * 等待队列任务不能执行的原因
     */
    @Transient
    private String prepareFailedReason;

    /**
     * 等待队列任务不能执行的原因
     */
    @Transient
    private String prepareFailedReasonKey;

    /**
     * 等待队列任务不能执行的原因
     */
    @Transient
    private List<String> prepareFailedReasonParam;

    @Transient
    private Map<String,VehicleTaskPrepare> vehicleTaskPrepares;

    @Transient
    private Map<String, PrepareTaskDTO> prepareTaskDTOMap = new HashMap<>();

    /**
     * 备注
     */
    private String desc;

    /**
     * 是否强制取消任务
     */
    private Boolean cancelForce = false;

    /**
     * 可以使用的小车范围
     */
    private List<String> canUseVehicles;

    /**
     * 是否使用无组小车
     */
    private Boolean useNoGroupVehicle = true;

    /**
     * 是否允许急停区域行走
     */
    private Boolean emergencyAreaChecked = false;

    /**
     * 使用工作中的小车等待时间
     */
    private Long startWaitVehicleTimeStamp;

    /**
     * 小车等待条件
     */
    private VehicleWaitTask vehicleWaitTask;

    /**
     * 接口请求参数
     */
    private Map<String,Object> requestParams = new HashMap<>();

    /**
     * 任务使用的资源
     */
    private Map<String, Object> actualTarget = new HashMap<>();

    /**
     * 节点拥有资源
     */
    private Map<String, CustomGlobalParam> customGlobalParamMap = new HashMap<>();
    /**
     * 是否立即执行
     */
    private boolean immediately = false;

    //没用到
    private boolean isSimulator = false;

    /**
     * 是否切换过小车
     */
    private Boolean switchVehicle = false;

    /**
     * 上一个任务id
     */
    private String lastTaskId;

    /**
     * 切换任务点位
     */
    private String switchTaskLocation;

    private String item;

    private String taskReport;

    @Transient
    private VehicleTaskReport vehicleTaskReport;

    public VehicleTaskReport getTaskReport(){
        if(taskReport != null){
            Type type = new TypeToken<VehicleTaskReport>(){}.getType();
            try {
                String zip = CompressionUtil.decompress(taskReport);
                return Util.GSON.fromJson(zip,type);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        return null;
    }


    /**
     * 设置错误原因
     *
     * @param errorReason
     * @param args
     */
    public void setErrorReason(String errorReason, Object... args) {
        FormattingTuple ft = MessageFormatter.arrayFormat(errorReason, args);
        this.errorReason = "[" + ft.getMessage() + "]\n" + this.errorReason;
    }

    /**
     * 添加目标点
     *
     * @param locationId
     */
    public void addTargetCellId(String actionCode,String locationId) {
        if (locationId != null) {
            if (targetLocationIds == null) {
                targetLocationIds = new HashMap<>();
            }
            List<String> cells = this.targetLocationIds.get(actionCode);
            if(cells == null){
                cells = new ArrayList<>();
            }
            cells.add(locationId);
            this.targetLocationIds.put(actionCode,cells);
        }
    }

    /**
     * 添加目标点
     *
     * @param targetLocationIds
     */
    public void addAllTargetCellIds(Map<String,List<String>> targetLocationIds) {
        if (targetLocationIds != null) {
            if (this.targetLocationIds == null) {
                this.targetLocationIds = new HashMap<>();
            }
            this.targetLocationIds.putAll(targetLocationIds);
        }
    }

    /**
     * 添加存储点
     *
     * @param storeCode
     */
    public void addStoreCellId(String actionCode,String storeCode) {
        if (storeCode != null) {
            if (storeCellIds == null) {
                storeCellIds = new HashMap<>();
            }
            List<String> stores = this.storeCellIds.get(actionCode);
            if(stores == null){
                stores = new ArrayList<>();
            }
            stores.add(storeCode);
            this.storeCellIds.put(actionCode,stores);
        }
    }

    /**
     * 添加存储点
     *
     * @param storeCellIds
     */
    public void addAllStoreCellIds(Map<String,List<String>> storeCellIds) {
        if (storeCellIds != null) {
            if (this.storeCellIds == null) {
                this.storeCellIds = new HashMap<>();
            }
            this.storeCellIds.putAll(storeCellIds);
        }
    }

    /**
     * 添加依赖存储点
     *
     * @param storages
     */
    public void addAllRelyStorage(Map<String,List<String>> storages) {
        if (storages != null) {
            if (this.relyStorages == null) {
                this.relyStorages = new HashMap<>();
            }
            this.relyStorages.putAll(storages);
        }
    }

    /**
     * 排序,先看是否有指定vehicle,再看任务优先级,再看任务的创建时间
     *
     * @param that
     * @return
     */
    @Override
    public int compareTo(VehicleTaskDataHistory that) {
        if (that == null) {
            return -1;
        }
        if (this.jobPriority == null && that.jobPriority == null) {
            return 0;
        }
        if (this.jobPriority == null) {
            return 1;
        }
        if (that.jobPriority == null) {
            return -1;
        }
        if (this.jobPriority > that.jobPriority) {
            return -1;
        } else if (this.jobPriority.equals(that.jobPriority)) {
            return this.createTime.compareTo(that.createTime);
        } else {
            return 1;
        }
    }

    /**
     * 重置计数等状态
     */
    public void resetPart() {
        triedTimes = 0;
        lastExecutedTimestamp = null;
        isExecuted = false;
        nextExecuteTimestamp = null;
        vehicleTaskPrepares = null;
        updateTime = LocalDateTime.now();
        prepareTaskDTOMap = new HashMap<>();
        if(startTime == null){
            startTime = System.currentTimeMillis();
        }
    }

    public void setUpdatedByUser(String updatedByUser) {
        this.updatedByUser = updatedByUser;
        if (!"system".equals(updatedByUser)) {
            this.operator = updatedByUser;
        }
    }

    public void setTaskId(String taskId){
        if(this.taskId == null){
            this.taskId = taskId;
        }
    }

    public void addLoads(String value){
        if(value == null){
            return;
        }
        if(loads == null){
            loads = new ArrayList<>();
        }
        if(!loads.contains(value)){
            loads.add(value);
        }
    }

    public void addLoads(List<String> value){
        if(value == null){
            return;
        }
        if(loads == null){
            loads = new ArrayList<>();
        }
        List<String> loadIds = value.stream().filter(loadId->!loads.contains(loadId)).collect(Collectors.toList());
        loads.addAll(loadIds);
    }




}
