package com.dao.task.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.common.ResultCode;
import com.dao.common.SearchPageParam;
import com.dao.common.exception.RMSException;
import com.dao.entity.path.TaskStatus;
import com.dao.translate.MessageConstant;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Created by Theo Zhang on 2019/1/25.
 */
@Data
public class VehicleTaskSearchParam extends SearchPageParam {

    private Integer siteId;

    private String vehicleCode;

    private String vehicleType;

    private List<TaskStatus> taskStatus;

    private List<String> vehicleTaskType;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    private String taskId;

    private String loadCode;

    private String targetLocationId;

    private String customName;

    private String customCode;

    private String customTaskCode;

    private String customOrderCode;

    private String loadType;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTimeEnd;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (siteId == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        } else {
            c1.and("siteId").is(siteId);
        }
        if (getCreateTimeStart() != null && getCreateTimeEnd() != null) {
            c1.and("createTime").gte(getCreateTimeStart()).lte(getCreateTimeEnd());
        }
        if (getUpdateTimeStart() != null && getUpdateTimeEnd() != null){
            c1.and("updateTime").gte(getUpdateTimeStart()).lte(getUpdateTimeEnd());
        }
        if (!StringUtils.isEmpty(vehicleCode)) {
            c1.and("currentVehicleCode").is(vehicleCode);
        }
        if (!CollectionUtils.isEmpty(taskStatus)) {
            c1.and("taskStatus").in(taskStatus);
        }
        if (!StringUtils.isEmpty(customName)){
            c1.and("customName").is(customName);
        }

        if (!StringUtils.isEmpty(customCode)){
            c1.and("customCode").is(customCode);
        }

        if (!StringUtils.isEmpty(customTaskCode)){
//            c1.and("customTaskCode").is(customTaskCode);
            c1.and("customTaskCode").regex(".*" + customTaskCode + ".*");
        }

        if (!CollectionUtils.isEmpty(vehicleTaskType)) {
            c1.and("vehicleTaskType").in(vehicleTaskType);
        }

        if (!StringUtils.isEmpty(taskId)){
            c1.and("taskId").is(taskId);
        }
        if (!StringUtils.isEmpty(vehicleType)){
            c1.and("vehicleType").is(vehicleType);
        }
        if (!StringUtils.isEmpty(loadCode)){
            c1.and("loads").is(loadCode);
        }
        if (targetLocationId != null){
            c1.and("targetLocationIds").in(targetLocationId);
        }

        if (!StringUtils.isEmpty(customOrderCode)){
            //c1.and("customOrderCode").is(customOrderCode);
            c1.and("customOrderCode").regex(".*" + customOrderCode + ".*");
        }

        if (!StringUtils.isEmpty(loadType)){
            c1.and("loadType").is(loadType);
        }
        query.addCriteria(c1);
        return query;
    }
}
