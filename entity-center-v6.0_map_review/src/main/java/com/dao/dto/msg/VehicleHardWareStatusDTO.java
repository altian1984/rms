package com.dao.dto.msg;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.Data;

import java.util.Map;


@Data
public class VehicleHardWareStatusDTO extends VehicleBaseDTO {
    Integer battery; //剩余电量
    Integer leftWheelMotorTemperature = 40; //左轮电机温度
    Integer rightWheelMotorTemperature = 40; //右轮电机温度
    Integer rotationMotorTemperature = 40; //旋转电机温度
    Integer upMotorTemperature = 40; //顶升电机温度
    Integer batteryTemperatureOne = 40; //电池温度1
    //Integer batteryTemperatureTwo; //电池温度2
    Integer batteryVoltage; //电池电压
    long timestamp; //vehicle消息时间点

    //Integer podId; // 货架ID
    Integer upTime; // 开机时间
    /*Float theta;//惯导角度
    Float distanceFromLastCell;
    Integer leftCodec;
    Integer rightCodec;
    Integer sensorStatus;
    Integer reserved1;
    Integer reserved2;
    Integer reserved3;
    Byte status;
    Byte statusFlag;

    List<ModuleInfo> moduleInfoList;*/


    long computeStamp = System.currentTimeMillis();

    private Map<String,Object> others;

}
