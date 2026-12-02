package com.dao.simulator.service;

import com.dao.entity.action.ActionModel;

import java.util.Collection;

/**
 * @author Wallen
 * @date 2025/6/6 10:26
 */
public interface SimulatorVehicleActionService {
    Collection<ActionModel> getDefaultVehicleActions();
}
