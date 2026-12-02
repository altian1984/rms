package com.dao.entity.device.action;

import com.dao.entity.device.connect.PLCAddressOperateType;
import com.dao.entity.device.connect.PLCOperationInfo;
import lombok.Data;

import java.util.List;

@Data
public class DeviceActionOperateFlow {
    private String code;
    private String data; // js代码块数据
    private DeviceActionFlowType type;
    private List<PLCOperationInfo> details;
    private PLCAddressOperateType operateType;
}
