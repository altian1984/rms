package com.dao.station;

import com.dao.entity.load.Load;
import com.dao.memory.CommonSiteMemory;
import com.dao.orderpool.TaskOrder;
import com.dao.task.entity.VehicleTask;
import com.dao.util.Util;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderStationReport {

    /**
     * 订单编号
     */
    private String orderCode;

    /**
     * 订单id
     */
    private String orderId;

    /**
     * 小车code
     */
    private String vehicleCode;

    /**
     * 小车模型
     */
    private String vehicleModel;

    /**
     * 载具code
     */
    private String loadCode;

    /**
     * 载具模型
     */
    private String loadModel;

    /**
     * 载具角度
     */
    private Integer loadAngle;

    /**
     * 到站时间
     */
    private long arriveStationTime;

    public OrderStationReport(TaskOrder taskOrder, CommonSiteMemory commonSiteMemory, String vehicleCode, String vehicleModel, long arriveStationTime){
        this.orderCode = taskOrder.getOrderCode();
        this.orderId = taskOrder.getId();
        this.loadCode = taskOrder.getLoadCode();
        this.loadAngle = taskOrder.getLoadAngle();
        Load load = commonSiteMemory.getLoadById(Util.createId(commonSiteMemory.getSiteId(),taskOrder.getLoadType(),taskOrder.getLoadCode()));
        if(load != null){
            this.loadModel = load.getLoadSpecificationCode();
        }
        this.vehicleCode = vehicleCode;
        this.vehicleModel = vehicleModel;
        this.arriveStationTime = arriveStationTime;
    }

}
