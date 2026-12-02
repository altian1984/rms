package com.dao.common.log;
import lombok.Data;

@Data
public class LogBaseDTO {
    private String warehouseId;
    private Integer siteId;
    private String userId;
    private String appName;
    private String pathOfClass;
    private String methodName;
    private String trackingId;
    private String callTime;
    private String desc;
    private String exceptionStackTrace;
    private String vehicleCode;
}
