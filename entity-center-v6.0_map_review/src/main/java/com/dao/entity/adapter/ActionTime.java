package com.dao.entity.adapter;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2024/4/29 13:54
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActionTime {

    String actionType;
    String type; // 分为 number、 formula和 jsCode 三种。 number是数值，formula是公式， jsCode是js脚本
    Double value; // 数值, 单位s
    String formula; // 计算公式，会带有占位参数，如 ${distance} / 1.4
    String jsCode; // js代码
    // 为null时，不指定规格
    String vehicleType;
    Map<String, Object> conditions; // 应用条件
}
