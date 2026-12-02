package com.dao.orderpool;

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
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by Theo Zhang on 2019/1/25.
 */
@Data
public class TaskOrderSearchParam extends SearchPageParam {

    private Integer siteId;

    private List<TaskStatus> taskStatus;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    private String id;

    private String orderCode;

    private String loadCode;

    private String loadType;

    private String sourceCode;

    private String sourceType;

    private String targetCode;

    private String targetType;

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
        if (!CollectionUtils.isEmpty(taskStatus)) {
            c1.and("status").in(taskStatus);
        }else{
            taskStatus = new ArrayList<>();
            taskStatus.add(TaskStatus.Error);
            taskStatus.add(TaskStatus.Finished);
            taskStatus.add(TaskStatus.Cancelled);
            c1.and("status").in(taskStatus);
        }
        if (getCreateTimeStart() != null && getCreateTimeEnd() != null) {
            c1.and("createTime").gte(createTimeStart.toInstant(ZoneOffset.of("+8")).toEpochMilli()).lte(createTimeEnd.toInstant(ZoneOffset.of("+8")).toEpochMilli());
        }
        if (!StringUtils.isEmpty(id)){
            c1.and("id").is(id);
        }
        if (!StringUtils.isEmpty(orderCode)){
            //c1.and("orderCode").is(orderCode);
            c1.and("orderCode").regex(".*" + orderCode + ".*");
        }
        if (!StringUtils.isEmpty(loadCode)){
            c1.and("loadCode").is(loadCode);
        }
        if (!StringUtils.isEmpty(loadType)){
            c1.and("loadType").is(loadType);
        }
        if (sourceCode != null){
            c1.and("source").is(sourceCode);
        }
        if (sourceType != null){
            c1.and("sourceType").is(sourceType);
        }
        if (targetCode != null){
            c1.and("target").is(targetCode);
        }
        if (targetType != null){
            c1.and("targetType").is(targetType);
        }

        if (getUpdateTimeStart() != null && getUpdateTimeEnd() != null){
            c1.and("updateTime").gte(updateTimeStart.toInstant(ZoneOffset.of("+8"))).lte(updateTimeEnd.toInstant(ZoneOffset.of("+8")));
        }
        query.addCriteria(c1);
        return query;
    }
}
