package com.dao.external.V2.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderResultDTO {
    /**
     * 客户的订单编码，只做关联查询用
     */
    private String customOrderCode;

    /**
     * 载具订单
     */
    private List<OrderLoadDTO> orderLoads;

    /**
     * 订单状态返回code
     */
    private String code;

    /**
     * 订单状态返回信息
     */
    private String message;
}
