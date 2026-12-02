package com.dao.charger.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/09/08
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoVehicleStandbyPercent")
public class VehicleStandbyPercent {

    @Id
    private String id;

    private Integer siteId;

    private String vehicleType;

    private Integer vehicleStandbyMinute;

}
