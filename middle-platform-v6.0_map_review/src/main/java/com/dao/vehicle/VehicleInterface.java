package com.dao.vehicle;

import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.VehicleType;

import java.util.List;

public interface VehicleInterface {

    VehicleType saveVehicleType(VehicleType vehicleType);

    void deleteVehicleType(String id);

    VehicleModel addVehicleModel(VehicleModel vehicleModel);

    void deleteVehicleModels(List<String> codes);
}
