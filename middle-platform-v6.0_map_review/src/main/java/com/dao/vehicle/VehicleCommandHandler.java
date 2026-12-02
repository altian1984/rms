package com.dao.vehicle;

import com.dao.vehicle.dto.VehicleInstantActionDTO;
import io.vertx.core.json.JsonObject;

public interface VehicleCommandHandler {
    /**
     * 给小车发送具体命令
     *
     * @param payload
     */
    void handleVehicleCommand(JsonObject payload);

    /**
     * 给小车发指定动作
     *
     * @param vehicleInstantActionDTO
     */
    void handleVehicleInstantAction(VehicleInstantActionDTO vehicleInstantActionDTO);
}
