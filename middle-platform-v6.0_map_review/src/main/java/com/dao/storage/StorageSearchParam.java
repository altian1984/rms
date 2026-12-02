package com.dao.storage;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.common.SearchPageParam;
import com.dao.common.exception.RMSException;
import com.dao.entity.storage.StorageType;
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
public class StorageSearchParam extends SearchPageParam {


    private String id;
    private String storageTempCode;
    private Integer siteId;

    private StorageType storageType;//储位类型

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTimeEnd;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (!StringUtils.isEmpty(id)) {
            c1.and("id").is(id);
        }
        if (!StringUtils.isEmpty(storageTempCode)) {
            c1.and("storageTempCode").is(storageTempCode);
        }
        if (!StringUtils.isEmpty(storageType)) {
            c1.and("storageType").is(storageType);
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
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        query.with(sort);
        query.addCriteria(c1);
        return query;
    }
}
