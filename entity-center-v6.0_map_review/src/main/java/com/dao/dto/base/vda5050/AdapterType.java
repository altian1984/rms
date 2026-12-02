package com.dao.dto.base.vda5050;

import lombok.Getter;

/**
 * @author Jie.Tan
 * @date 2022/4/1 4:55 PM
 */
@Getter
public enum AdapterType {

    /**
     * "VEHICLE"- VEHICLE Adapter actions;
     */
    VEHICLE("Vehicle"),

    /**
     * "SYSTEM"- VEHICLE Adapter actions;
     */
    SYSTEM("System"),

    /**
     * "DEVICE"- DEVICE Adapter actions;
     */
    DEVICE("Device"),
    /**
     * "CHARGER"- CHARGER Adapter actions;
     */
    CHARGER("Charger");

    private String code;

    private AdapterType(String _code) {
        this.code = _code;
    }

    @Override
    public String toString() {
        return this.code;
    }
}
