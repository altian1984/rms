package com.dao.station;

import com.dao.common.Status;
import lombok.Data;

@Data
public class PDAStationDTO {
    private String vehicleCode;
    private String vehicleType;
    private String vehicleModel;
    /**
     * 站点code
     */
    private String code;
    /**
     * 站点id
     */
    private String id;

    /**
     * 站点名称
     */
    private String name;

    /**
     * 站点停止点
     */
    private String stopLocationId;

    /**
     * 站点状态
     */
    private Status stationStatus;

    /**
     * 站点任务数量
     */
    private Integer stationTasks;

    /**
     * 最大任务数量
     */
    private Integer maxTaskNum;
}
