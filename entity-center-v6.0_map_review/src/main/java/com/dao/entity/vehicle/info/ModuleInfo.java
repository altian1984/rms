package com.dao.entity.vehicle.info;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/4/13 5:59 PM
 */
@Data
@NoArgsConstructor
public class ModuleInfo {
    private Byte id;

    private String name;
    private Byte type;

    private String softVersion;
    private String hardwareVersion;


    public ModuleInfo(Byte id, Byte type, String softVersion, String hardwareVersion) {
        this.id = id;
        this.type = type;
        this.softVersion = softVersion;
        this.hardwareVersion = hardwareVersion;
    }
}
