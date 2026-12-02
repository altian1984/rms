package com.dao.station;

import lombok.Data;

@Data
public class GoodsTargetDTO {
    /**
     * 货物编码
     */
    private String goodsCode;

    /**
     * 投递口
     */
    private String deliveryPort;
}
