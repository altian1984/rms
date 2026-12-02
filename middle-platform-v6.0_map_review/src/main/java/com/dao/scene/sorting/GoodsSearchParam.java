package com.dao.scene.sorting;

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
@Data
public class GoodsSearchParam extends SearchPageParam {
    private Integer siteId;

    private String goodsCode;

    private String deliveryPort;

    private String rollerType;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (!StringUtils.isEmpty(goodsCode)) {
            c1.and("goodsCode").is(goodsCode);
        }
        if (!StringUtils.isEmpty(deliveryPort)) {
            c1.and("deliveryPort").is(deliveryPort);
        }
        if (!StringUtils.isEmpty(rollerType)) {
            c1.and("rollerType").is(rollerType);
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
//        orders.add(new Sort.Order(Sort.Direction.ASC, "loadCode"));
//        Sort sort = Sort.by(orders);
//        query.with(sort);
        query.addCriteria(c1);
        return query;
    }

}
