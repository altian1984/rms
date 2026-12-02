package com.dao.dto.simulator.general.common;

import lombok.Data;

/**
 * @author wallen
 * @date 2022/11/23 16:57
 */
@Data
public class GeneralPosition3D extends GeneralPosition2d {
    /**
     * [m], z-position
     * required
     */
    private Float z;
}
