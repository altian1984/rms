package com.dao.dto.msg.vda5050;

import com.dao.entity.vehicle.battery.BatteryInfo;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 状态信息，如电流、电压、剩余电量、温度等等，有变化就上报
 * 要注意的是，这个DTO字段不一定全部会传
 * @author Jie.Tan
 * @date 2022/4/13 5:53 PM
 */
@Data
@NoArgsConstructor
public class VehicleStatusDTO {

    Boolean isLostCell; //是否丢码。 对于Mushiny的小车，一般连续10次上报的都是心跳消息，可以认为丢码

    Boolean isUp; // 是否顶升

    Integer cleanStatusFlag; // 清扫状态 // 清扫车才有

    BatteryInfo batteryInfo; // 电池信息，注意：不一定所有字段都会有

    Map<String, String> otherInfo; // 其他的一些状态信息，如硬件状态

}
