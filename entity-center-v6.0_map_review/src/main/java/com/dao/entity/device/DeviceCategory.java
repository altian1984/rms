package com.dao.entity.device;

import com.dao.entity.device.action.DeviceAction;
import com.dao.entity.device.connect.ConnectionType;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;


@Document(collection = "DaoDeviceCategory")
@Data
public class DeviceCategory {
    @Id
    private String id;

    private Integer siteId;
    //设备类型code
    private String code;
    //设备类型名称
    private String name;
    //前端翻译
    private String translateName;

    private String translateDesc;
    //描述
    private String desc;
    //是否只读 默认false
    private boolean isReadOnly = false;
    //设备支持的动作
    private List<DeviceAction> supportActions;

    private String deviceAdapterType;

    private ConnectionType connectType;
}
