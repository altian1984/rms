package com.dao.station;

import com.dao.entity.path.TaskStatus;
import com.dao.interceptor.UserThreadLocalManager;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoStationTask")
public class StationTask {

    @Id
    private String id;

    private Integer siteId;

    private String orderId;

    private String customOrderCode;

    private String stationCode;

    private String stationName;

    private String appointVehicleUniqueId;

    private String loadCode;

    private String loadType;

    @Transient
    private String loadTypeName;

    private Integer loadAngle;

    private Boolean loadIsFull;

    //载具来源
    private List<String> sourceCode;

    private String sourceType;

    private List<String> targetCode;

    private String targetType;

    private Map<String,Object> params;

    private Map<String,String> taskIds;

    private Integer currentStep;

    private boolean isExecute = false;

    private TaskStatus status;

    private Boolean buildFlag;

    private Integer priority;

    private Boolean sourceFromLoad = true;

    private String arriveTaskId;

    //使用的排队点
    private String waitCell;

    private String lastWaitCell;

    //默认null 0-到站 1-出站 2-排队
    private Integer arriveStation;

    private String stopLocation;

    private Long createTime = System.currentTimeMillis();

    private String createUser = UserThreadLocalManager.getUserName();

    private Long updateTime;

    private String updateUser;

    public void setStatus(TaskStatus taskStatus){
        this.status = taskStatus;
        this.updateTime = System.currentTimeMillis();
        this.updateUser = UserThreadLocalManager.getUserName();
    }
}