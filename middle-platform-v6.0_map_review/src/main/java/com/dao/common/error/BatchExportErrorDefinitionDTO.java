package com.dao.common.error;


import lombok.Data;

import java.util.List;

/**
 * @author zhuyc
 * @description:
 * @date 2019-08-26 16:20
 */
@Data
public class BatchExportErrorDefinitionDTO {

    private Integer siteId;
    private List<String> ids;
    private String vehicleType;
}
