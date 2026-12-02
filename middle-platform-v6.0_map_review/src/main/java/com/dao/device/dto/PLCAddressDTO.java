package com.dao.device.dto;

import com.dao.entity.device.connect.PLCAddressType;
import lombok.Data;

@Data
public class PLCAddressDTO {
    String plcId;
    Integer address;
    Integer slaveId;
    String addressName;
    PLCAddressType addressType;
}
