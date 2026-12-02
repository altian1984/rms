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

/**
 * @author qianl
 * @description:
 * @date 2022/6/9
 */
@Data
public class LoadSearchParam extends SearchPageParam {


    private String loadCode;;
    private String loadSpecificationCode;
    private String loadType;
    private Integer siteId;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (!StringUtils.isEmpty(loadCode)) {
            c1.and("loadCode").is(loadCode);
        }
        if (!StringUtils.isEmpty(loadSpecificationCode)) {
            c1.and("loadSpecificationCode").is(loadSpecificationCode);
        }
        if (!StringUtils.isEmpty(siteId)) {
            c1.and("siteId").is(siteId);
        }
        if (createTimeStart != null && createTimeEnd != null) {
            c1.and("createTime").gte(createTimeStart).lte(createTimeEnd);
        }else if(createTimeStart != null){
            c1.and("createTime").gte(createTimeStart);
        }else if (createTimeEnd != null) {
            c1.and("createTime").lte(createTimeEnd);
        }
        List<Sort.Order> orders = new ArrayList<Sort.Order>();
        orders.add(new Sort.Order(Sort.Direction.ASC, "loadCode"));
        Sort sort = Sort.by(orders);
        query.with(sort);
        query.addCriteria(c1);
        return query;
    }
}
