package com.dao.dto.msg;


import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class VehicleEventDTO extends VehicleBaseDTO {

    String event;

    String locationId;

    String taskId;

    /*String podId;
    Integer podDirection;*/
    Integer currentDirection;
    Integer status; //当前状态
    Integer statusFlag;//状态标致
    Long timeStamp;

    Boolean needReExecute;
    String nextLocationId;



    /**
     * 自定义code
     */
    String code;

    private Map<String,Object> vehicle;//载具信息

    List<String> params;


}
