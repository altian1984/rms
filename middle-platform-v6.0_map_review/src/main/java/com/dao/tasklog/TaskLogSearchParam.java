package com.dao.tasklog;

import com.dao.common.SearchPageParam;
import com.dao.common.exception.RMSException;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author qianl
 * @description:
 * @date 2022/05/07
 */
@Data
public class TaskLogSearchParam extends SearchPageParam {


    //任务Id
    private String taskId;
    //小车id
    private String vehicleCode;
    //设备id
    private String deviceId;
    //充电桩id
    private String chargerId;
    //siteId
    private Integer siteId;
//    //日志记录类型 系统的任务或者小车的错误
//    private LogType logType;

    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    private LogLevel logLevel;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (!StringUtils.isEmpty(vehicleCode)) {
            c1.and("vehicleCode").is(vehicleCode);
        }
        if (!StringUtils.isEmpty(taskId)) {
            c1.and("taskId").is(taskId);
        }
        if (!StringUtils.isEmpty(deviceId)) {
            c1.and("deviceId").is(deviceId);
        }
        if (!StringUtils.isEmpty(chargerId)) {
            c1.and("chargerId").is(chargerId);
        }
        if (!StringUtils.isEmpty(siteId)) {
            c1.and("siteId").is(siteId);
        }
//        if (!StringUtils.isEmpty(logType)) {
//            c1.and("logType").is(logType);
//        }
        if(logLevel != null){
            c1.and("logLevel").is(logLevel);
        }
        if (createTimeStart != null && createTimeEnd != null) {
            c1.and("createTime").gte(createTimeStart).lte(createTimeEnd);
        }else if(createTimeStart != null){
            c1.and("createTime").gte(createTimeStart);
        }else if (createTimeEnd != null) {
            c1.and("createTime").lte(createTimeEnd);
        }


        List<Sort.Order> orders = new ArrayList<Sort.Order>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        query.with(sort);
        query.addCriteria(c1);
        return query;
    }
}
