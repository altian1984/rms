package com.dao.sso.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.common.ResultCode;
import com.dao.common.SearchPageParam;
import com.dao.common.exception.RMSException;
import com.dao.translate.MessageConstant;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * @author：wangrifeng
 * @date: 2020/8/4
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LogSearchParam extends SearchPageParam {

    private String username;
    private String module;
    private String operation;
    private String status;
    private Integer siteId;
    private String url;
    private String trackId;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;
    private String order;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria criteria = new Criteria();

        if (siteId == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        } else {
            criteria.and("siteId").is(siteId);
        }
        if (!StringUtils.isEmpty(username)) {
            Pattern pattern=Pattern.compile("^.*"+username+".*$", Pattern.CASE_INSENSITIVE);
            criteria.and("username").regex(pattern);
        }
        if (!StringUtils.isEmpty(module)) {
            criteria.and("module").is(module);
        }
        if (!StringUtils.isEmpty(operation)) {
            Pattern pattern=Pattern.compile("^.*"+operation+".*$", Pattern.CASE_INSENSITIVE);

            criteria.and("operation").regex(pattern);
        }
        if (!StringUtils.isEmpty(status)) {
            criteria.and("status").is(status);
        }
        if (!StringUtils.isEmpty(url)) {
            Pattern pattern=Pattern.compile("^.*"+url+".*$", Pattern.CASE_INSENSITIVE);

            criteria.and("url").regex(pattern);
        }
        if (!StringUtils.isEmpty(trackId)) {
            Pattern pattern=Pattern.compile("^.*"+trackId+".*$", Pattern.CASE_INSENSITIVE);

            criteria.and("trackId").regex(pattern);
        }

        if (startTime != null && endTime != null) {
            criteria.and("createtime").gte(startTime).lte(endTime);
        }else if(startTime != null){
            criteria.and("createtime").gte(startTime);
        }else if (endTime != null) {
            criteria.and("createtime").lte(endTime);
        }

        List<Sort.Order> orders = new ArrayList<>();
        if(StringUtils.isEmpty(order) || order.equals("DESC")){
            orders.add(new Sort.Order(Sort.Direction.DESC, "createtime"));
        }else{
            orders.add(new Sort.Order(Sort.Direction.ASC, "createtime"));
        }
        Sort sort = Sort.by(orders);
        query.with(sort);
        query.addCriteria(criteria);
        return query;
    }
}
