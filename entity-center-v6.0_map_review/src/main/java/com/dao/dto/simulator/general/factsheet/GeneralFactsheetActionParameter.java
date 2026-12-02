package com.dao.dto.simulator.general.factsheet;

import com.dao.common.general.GeneralValueDataTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * List of parameters
 * If not defined, the action has no parameters
 *
 * @author wallen
 * @date 2022/11/23 16:47
 */
@Data
@AllArgsConstructor
public class GeneralFactsheetActionParameter {
    /**
     * required
     */
    private String key;
    /**
     * Data type of Value, possible data types are:
     * {@link GeneralValueDataTypeEnum}
     * required
     */
    private String valueDataType;
    /**
     * Free-form text: description of the parameter
     */
    private String description;
    private Boolean isOptional;
}
