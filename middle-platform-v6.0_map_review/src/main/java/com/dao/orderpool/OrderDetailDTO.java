package com.dao.orderpool;

import com.dao.resource.entity.AppointResource;
import com.dao.station.StationTask;
import com.dao.task.entity.VehicleTask;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoTaskOrderDetail")
public class OrderDetailDTO {

    @Id
    private String taskOrderId;

    private String taskOrderCode;

    private String handleTime;

    @Transient
    private TaskOrder taskOrder;

    private String vehicleUniqueId;

    private Map<String, StationTask> stationTaskMap;

    private Map<String, AppointResource> customTaskMap;

    private Map<String, VehicleTask> vehicleTaskMap;
}
