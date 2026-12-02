package com.dao.entity.simulator.model;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 厂商车型
 *
 * @author wallen
 * @date 2023/4/20 17:56
 */
@Data
@Document(collection = "SimulatorManufacturerVehicleModel")
public class ManufacturerVehicleModel extends BaseEntity {
    @Id
    private String id;
    /**
     * 厂商
     */
    private ParameterStringModel manufacturer;
    /**
     * 车辆模型列表
     */
    private VehicleModel vehicleModel;

    /**
     * 厂商
     *
     * @return
     */
    public String getManufacturerValue() {
        if (this.getManufacturer() == null || this.getManufacturer().getValue() == null) {
            return null;
        }
        return this.getManufacturer().getValue().getValue();
    }
}
