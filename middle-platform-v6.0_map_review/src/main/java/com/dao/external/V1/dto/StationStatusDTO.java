package com.dao.external.V1.dto;

import com.dao.common.Status;
import lombok.Data;

/**
 * 改变站点状态
 */
@Data
public class StationStatusDTO {
    /**
     * 站点code
     */
    private String stationCode;

    /**
     * 站点状态
     */
    private Status stationStatus;
}
