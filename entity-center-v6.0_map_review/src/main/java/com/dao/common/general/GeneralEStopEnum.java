package com.dao.common.general;

/**
 * @author wallen
 * @date 2022/11/24 15:55
 */
public enum GeneralEStopEnum {
    /**
     * AUTOACK: auto-acknowledgeable estop is activated, e.g., by bumper or protective field.
     */
    AUTOACK,
    /**
     * MANUAL: e-stop has to be acknowledged manually at the vehicle.
     */
    MANUAL,
    /**
     * REMOTE: facility e-stop has to be acknowledged remotely.
     */
    REMOTE,
    /**
     * NONE: no e-stop activated.
     */
    NONE
}
