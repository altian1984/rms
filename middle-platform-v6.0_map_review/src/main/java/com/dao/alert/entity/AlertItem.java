package com.dao.alert.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.time.LocalDateTime;

@Data
public class AlertItem {

    String alertCode; // 告警code

    String alertCount; // 告警次数

    AlertItemType alertItemType;// 硬件，系统

    AlertItemLevel alertItemLevel; // 告警等级 WARN . ERROR

    String alertNameI18NKey; //告警名称国际化key

    String alertContentI18NKey;//告警内容国际化key

    String alertAdviceI18NKey;

    Boolean isDismissed = false; //告警是否解除

    @Transient
    Boolean isPush;


    /**
     * 错误内容中的填充参数
     */
    private Object[] arguments;

    Integer cellId;

    String locationId;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    LocalDateTime createTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    LocalDateTime updateTime;

}
