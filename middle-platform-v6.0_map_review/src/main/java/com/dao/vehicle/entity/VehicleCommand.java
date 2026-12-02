package com.dao.vehicle.entity;

import lombok.Data;

@Data
public class VehicleCommand {
    private Byte commandCode;
    private Short commandParameter;
    private String rawCommandHex;
    private int siteId;
    private String token;
    private String clusterIndex;
    private Long msgId;
    private String vehicleCode;
    private String msgType;
}
