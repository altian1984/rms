package com.dao.load;

import com.dao.entity.vehicle.Container;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleContainerDTO {
    private Integer siteId;

    private String vehicleCode;

    private String vehicleModel;

    private List<ContainerDTO> containerDTOS;
}
