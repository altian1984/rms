package com.dao.alert.entity;

import lombok.Data;

import java.util.Map;

@Data
public class AlertDetail {

    String vehicleCode;

    String taskId;
    // String 为 错误的 code + locationId
    Map<String,AlertItem> alertItemMap;

}