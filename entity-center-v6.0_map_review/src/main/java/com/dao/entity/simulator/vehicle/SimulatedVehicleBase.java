package com.dao.entity.simulator.vehicle;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 模拟小车信息
 *
 * @author wallen
 * @date 2023/4/23 16:00
 */
@Data
@Document(collection = "SimulatedVehicle")
public class SimulatedVehicleBase extends BaseEntity {
    @Id
    private String id;
    /**
     * 模拟车Id
     */
    private String vehicleCode;
    /**
     * 对应厂商code
     */
    private String manufacturer;
    /**
     * 车型code
     */
    private String agvClass;
    /**
     * 起始电量(0-100%)
     */
    private Float batteryCharge;

    /**
     * 模拟车唯一坐标
     *
     * @return
     */
    public String getUniqueId() {
        return this.getManufacturer() + "-" + this.getAgvClass() + "-" + this.getVehicleCode();
    }
}
