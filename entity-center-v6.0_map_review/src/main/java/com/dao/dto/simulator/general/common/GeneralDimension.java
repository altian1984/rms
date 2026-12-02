package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * 尺寸
 *
 * @author wallen
 * @date 2022/11/23 17:42
 */
@Data
public class GeneralDimension {
    /**
     * required
     */
    private Float length;
    /**
     * required
     */
    private Float width;
    private Float height;
}
