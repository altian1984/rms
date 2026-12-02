package com.dao.traffic.heat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author：altian
 * @date: 2020/10/30
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HeatDTO {

    private String locationId;

    private Integer x;

    private Integer y;

    private Integer heat;

}
