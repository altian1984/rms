package com.dao.entity.vehicle;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车辆识别信息
 * @author Jie.Tan
 * @date 2022/4/15 3:30 PM
 */
@Data
@NoArgsConstructor
public class VehicleInfoIdentify {

    String vehicleCode; // 小车序列号
    String vehicleModel; // 适配器ID
    String vehicleTypeID; // 小车类型ID
    int siteId; // 小车所在site
    String clusterIndex; // 集群
}
