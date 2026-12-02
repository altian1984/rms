package com.dao.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author：altian
 * @date: 2020/7/30
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleRunningInfoDTO {
    private Integer siteId;
    private String vehicleCode;
    private Integer cellId;
    private String taskId;
    private String podId;
    private VehicleRunningStatus vehicleRunningStatus;
    private VehicleInfoType vehicleInfoType;
    private String detailFormat;
    private List<String> arguments;
    private String solution;
    private Long logTime;
    /**
     * vehicleInfoType类型翻译
     */
    private String vehicleInfoTypeI18n;
}
