package com.dao.dto.simulator.general.factsheet;

import com.dao.dto.simulator.general.common.GeneralBase;
import lombok.Data;

/**
 * factsheet
 *
 * @author wallen
 * @date 2022/11/22 18:19
 */
@Data
public class GeneralFactsheet extends GeneralBase {
    /**
     * These parameters generally specify the class and the capabilities of the AGV.
     * required
     */
    private GeneralTypeSpecification typeSpecification;
    /**
     * These parameters specify the basic physical properties of the AGV.
     * required
     */
    private GeneralPhysicalParameters physicalParameters;
    /**
     * Limits for length of identifiers, arrays, strings and similar in MQTT communication.
     * required
     */
    private GeneralProtocolLimit protocolLimits;
    /**
     * 协议功能
     * required
     */
    private GeneralProtocolFeatures protocolFeatures;
    /**
     * Detailed definition of AGV geometry
     * required
     */
    private GeneralAgvGeometry agvGeometry;
    /**
     * Abstract specification of load capabilities.
     * required
     */
    private GeneralLoadSpecification loadSpecification;
    /**
     * Detailed specification of localization.
     */
    private Integer localizationParameters;
}
