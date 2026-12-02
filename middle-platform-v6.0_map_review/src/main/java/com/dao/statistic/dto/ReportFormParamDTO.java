package com.dao.statistic.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @date 2019/07/05
 */
@Data
public class ReportFormParamDTO {

    private Integer siteId;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startDate;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endDate;

    private String datePattern;

    private List<String> dimensionality;

    private List<Map<String,List<String>>> filters;
}
