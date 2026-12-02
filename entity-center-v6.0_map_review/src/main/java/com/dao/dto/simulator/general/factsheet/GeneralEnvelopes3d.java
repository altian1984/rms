package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

/**List of AGV-envelope curves in 3D (german: „Hüllkurven“).
 * @author wallen
 * @date 2022/11/23 16:53
 */
@Data
public class GeneralEnvelopes3d {
    /**
     * Name of the envelope curve set.
     * required
     */
    private String set;
    /**
     * Format of data, e.g., DXF.
     * required
     */
    private String format;
    /**
     * 3D-envelope curve data, format specified in 'format'. JSON-object
     */
    private Object data;
    /**
     * Protocol and url-definition for downloading the 3D-envelope curve data, e.g. ftp://xxx.yyy.com/ac4dgvhoif5tghji.
     */
    private String url;
    private String description;
}
