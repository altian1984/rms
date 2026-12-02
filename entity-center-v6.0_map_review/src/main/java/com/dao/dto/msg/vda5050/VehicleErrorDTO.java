package com.dao.dto.msg.vda5050;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/4/13 11:28 PM
 */
@Data
@NoArgsConstructor
public class VehicleErrorDTO extends VehicleBaseDTO {

    /**
     * 适配器类型
     */
    String adapterType;

    String errorID; // 错误ID

    Integer errorStatus; // 错误状态，一般指解除和未解除

    String taskId;

    boolean highTemperatureError = false;//是否高温错误，用于触发回安全区任务

    // 首发时间
    long firstOccurrenceTime;

    Map<String,String> errorData; // 错误数据
}
