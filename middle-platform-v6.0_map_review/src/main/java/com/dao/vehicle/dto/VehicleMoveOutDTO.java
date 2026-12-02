package com.dao.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleMoveOutDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String vehicleModel;

    private String vehicleCode;

    private boolean cancelTask = false;
}
