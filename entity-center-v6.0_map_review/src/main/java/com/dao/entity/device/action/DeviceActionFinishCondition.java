package com.dao.entity.device.action;

import com.dao.entity.device.connect.PLCAddressOperateType;
import lombok.Data;

@Data
public class DeviceActionFinishCondition {
    private PLCAddressOperateType operateType;//一般是读
    private String plcId;
    private int address;//地址
    private int quantity = 1;//数量
    private int slaveId = 1;//设备id
    private Integer location;//目标位数
    private Integer targetValue;//目标值 0或1
    private Integer currentValue;//目标值 0或1
    private String commandHex;
    private String identifier;
}
