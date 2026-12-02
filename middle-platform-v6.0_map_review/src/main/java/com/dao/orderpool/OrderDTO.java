package com.dao.orderpool;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderDTO {
    /**
     * 起始地址,非必填
     */
    private Location source;

    /**
     * 目标地址,非必填
     */
    private Location target;

    /**
     * 到点顺序, 非必填
     */
    private Long targetArrivalSequence;

    /**
     * 订单涉及的载具 非必填
     */
    private List<OrderLoad> loads;
}
