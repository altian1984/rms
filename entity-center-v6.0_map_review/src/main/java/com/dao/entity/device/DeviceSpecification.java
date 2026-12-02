package com.dao.entity.device;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 设备规格定义类
 * 对应界面：编辑设备规格
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeviceSpecification implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 规格名称 (对应界面: 规格名称)
     * 示例值: "标准货梯 V1"
     */
    private String specName;

    /**
     * 规格编码 (对应界面: 规格编码)
     * 示例值: "ELEV-STD-01"
     */
    private String specCode;

    /**
     * 设备类型 (对应界面: 设备类型)
     * 使用枚举类型，当前选中项示例: ELEVATOR
     */
    private DeviceType deviceType;

    /**
     * 描述 (对应界面: 描述)
     * 示例值: "适用于A/B区的标准3吨货梯"
     */
    private String description;

}