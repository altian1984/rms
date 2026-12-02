package com.dao.station;

import com.dao.common.Status;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PushStationDTO {
    /**
     * 站点code
     */
    private String stationCode;

    /**
     * 站点状态
     */
    private Status status;

    /**
     * 角度
     */
    private Integer angle;

    /**
     * 站点id
     */
    private String id;

    /**
     * 停止点
     */
    private String stopLocationId;

    private Integer maxVehicle = 10;

    private Integer taskQuantity = 0;
}
