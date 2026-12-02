package com.dao.station;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StationReport {

    /**
     * 站点code
     */
    private String stationCode;

    /**
     * 实时到站次数平均每小时预估
     */
    private Integer arriveCount = 0;

    /**
     * 单次到站平均用时
     */
    private Integer arriveTime = -1;

    /**
     * 停止点平均停车时间
     */
    private Integer stationStopTime = -1;

    /**
     * 站内逗留平均时间
     */
    private Integer stationStayTime = -1;

    /**
     * 在途车最大数量
     */
    private Integer maxInTransit = 0;

    /**
     * 新建订单
     */
    private List<OrderStationReport> newOrder;

    /**
     * 已经下发任务订单，但任务未开始执行
     */
    private List<OrderStationReport> sendingOrder;

    /**
     * 在途订单
     */
    private List<OrderStationReport> inTransitOrder;

    /**
     * 进站订单
     */
    private List<OrderStationReport> inOrder;

    /**
     * 到达停止点订单
     */
    private List<OrderStationReport> arriveOrder;
}
