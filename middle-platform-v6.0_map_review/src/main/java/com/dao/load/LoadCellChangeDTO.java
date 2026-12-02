package com.dao.load;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author qianl
 * @description:
 * @date 2022/06/23
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoadCellChangeDTO {

    private Integer siteId;

    private String loadCode;

    private Integer currentCellId;

    private Integer loadAngle;

    private Integer x;

    private Integer y;
}
