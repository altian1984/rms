package com.dao.matrixMap.dto;


import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.matrixMap.entity.Cell;
import lombok.Data;

@Data
public class GraphEdgeDTO extends VehicleBaseDTO {
    private Cell elevatorPathCell;
    private Cell innerPathCell;
    private Integer cost = 10;

    public GraphEdgeDTO(Cell elevatorPathCell, Cell innerPathCell, Integer cost) {
        this.elevatorPathCell = elevatorPathCell;
        this.innerPathCell = innerPathCell;
        this.cost = cost;
    }
}
