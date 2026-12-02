package com.dao.vehicle.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.common.ResultCode;
import com.dao.common.SearchPageParam;
import com.dao.common.exception.RMSException;
import com.dao.translate.MessageConstant;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Created by Theo Zhang on 2019/3/15.
 */
@Data
public class VehicleErrorRecordSearchParam extends SearchPageParam {

    private Integer siteId;

    private String vehicleCode;

    private String vehicleModel;

    private String vehicleType;

    private String taskId;

    private Integer step;

    private String errorCode;

    private List<VehicleErrorType> vehicleErrorTypes;

    private Integer lowLevel;

    private Integer highLevel;

    private String type;

    private Map<String, String> header;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria criteria = new Criteria();

        if (siteId == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        } else {
            criteria.and("siteId").is(siteId);
        }
        if (step != null) {
            criteria.and("step").is(step);
        }
        if (!StringUtils.isEmpty(errorCode)) {
            criteria.and("errorCode").is(errorCode);
        }
        if (!CollectionUtils.isEmpty(vehicleErrorTypes)) {
            criteria.and("vehicleErrorType").in(vehicleErrorTypes);
        }
        if (!StringUtils.isEmpty(vehicleCode)) {
            criteria.and("vehicleCode").is(vehicleCode);
        }
        if (!StringUtils.isEmpty(vehicleType)) {
            criteria.and("vehicleType").is(vehicleType);
        }
        if (!StringUtils.isEmpty(taskId)) {
            criteria.and("taskId").is(taskId);
        }
        //判断错误级别
        if (lowLevel != null || highLevel != null) {
            criteria = criteria.and("level");
            if (lowLevel != null) {
                criteria.gte(lowLevel);
            }
            if (highLevel != null) {
                criteria.lte(highLevel);
            }
        }
        if (getCreateTimeStart() != null && getCreateTimeEnd() != null) {
            criteria.and("createTime").gte(getCreateTimeStart()).lte(getCreateTimeEnd());
        }else if(getCreateTimeStart() != null){
            criteria.and("createTime").gte(getCreateTimeStart());
        }else if(getCreateTimeEnd() != null){
            criteria.and("createTime").lte(getCreateTimeEnd());
        }
//        List<Sort.Order> orders = new ArrayList<Sort.Order>();
//        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
//        Sort sort = Sort.by(orders);
//        query.with(sort);
        query.addCriteria(criteria);
        return query;
    }
}
