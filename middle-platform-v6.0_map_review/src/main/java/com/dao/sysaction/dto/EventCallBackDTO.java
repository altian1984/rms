package com.dao.sysaction.dto;

import lombok.Data;

import java.util.Map;

@Data
public class EventCallBackDTO {
    private String vehicleCode;

    private String vehicleModel;

    private String taskId;

    private String loadCode;

    private String loadType;

    private Map<String, Object> otherInfo;

}
