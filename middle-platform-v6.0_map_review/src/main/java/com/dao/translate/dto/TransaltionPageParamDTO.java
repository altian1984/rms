package com.dao.translate.dto;

import com.dao.common.dto.PageParamBaseDTO;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/12
 */

@Data
public class TransaltionPageParamDTO extends PageParamBaseDTO {

    private String sortField;

    private String sortDirection;

    private String appCode;

    private String languageKey;

    public Query buildQuery() {
        Query query = new Query();
        Criteria criteria = new Criteria();

        if (StringUtils.isNotEmpty(this.appCode)) {
            criteria.and("appCode").is(this.appCode);
        }

        if (StringUtils.isNotEmpty(this.languageKey)) {
            criteria.and("languageKey").is(this.languageKey);
        }

        Sort sort = this.buildSort();
        query.with(sort);
        query.addCriteria(criteria);
        return query;
    }

    public Sort buildSort() {
        List<Sort.Order> orders = new ArrayList<Sort.Order>();
        if (!StringUtils.isEmpty(sortField) && !StringUtils.isEmpty(sortDirection)) {
            Sort.Direction direction = Sort.Direction.DESC;
            if ("ASC".equals(sortDirection)) {
                direction = Sort.Direction.ASC;
            }
            orders.add(new Sort.Order(direction, sortField));
        } else {
            orders.add(new Sort.Order(Sort.Direction.DESC, "createTime"));
        }
        return Sort.by(orders);
    }
}
