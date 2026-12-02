package com.dao.vehicle.dto;

import lombok.Data;

import java.util.Map;

@Data
public class VehicleInstantActionDTO {
    private String action;
    private Map<String, String> parameter;
    private String vehicleModel;
    private int siteId;
    private String token;
    private String clusterIndex;
    private Long msgId;
    private String vehicleCode;
    private String msgType;
}
