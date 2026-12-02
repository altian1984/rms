package com.dao.dto.msg.vda5050;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 可视化数据上报，如小车点位、方向、顶升状态
 * @author Jie.Tan
 * @date 2022/4/13 5:51 PM
 */
@Data
@NoArgsConstructor
public class VehicleVisualizationDTO {

    // 点位信息
    Integer x; // slam车有
    Integer y; // slam车有
    Integer angle;
    String locationId; // 二维码车会有这个

    // 货架信息
    Boolean isLiftUp; // 是否顶升（潜伏车会有这个字段）
    String podId; // 货架ID
    Integer podAngle; // 货架角度

    // 偏移信息（是不是可以去掉？）
    Short cellX;//地址码信息，X坐标，2字节有符号整数
    Short cellY;//地址码信息，Y坐标，2字节有符号整数
    Float cellTheta;//地址码信息，θ角度，为4字节单精度浮点型

    // 电池
    Integer soc; // 剩余电量

    /**
     * 清扫状态：0吸尘器未开启，1吸尘器开启
     */
    private Integer cleanStatusFlag;
    long timeStamp;



}
