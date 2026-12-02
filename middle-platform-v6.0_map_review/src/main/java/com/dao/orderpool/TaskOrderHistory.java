package com.dao.orderpool;

import com.dao.entity.path.TaskStatus;
import com.dao.interceptor.UserThreadLocalManager;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "orderCodeIndex", def = "{orderCode : 1}")
        })
@Document(collection = "DaoTaskOrderHistory")
public class TaskOrderHistory {

    /**
     * 订单唯一ID
     */
    @Id
    private String id;

    private Integer siteId;

    //订单编号
    private String orderCode;

    //关联订单
    private String relationOrderCode;

    private String loadCode;

    private String loadType;

    private Integer loadAngle;

    @Transient
    private String loadTypeName;

    private Float loadFullEfficiency;

    private String source;

    private String sourceType;

    private String target;

    private String targetType;

    //订单项目,比如希音等
    private String orderItem;

    //搬运自定义任务
    private String customTaskCode;

    //批次号
    private Long batchNumber;

    //
    private Long batchSortNumber;

    //进站顺序
    private Integer arrivalSequence;

    //依赖批次
    private Long relationBatchNumber;

    //任务参数
    //private List<Map<String,Object>> params;

    private TaskStatus status;

    private List<String> taskIds;

    private Long orderEndTime;

    private Integer priority = 5;

    private Integer currentStep = 0;

    private boolean isExecute = false;

    private Long score;

    private Long createTime = System.currentTimeMillis();

    private String createUser = UserThreadLocalManager.getUserName();

    private Long updateTime;

    private String updateUser;

    private Long operateTime;

    private String operator;

    @Transient
    private String prepareFailedReason;

    private String prepareFailedKey;

    private List<String> prepareFailedParams;

    private List<String> waitOrderLocation;

    private String appointVehicle;

    //请求参数
    private Object requestParams;

    private Map<String,Object> additional;

    public void setStatus(TaskStatus taskStatus){
        this.status = taskStatus;
        this.updateTime = System.currentTimeMillis();
        this.updateUser = UserThreadLocalManager.getUserName();
    }
}
