package com.dao.alert.entity;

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
 * @date 2021/12/27
 */
@Data
public class AlertCenterSearchParam extends SearchPageParam {


    //任务Id
    private String taskId;
    //小车id
    private String vehicleCode;
    //小车类型
    private String vehicleType;
    //siteId
    private Integer siteId;

    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (!StringUtils.isEmpty(vehicleCode)) {
            c1.and("vehicleCode").is(vehicleCode);
        }
        if (!StringUtils.isEmpty(vehicleType)) {
            c1.and("vehicleType").is(vehicleType);
        }
        if (!StringUtils.isEmpty(taskId)) {
            c1.and("taskId").is(taskId);
        }
        if (!StringUtils.isEmpty(siteId)) {
            c1.and("siteId").is(siteId);
        }

        c1.and("isDismissed").is(false);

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
