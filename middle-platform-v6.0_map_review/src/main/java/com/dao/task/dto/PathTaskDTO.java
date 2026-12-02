package com.dao.task.dto;

import com.dao.common.Program;
import com.dao.common.ProgramConstant;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.common.BaseEntity;
import com.dao.entity.path.TaskStatus;
import com.dao.matrixMap.entity.Cell;
import com.dao.task.entity.TaskBuildParam;
import com.dao.traffic.PathActionTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author：Alex Tian
 * @date: 2020/3/20
 * 路径动作任务
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PathTaskDTO extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Program(code = "id",name = "id",desc = "任务id")
    private String id;

    @Program(code = "siteId",name = "siteId",desc = "区域id",type = ProgramConstant.INTEGER)
    private Integer siteId;


    @Program(code = "vehicleCode",name = "vehicleCode",desc = "小车编码")
    private String vehicleCode;

    @Program(code = "vehicleUniqueId",name = "vehicleUniqueId",desc = "小车唯一id")
    private String vehicleUniqueId;

    @Program(code = "vehicleModel",name = "vehicleModel",desc = "小车模版code")
    private String vehicleModel;

    @Program(code = "vehicleType",name = "vehicleType",desc = "小车类型code")
    private String vehicleType;

    @Program(code = "taskId",name = "taskId",desc = "任务id")
    private String taskId;

    @Program(code = "step",name = "step",desc = "任务步骤",type = ProgramConstant.INTEGER)
    private Integer step;

    @Program(code = "customCode",name = "customCode",desc = "任务模版code")
    private String customCode;

    @Program(code = "customName",name = "customName",desc = "任务模版名称")
    private String customName;

    private String paramKey;

    // orderId
    @Program(code = "taskStepId",name = "taskStepId",desc = "子任务id")
    private String taskStepId;

    @Program(code = "taskStatus",name = "taskStatus",desc = "任务状态")
    private TaskStatus taskStatus;

    @Program(code = "matrixMapId",name = "matrixMapId",desc = "地图id")
    private String matrixMapId;

    private String routeMap;

    @Program(code = "priority",name = "priority",desc = "任务优先级",type = ProgramConstant.INTEGER)
    private Integer priority;

    @Program(code = "targetLocationId",name = "targetLocationId",desc = "任务目标点位")
    private String targetLocationId;

    @Program(code = "targetAngle",name = "targetAngle",desc = "任务目标小车角度",type = ProgramConstant.INTEGER)
    private Integer targetAngle;

    private List<String> goods;

    @Program(code = "taskType",name = "taskType",desc = "任务类型")
    private String taskType;

    /**
     * 结束时间
     */
    @Program(code = "endTime",name = "endTime",desc = "子任务结束时间",type = ProgramConstant.INTEGER)
    private long endTime;

    /**
     * 开始时间
     */
    @Program(code = "startTime",name = "startTime",desc = "子任务开始时间",type = ProgramConstant.INTEGER)
    private long startTime;

    @Program(code = "mapScopeCode",name = "mapScopeCode",desc = "任务开始路线code")
    private String mapScopeCode;

    @Program(code = "targetScopeCode",name = "targetScopeCode",desc = "任务目标路线code")
    private String targetScopeCode;



    public PathTaskDTO(PathActionTask pathActionTask){
        this.siteId = pathActionTask.getSiteId();
        this.vehicleCode = pathActionTask.getVehicleCode();
        this.vehicleModel = pathActionTask.getVehicleModel();
        this.vehicleType = pathActionTask.getVehicleType();
        this.vehicleUniqueId = pathActionTask.getVehicleUniqueId();
        this.taskId = pathActionTask.getTaskId();
        this.step = pathActionTask.getStep();
        this.customCode = pathActionTask.getCustomCode();
        this.customName = pathActionTask.getCustomName();
        this.paramKey = pathActionTask.getParamKey();
        this.taskStepId = pathActionTask.getTaskStepId();
        this.taskStatus = pathActionTask.getTaskStatus();
        this.taskType = pathActionTask.getTaskType();
        this.matrixMapId = pathActionTask.getMatrixMapId();
        this.routeMap = pathActionTask.getRouteMap();
        this.priority = pathActionTask.getPriority();
        this.targetLocationId = pathActionTask.getTargetLocationId();
        this.targetAngle = pathActionTask.getTargetAngle();
        this.startTime = pathActionTask.getStartTime();
        this.endTime = pathActionTask.getEndTime();
        this.mapScopeCode = pathActionTask.getMapScopeCode();
        this.targetScopeCode = pathActionTask.getTargetScopeCode();
    }

    public PathActionTask covertPathActionTask(){
        PathActionTask pathActionTask = new PathActionTask();
        pathActionTask.setSiteId(this.siteId);
        pathActionTask.setVehicleCode(this.vehicleCode);
        pathActionTask.setVehicleModel(this.vehicleModel);
        pathActionTask.setVehicleType(this.vehicleType);
        pathActionTask.setVehicleUniqueId(this.vehicleUniqueId);
        pathActionTask.setTaskId(this.taskId);
        pathActionTask.setStep(this.step);
        pathActionTask.setCustomCode(this.customCode);
        pathActionTask.setCustomName(this.customName);
        pathActionTask.setParamKey(this.paramKey);
        pathActionTask.setTaskStepId(this.taskStepId);
        pathActionTask.setTaskStatus(this.taskStatus);
        pathActionTask.setTaskType(this.taskType);
        pathActionTask.setMatrixMapId(this.matrixMapId);
        pathActionTask.setRouteMap(this.routeMap);
        pathActionTask.setPriority(this.priority);
        pathActionTask.setTargetLocationId(this.targetLocationId);
        pathActionTask.setTargetAngle(this.targetAngle);
        pathActionTask.setStartTime(this.startTime);
        pathActionTask.setEndTime(this.endTime);
        pathActionTask.setMapScopeCode(this.mapScopeCode);
        pathActionTask.setTargetScopeCode(this.targetScopeCode);
        return pathActionTask;
    }

}

