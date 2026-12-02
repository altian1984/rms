package com.dao.dto.adapter.modbus;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2023/6/16 10:11 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModbusResponseMessage {
    int address; //地址
    int functionCode; // 功能码
    int registerAddress; // 寄存器地址
    int registerCount; // 寄存器数目
    int[] registerData; // 寄存器数据
    String hexString;
}
