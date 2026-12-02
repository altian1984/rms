package com.dao.device.dto;

import com.dao.entity.device.connect.ConnectionType;
import lombok.Data;

@Data
public class ModbusExecuteDTO {

    private ConnectionType connectionType;
    private int address;
    private int slaveId;
    private int quantity;
    private int value;
    private String ip;
    private int port;
    private String commPortId;
    private Integer baudRate;
    private Integer flowControlIn;
    private Integer flowControlOut;
    private Integer dataBits;
    private Integer stopBits;
    private Integer parity;
    private int type;// 0 读线圈 1 读寄存器 2 写线圈 3 写寄存器
    private String identifier;
}
