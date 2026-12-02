package com.dao.station;

import lombok.Data;

import java.util.List;

@Data
public class PdaStationTaskDTO {
    private String vehicleCode;
    private String stationCode;
    private String vehicleModel;
    private String frontRollerTarget;
    private String backRollerTarget;
    private String frontAndBackRollerTarget;
    private List<GoodsTargetDTO> goodsTargets;
}
