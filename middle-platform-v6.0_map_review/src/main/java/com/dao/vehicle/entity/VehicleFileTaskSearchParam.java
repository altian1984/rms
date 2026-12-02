package com.dao.vehicle.entity;

import com.dao.common.SearchPageParam;
import com.dao.util.DateUtil;
import lombok.Data;

import java.util.List;

/**
 * @author qianl
 * @description:
 * @date 2022-07-06 15:58
 */
@Data
public class VehicleFileTaskSearchParam {

    private Integer siteId;

    private String vehicleCode;

    private List<VehicleFileTaskType> fileTaskTypes;

    private String vehicleType;

}
