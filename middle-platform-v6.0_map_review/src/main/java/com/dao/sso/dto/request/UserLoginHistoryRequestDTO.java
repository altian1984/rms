package com.dao.sso.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.common.dto.PageParamBaseDTO;
import com.dao.util.DateUtil;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author：wangrifeng
 * @date: 2020/8/13
 */
@Data
public class UserLoginHistoryRequestDTO extends PageParamBaseDTO {

    /**
     * 用户名
     */
    private String username;

    /**
     * 类型
     */
    private String type;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;
}
