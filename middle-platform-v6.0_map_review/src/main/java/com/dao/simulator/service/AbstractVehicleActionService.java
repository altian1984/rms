package com.dao.simulator.service;

import com.dao.entity.action.ActionModel;
import com.dao.memory.GlobalMemory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;

@Slf4j
@Component
public class AbstractVehicleActionService implements SimulatorVehicleActionService{
    @Override
    public Collection<ActionModel> getDefaultVehicleActions() {
        return GlobalMemory.defaultVehicleActionModelMap.values();
    }
}
