package com.dao.dto.simulator;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 模拟车
 *
 * @author wallen
 * @date 2023/4/23 16:02
 */
@Data
public class SimulatedVehicleDTO {
    /**
     * 模拟车Id
     */
    @NotNull
    private List<String> vehicleUniqueIds;
    /**
     * 对应厂商code
     */
    @NotBlank
    private String manufacturer;
    /**
     * 车型code
     */
    @NotBlank
    private String agvClass;
    /**
     * 起始电量(0-100%)
     */
    @Min(value = 0)
    @Max(value = 100)
    @NotNull
    private Float batteryCharge;
}
