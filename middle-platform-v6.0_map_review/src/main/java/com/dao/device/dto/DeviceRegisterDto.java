package com.dao.device.dto;

import com.dao.entity.device.action.DeviceAction;
import com.dao.entity.device.connect.ConnectionType;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class DeviceRegisterDto {

    private String id;
    //设备Id
    private String deviceCode;
    //设备名称
    private String deviceName;
    //设备描述
    private String deviceDescription;
    //连接方式
    private ConnectionType connectionType;
    //设备类型
    private String deviceTypeCode;
    //设备类型单独配置信息标识
    private String deviceTypeConfigurationCode;
    //设备配置信息
    private Map<String,String> configs;
    //设备类型单独配置信息
//    private ActionConfigurationsEntity actionConfigurationsEntity;

    private List<DeviceAction> deviceActions;

}
