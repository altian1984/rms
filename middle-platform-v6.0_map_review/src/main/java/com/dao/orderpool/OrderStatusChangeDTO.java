package com.dao.orderpool;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/1/1
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderStatusChangeDTO {
    /**
     * 区域id
     */
    private Integer siteId;

    /**
     * 订单id
     */
    private String orderId;

    /**
     * 订单code
     */
    private String customOrderCode;

    /**
     * 任务状态
     */
    private String orderStatus;

    private String loadCode;

    private String stationCode;
}
