package com.dao.device.dto;

import com.dao.entity.device.connect.PLCAddressType;
import com.dao.entity.device.connect.PLCGroupType;
import lombok.Data;

@Data
public class PLCAddressInfoDTO {

    private String plcId;

    private String plcCode;

    private String addressName;

    private String deviceId;

    private PLCGroupType type;

    private Integer address;

    private Integer slaveId = 1;

    private Integer currentValue;//当前值

    private PLCAddressType addressType;

//    private List<PLCAddress> currentAddress; //前端读值
}
