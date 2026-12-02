package com.dao.dto.msg.vda5050;

import com.dao.entity.vehicle.info.ModuleInfo;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 模块信息
 * @author Jie.Tan
 * @date 2022/4/13 5:58 PM
 */
@Data
@NoArgsConstructor
public class VehicleModuleDTO {

    List<ModuleInfo> moduleInfoList;
}
