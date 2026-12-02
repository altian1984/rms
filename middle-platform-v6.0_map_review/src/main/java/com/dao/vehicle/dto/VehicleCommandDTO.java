package com.dao.vehicle.dto;

import lombok.Data;

@Data
public class VehicleCommandDTO {
    private Byte commandCode;
    private Short commandParameter;
    private String rawCommandHex;
    private String vehicleModel;
    private int siteId;
    private String token;
    private String clusterIndex;
    private Long msgId;
    private String vehicleCode;
    private String msgType;
}
