package com.dao.statistic.entity;

import com.dao.entity.vehicle.status.ErrorStatus;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.entity.vehicle.status.VehicleStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document("DaoVehicleStatusRecord")
@CompoundIndexes(
        {
                @CompoundIndex(name = "vehicleStatusIndexs", def = "{siteId : 1, timeStamp : -1 }")
        })
public class VehicleStatusRecord {
    @Id
    private String id;
    private Integer siteId;
    private String vehicleCode;
    private String vehicleModel;
    private VehicleStatus vehicleStatus;
    private ErrorStatus errorStatus;
    private OnlineStatus onlineStatus;
    private long timeStamp;
}
