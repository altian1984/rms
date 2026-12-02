package com.dao.external.V2.dto;

import lombok.Data;

@Data
public class OrderLoadDTO {
    /**
     * 载具code
     */
    private String loadCode;

    /**
     * 载具类型
     */
    private String loadType;

    /**
     * 载具对应订单Id
     */
    private String orderId;
}
