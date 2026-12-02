package com.dao.device.dto;

import com.dao.entity.device.action.DeviceAction;
import lombok.Data;

import java.util.List;

@Data
public class DeviceActionUpdateDTO {
    private List<DeviceAction> deviceActionList;
    private List<String> indexList;
    private String deviceId;
    private String plcId;
}
