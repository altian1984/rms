package com.dao.entity.device.connect;

public enum PLCAddressType {
    Coil,//线圈
    DiscreteInputs,//离散量(只读)

    HoldingRegister,//保持寄存器
    InputRegister //输入寄存器(只读)
}
