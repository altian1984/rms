package com.dao.entity.adapter;

import com.dao.entity.error.ErrorDefinition;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/3/31 5:53 PM
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AdapterType {
    /**
     * 车型
     */
    VehicleType vehicleType;
    /**
     * 规格
     */
    List<VehicleModel> vehicleModels;

    /**
     * 适配器
     */
    String adapterType;

    /**
     * 适配器名称翻译key
     */
    String adapterKey;


    // 错误翻译
    List<ErrorDefinition> errorDefinitions;

    // 翻译细节
    Map<String, Map<String,String>> translationDetail;

    // 参数模版
    String paramsTemplates;

}
