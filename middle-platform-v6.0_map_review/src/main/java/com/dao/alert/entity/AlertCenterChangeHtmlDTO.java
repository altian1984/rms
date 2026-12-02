package com.dao.alert.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author qianl
 * @description:
 * @date 2021/12/28
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AlertCenterChangeHtmlDTO {

    /**
     * 告警中心新问题数量
     */
    private Integer errorCountNumber;

    /**
     * 是否有新的错误
     */
    private Boolean hasNewError;

    /**
     * 告警信息
     */
    private AlertCenter alertCenter;
}
