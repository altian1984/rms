package com.dao.entity.device.action;

/**
 * 动作触发 方式 modbus-tcp 写线圈，读线圈，写寄存器，读寄存器
 */
public enum ActionTriggerMode {
    ReadCoils("platform.device.action.readCoils"),
    ReadHoldingRegisters("platform.device.action.readHoldingRegisters"),
    ReadDiscreteInputs("platform.device.action.readDiscreteInputs"),
    ReadInputRegisters("platform.device.action.readInputRegisters"),
    WriteSingleCoil("platform.device.action.writeSingleCoil"),
    WriteSingleRegister("platform.device.action.writeSingleRegister");

    private String code;

    private ActionTriggerMode(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

}
