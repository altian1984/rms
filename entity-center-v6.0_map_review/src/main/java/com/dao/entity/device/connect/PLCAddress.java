package com.dao.entity.device.connect;

import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.util.List;

@Data
public class PLCAddress {
    //modbus-tcp
    private Integer address;
    private PLCAddressType type;
    private String addressName;
    private Integer slaveId = 1;
    private Integer currentValue;//当前值
    //upc_ua
    private String identifier; //标识符 "local.device.x1"
    private Integer nameSpaceIndex; //索引表示 默认2
    //s7
    private List<Integer> intValues;
    private Integer dbNumber;

}
