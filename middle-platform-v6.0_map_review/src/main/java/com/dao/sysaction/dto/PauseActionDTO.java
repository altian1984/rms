package com.dao.sysaction.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PauseActionDTO {

    private String key;
    /**
     * 小车唯一Id
     */
    private String vehicleUniqueId;
    /**
     * 开始触发暂停事件的时间
     */
    private long taskTime;
    /**
     * 需要暂停的时间
     */
    private long pauseTime;

    /**
     * 系统动作code
     */
    private String sysActionCode;

    /**
     * 是否暂停结束
     */
    private Boolean isPauseEnd = false;
}
