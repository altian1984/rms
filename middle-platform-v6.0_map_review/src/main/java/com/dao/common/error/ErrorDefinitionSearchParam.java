package com.dao.common.error;

import com.dao.common.SearchPageParam;
import com.dao.entity.error.ErrorLevel;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;

import java.util.Date;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-06-18 15:26
 */
@Data
public class ErrorDefinitionSearchParam extends SearchPageParam {

    private Integer siteId;

    private String errorName;

    private String errorCode;

    private ErrorLevel level;

    private String errorType;

    private String adapterType;

    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private Date createTimeStart;

    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private Date createTimeEnd;

    public Query buildQueryByPage() {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (!StringUtils.isEmpty(errorName)) {
            c1.and("errorName").is(errorName);
        }
        if (!StringUtils.isEmpty(errorCode)) {
            c1.and("errorCode").is(errorCode);
        }
        if (!StringUtils.isEmpty(errorType)) {
            c1.and("errorType").is(errorType);
        }
        if (level != null) {
            c1.and("level").is(level);
        }
        if (getCreateTimeStart() != null && getCreateTimeEnd() != null) {
            c1.and("createTime").gte(getCreateTimeStart()).lte(getCreateTimeEnd());
        }
        if (adapterType != null) {
            c1.and("adapterType").is(adapterType);
        }

        query.addCriteria(c1);
        return query;
    }

    public Query buildQueryByList() {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (!StringUtils.isEmpty(errorName)) {
            c1.and("errorName").is(errorName);
        }
        if (!StringUtils.isEmpty(errorCode)) {
            c1.and("errorCode").is(errorCode);
        }
        if (!StringUtils.isEmpty(errorType)) {
            c1.and("errorType").is(errorType);
        }
        if (level != null) {
            c1.and("level").is(level);
        }
        if (getCreateTimeStart() != null && getCreateTimeEnd() != null) {
            c1.and("createTime").gte(getCreateTimeStart()).lte(getCreateTimeEnd());
        }
        if (adapterType != null) {
            c1.and("adapterType").is(adapterType);
        }
        query.addCriteria(c1);
        return query;
    }
}
