package com.dao.dto.msg.vda5050;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/4/13 5:50 PM
 */
@Data
@NoArgsConstructor
public class VehicleLoginDTO {

    int typeCode; // 类型Code
    String typeName; // 类型名
    String manufacturer; // 品牌
    String modelType; //型号
    String serialNumber; // Serial number of the Vehicle
    VehicleFindWay findWay; // 发现方式

    public VehicleLoginDTO(int typeCode, String typeName, String manufacturer, String modelType) {
        this.typeCode = typeCode;
        this.typeName = typeName;
        this.manufacturer = manufacturer;
        this.modelType = modelType;
    }
}
