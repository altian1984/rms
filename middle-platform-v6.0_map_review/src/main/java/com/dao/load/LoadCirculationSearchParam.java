package com.dao.load;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.common.SearchPageParam;
import com.dao.common.exception.RMSException;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * @author qianl
 * @description:
 * @date 2022/6/9
 */
@Data
public class LoadCirculationSearchParam extends SearchPageParam {


    //关联任务id
    private String taskId;
    //小车id
    private String vehicleCode;
    //小车类型
    private String vehicleType;
    //来源货位code
    private String sourceCode;
    //目标code
    private String targetCode;

    private Integer siteId;

    private String loadCode;

    private LoadLocationType sourceType;

    private LoadLocationType targetType;

    private String loadType;

    private String createdByUser;
    //运单号
    private String orderCode;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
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
        if (!StringUtils.isEmpty(sourceCode)) {
//            c1.and("sourceCode").is(sourceCode);
            Pattern pattern=Pattern.compile("^.*"+sourceCode+".*$", Pattern.CASE_INSENSITIVE);
            c1.and("sourceCode").regex(pattern);
        }
        if (!StringUtils.isEmpty(targetCode)) {
//            c1.and("targetCode").is(targetCode);
            Pattern pattern=Pattern.compile("^.*"+targetCode+".*$", Pattern.CASE_INSENSITIVE);
            c1.and("targetCode").regex(pattern);
        }
        if (!StringUtils.isEmpty(siteId)) {
            c1.and("siteId").is(siteId);
        }
        if (!StringUtils.isEmpty(loadCode)) {
            c1.and("loadCode").is(loadCode);
        }
        if (!StringUtils.isEmpty(loadType)) {
            c1.and("loadType").is(loadType);
        }
        if (!StringUtils.isEmpty(orderCode)) {
            c1.and("orderCode").is(orderCode);
        }
        if (sourceType!=null) {
            c1.and("sourceType").is(sourceType.toString());
        }
        if (targetType!=null) {
            c1.and("targetType").is(targetType.toString());
        }
        if (!StringUtils.isEmpty(createdByUser)) {
            c1.and("createdByUser").is(createdByUser);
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
