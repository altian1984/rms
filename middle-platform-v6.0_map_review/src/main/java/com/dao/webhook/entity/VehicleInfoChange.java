package com.dao.webhook.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleInfoChange {
    private Integer x;

    private Integer y;

    private Integer currentCellId;

    private String vehicleType;

    private String brand;

    private Integer direction;

    private String vehicleCode;

    private String currentLocationId;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VehicleInfoChange that = (VehicleInfoChange) o;
        return Objects.equals(x, that.x) && Objects.equals(y, that.y) && Objects.equals(currentCellId, that.currentCellId) && Objects.equals(vehicleType, that.vehicleType) && Objects.equals(brand, that.brand) && Objects.equals(direction, that.direction) && Objects.equals(vehicleCode, that.vehicleCode) && Objects.equals(currentLocationId, that.currentLocationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, currentCellId, vehicleType, brand, direction, vehicleCode, currentLocationId);
    }
}
