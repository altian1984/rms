package com.dao.charger.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/**
 * @author wangrifeng
 * @description: 闲时时间段
 * @date 2020/05/19
 */
@Data
public class IdleHoursQuantumDTO {

    @DateTimeFormat(pattern = DateUtil.HOUR_MINUTE_PATTERN)
    @JsonFormat(pattern = DateUtil.HOUR_MINUTE_PATTERN)
    private LocalTime startTime;

    @DateTimeFormat(pattern = DateUtil.HOUR_MINUTE_PATTERN)
    @JsonFormat(pattern = DateUtil.HOUR_MINUTE_PATTERN)
    private LocalTime endTime;

    private List<DayOfWeek> weeks;

}
