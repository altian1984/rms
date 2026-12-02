package com.dao.traffic;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.common.BaseEntity;
import com.dao.entity.path.TaskStatus;
import com.dao.matrixMap.entity.Cell;
import com.dao.task.entity.TaskBuildParam;
import lombok.*;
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
@Getter
@Setter
@EqualsAndHashCode(of = {"taskId","step","customCode"}, callSuper = false)
@ToString
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "pathActionTaskIndexs", def = "{siteId : 1, endTime : -1 }"),
                @CompoundIndex(name = "taskIdIndex", def = "{taskId : 1}"),
                @CompoundIndex(name = "updateTimeIndex", def = "{updateTime : 1}")
        })
@Document(collection = "DaoPathActionTask")
public class PathActionTask extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Program(code = "id",name = "id",desc = "任务id")
    private String id;

    @Program(code = "siteId",name = "siteId",desc = "区域id",type = ProgramConstant.INTEGER)
    private Integer siteId;

    @Program(code = "cbsSolutionId",name = "cbsSolutionId",desc = "cbs解决方案id")
    private String cbsSolutionId;

    private String clusterIndex;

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

    private long trafficPriority;

    // orderId
    @Program(code = "taskStepId",name = "taskStepId",desc = "子任务id")
    private String taskStepId;

    @Program(code = "taskStatus",name = "taskStatus",desc = "任务状态")
    private TaskStatus taskStatus;

    @Program(code = "matrixMapId",name = "matrixMapId",desc = "地图id")
    private String matrixMapId;

    private String routeMap;

    @Program(code = "currentCell",name = "currentCell",desc = "小车当前点位详情",type = ProgramConstant.OBJECT)
    private Cell currentCell;

    private Integer currentAngle;

    private Integer maxLockDistance;

    //任务路径点位
    @Program(code = "orderNodes",name = "orderNodes",desc = "任务路径点位信息",type = ProgramConstant.LIST)
    private List<OrderNode> orderNodes;//基准路径不会改变，判断需要分支路径，那么替换完后的路径发送给rcs

    //任务路径线
    @Program(code = "orderEdges",name = "orderEdges",desc = "任务路径路线信息",type = ProgramConstant.LIST)
    private List<OrderEdge> orderEdges;//基准路径不会改变，判断需要分支路径，那么替换完后的路径发送给rcs

    private Map<String, List<OrderNode>> branchOrderNodes; //某个点定义了分支协议，一旦前面点被其他点锁住，就需要当前点路径替换位支路径

    private Map<String, List<OrderEdge>> branchOrderEdges; //某个点定义了分支协议，一旦前面点被其他点锁住，就需要当前点路径替换位支路径

    @Program(code = "priority",name = "priority",desc = "任务优先级",type = ProgramConstant.INTEGER)
    private Integer priority;

    private Integer startIndex;

    private Integer startActionIndex;

    private Integer endIndex;

    private Integer endActionIndex;

    private Integer batchIndex;

    /**
     * 下发次数
     */
    private Integer orderUpdateId;

    private long lastSendTime;

    /**
     * 到达当前点的时间
     */
    private Long arriveCurrentCellTime;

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

    private boolean adapterReloadPath = false;

    @Program(code = "mapScopeCode",name = "mapScopeCode",desc = "任务开始路线code")
    private String mapScopeCode;

    @Program(code = "targetScopeCode",name = "targetScopeCode",desc = "任务目标路线code")
    private String targetScopeCode;

    private long reExecuteTime;
    private Integer reExecuteSequence;

    private String skipReason;

    private boolean sendForLogin = false;

    //是否强制取消任务
    private boolean isForce = false;

    private boolean needSendLock = true;

    @Transient
    private String buildFailedKey;

    @Transient
    private List<TaskBuildParam> taskBuildParams;

    private  String startAreaCode;
    private  String targetAreaCode;

    private boolean changePathCanUse = false;

    //todo 添加动作路径，当前对象没有则直接赋予，有则根据index替换
    public void setNodeAndEdge(List<OrderNode> orderNodes,List<OrderEdge> orderEdges){

    }

    public void refreshIndex(){
        this.startIndex = null;
        this.startActionIndex = null;
        this.endIndex = null;
        this.endActionIndex = null;
    }
}

