package com.dao.dto.adapter.vehicle;

import lombok.Data;

/**
 * 订单取消信息
 *
 * @author Wallen
 * @date 2023/3/23 16:25
 */
@Data
public class AdapterOrderCancelInfo {

    public boolean isNeedCancelOrder = false;
    public boolean isFeedbackCancel = false;
    public String orderId;
    public long receivedCancelRequestTime = -1L;
    public long finishedCancelRequestTime = -1L;
    String cancelType;

    public AdapterOrderCancelInfo(boolean isNeedCancelOrder, String orderId, long receivedCancelRequestTime, long finishedCancelRequestTime) {
        this.isNeedCancelOrder = isNeedCancelOrder;
        this.orderId = orderId;
        this.receivedCancelRequestTime = receivedCancelRequestTime;
        this.finishedCancelRequestTime = finishedCancelRequestTime;
    }

    public AdapterOrderCancelInfo() {
        this.isNeedCancelOrder = false;
    }

    public AdapterOrderCancelInfo(String orderId) {
        this.orderId = orderId;
        this.isNeedCancelOrder = true;
        this.isFeedbackCancel = false;
        this.receivedCancelRequestTime = System.currentTimeMillis();
    }
}
