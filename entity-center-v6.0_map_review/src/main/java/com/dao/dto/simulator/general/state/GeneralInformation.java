package com.dao.dto.simulator.general.state;

import com.dao.common.general.GeneralInformationLevelEnum;
import lombok.Data;

import java.util.List;

/**
 * @author wallen
 * @date 2022/11/24 15:45
 */
@Data
public class GeneralInformation {
    /**
     * Type/name of information
     * required
     */
    private String infoType;
    /**
     * Array of references
     */
    private List<GeneralReference> infoReferences;
    private String infoDescription;
    /**
     * required
     * {@link GeneralInformationLevelEnum}
     */
    private String infoLevel;
}
