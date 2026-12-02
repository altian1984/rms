package com.dao.statistic.dto;

import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description: 仪表盘使用的数据
 * @date 2020/10/20
 */

@NoArgsConstructor
@AllArgsConstructor
@Data
public class DashboardDataDTO {

    private Map<String, Map<TaskStatus, Integer>> vehicleTypeMap;

    private Map<VehicleStatus, Integer> vehicleStatusMap;

    private DashboardVehiclePowerDTO vehiclePowerDTO;

    private Map<String, Map<String, Integer>> taskNumberMap;

    private Integer loadNumber;

    private List<TaskDetailDTO> taskDetailDTOList;

    private Map<String, String> vehicleTypeNameMap;
}
