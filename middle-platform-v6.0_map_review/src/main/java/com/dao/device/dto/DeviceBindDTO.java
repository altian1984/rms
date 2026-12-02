package com.dao.device.dto;

import com.dao.entity.device.connect.LocationType;
import lombok.Data;

@Data
public class DeviceBindDTO {
    private String deviceCode;
    private String deviceCategory;
    private LocationType locationType;
    private String deviceLocation;
    private Integer siteId;
}
