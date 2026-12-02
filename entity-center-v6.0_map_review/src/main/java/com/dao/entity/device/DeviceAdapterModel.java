package com.dao.entity.device;

import com.dao.entity.device.connect.ConnectionType;
import lombok.Data;

import java.util.List;

@Data
public class DeviceAdapterModel {
    private String name;
//    private String code;
    private String adapterCode;
    private String description;
    private List<DeviceConnectionParam> connectParams; //连接的属性字段
    private ConnectionType connectType; //连接方式  modbustcp、http、tcp等
    private String connectRole;//client、server 端
    private String port;//如果是服务端需要有 端口号
    private String version;
    private List<DeviceCategory> supportCategory; //支持的设备类型
}
