package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * 基础字段
 *
 * @author wallen
 * @date 2022/11/21 17:40
 */
@Data
public class GeneralBase extends GeneralVehicleBase {
    /**
     * defined per topic and incremented by 1 with each sent
     * required
     */
    private Integer headerId;
    /**
     * YYYY-MM-DDTHH:mm:ss.ssZ
     * required
     */
    private String timestamp;
}
