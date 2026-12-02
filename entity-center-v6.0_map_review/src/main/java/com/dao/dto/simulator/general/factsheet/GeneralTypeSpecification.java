package com.dao.dto.simulator.general.factsheet;

import com.dao.common.general.GeneralAgvClassConstant;
import com.dao.common.general.GeneralKinematicTypeConstant;
import com.dao.common.general.GeneralLocalizationTypesConstant;
import com.dao.common.general.GeneralNavigationTypeConstant;
import lombok.Data;

import java.util.List;

/**
 * These parameters generally specify the class and the capabilities of the AGV.
 *
 * @author wallen
 * @date 2022/11/22 18:37
 */
@Data
public class GeneralTypeSpecification {
    /**
     * Free text generalized series name as specified by manufacturer.
     * required
     */
    private String seriesName;
    private String seriesDescription;
    /**
     * {@link GeneralKinematicTypeConstant}
     * required
     */
    private String agvKinematic;
    /**
     * {@link GeneralAgvClassConstant}
     * required
     */
    private String agvClass;
    /**
     * required
     */
    private Float maxLoadMass;
    /**
     * {@link GeneralLocalizationTypesConstant}
     * required
     */
    private List<String> localizationTypes;
    /**
     * {@link GeneralNavigationTypeConstant}
     * required
     */
    private List<String> navigationTypes;
}
