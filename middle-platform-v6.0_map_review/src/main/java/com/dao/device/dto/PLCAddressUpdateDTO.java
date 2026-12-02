package com.dao.device.dto;

import lombok.Data;

@Data
public class PLCAddressUpdateDTO {
    private String plcId;
    private Integer address;
    private Integer value;//当前值 0或1
    private String identifier;//opc_ua
}
