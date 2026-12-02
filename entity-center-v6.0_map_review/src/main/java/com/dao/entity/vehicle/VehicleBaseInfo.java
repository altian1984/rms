package com.dao.entity.vehicle;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/4/2 11:49 AM
 */
@Data
@NoArgsConstructor
public class VehicleBaseInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    int typeCode; // 类型Code
    String typeName; // 类型名
    String manufacturer; // 品牌
    String modelType; //型号
    String description; // 介绍
    String icon; // 图标
    // TODO:还需要状态图标
    String note; //备注信息

    Map<String, String> otherInfo; // 其他信息，没有逻辑处理，只是显示

}
