package com.dao.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleRegisterDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String vehicleModel;

    private String vehicleAdapter;

    private String mapId;

    private List<String> vehicleUniqueIds;

    private boolean isForce = false;
}
