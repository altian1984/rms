package com.dao.translate.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/12
 */
@Data
public class TranslationParamDTO {

    private String appCode;

    private String languageKey;

    private List<String> languageType;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTimeStart;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTimeEnd;

    private List<String> versionList;

    public Query buildQuery() {
        Query query = new Query();
        Criteria criteria = new Criteria();

        if (StringUtils.isNotEmpty(this.appCode)) {
            criteria.and("appCode").is(this.appCode);
        }

        if (StringUtils.isNotEmpty(this.languageKey)) {
            criteria.and("languageKey").is(this.languageKey);
        }
        if (this.updateTimeStart != null) {
            criteria.and("updateTime").gte(updateTimeStart);
        }
        if (this.updateTimeEnd != null) {
            criteria.and("updateTime").lte(updateTimeEnd);
        }
        if (!CollectionUtils.isEmpty(this.versionList)) {
            criteria.and("version").in(versionList);
        }
        query.addCriteria(criteria);

        return query;
    }
}
