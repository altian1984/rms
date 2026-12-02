package com.dao.traffic.estop;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.common.dto.PageParamBaseDTO;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/02/12
 */

@Data
public class EStopPageParamDTO extends PageParamBaseDTO {

    /**
     * 急停编码
     */
    private String code;

    /**
     * 操作人
     */
    private String operator;

    /**
     * 查询起始时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 查询终止时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @DateTimeFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

}
