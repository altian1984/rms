package com.dao.dto.simulator.general.visualization;

import com.dao.dto.simulator.general.common.GeneralAgvPosition;
import com.dao.dto.simulator.general.common.GeneralBase;
import com.dao.dto.simulator.general.common.GeneralVelocity;
import lombok.Data;

/**
 * AGV position and/or velocity for visualization purposes. Can be published at a higher rate if wanted.
 * Since bandwidth may be expensive depending on the update rate for this topic, all fields are optional
 *
 * @author wallen
 * @date 2022/11/24 16:27
 */
@Data
public class GeneralVisualization extends GeneralBase {
    /**
     * Defines the position on a map in world coordinates. Each floor has its own map
     */
    private GeneralAgvPosition agvPosition;
    /**
     * The AGV velocity in vehicle coordinates.
     */
    private GeneralVelocity velocity;
}
