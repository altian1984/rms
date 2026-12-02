package com.dao.external.V2.dto;


import com.dao.common.Status;
import lombok.Data;

import java.util.List;

@Data
public class StationInfoDTO {
    /**
     * 站点编码
     */
    private String stationCode;

    /**
     * 站点名称
     */
    private String stationName;

    /**
     * 站点类型
     */
    private String stationType;

    /**
     * 站点状态
     */
    private Status stationStatus;

    /**
     * 站点任务详情
     */
    private List<StationTaskDTO> stationTaskDTOList;
}
