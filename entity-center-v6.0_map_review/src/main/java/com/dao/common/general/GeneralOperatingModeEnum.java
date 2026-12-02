package com.dao.common.general;

/**
 * @author wallen
 * @date 2022/11/24 15:29
 */
public enum GeneralOperatingModeEnum {
    /**
     * AGV is under full control of the master control.
     * AGV drives and executes actions based on orders from the master control.
     */
    AUTOMATIC,
    /**
     * AGV is under control of the master control.
     * AGV drives and executes actions based on orders from the master control.
     * The driving speed is controlled by the HMI (speed can’t exceed the speed of automatic mode).
     * The steering is under automatic control (non-safe HMI possible).
     */
    SEMIAUTOMATIC,
    /**
     * Master control is not in control of the AGV.
     * Supervisor doesn’t send driving order or actions to the AGV.
     * HMI can be used to control the steering and velocity and handling device of the AGV.
     * Location of the AGV is sent to the master control.
     * When AGV enters or leaves this mode, it immediately clears all the orders (safe HMI required).
     */
    MANUAL,
    /**
     * Master control is not in control of the AGV.
     * Master control doesn’t send driving order or actions to the AGV.
     * Authorized personal can reconfigure the AGV
     */
    SERVICE,
    /**
     * Master control is not in control of the AGV.
     * Supervisor doesn’t send driving order or actions to the AGV.
     * The AGV is being taught, e.g., mapping is done by a master control.
     */
    TEACHIN
}
