package com.dao.vehicle.dto;

import com.dao.dto.msg.VehicleStatusDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleFindDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer siteId;

    /**
     * 适配器类型
     */
    private String vehicleAdapter;

    /**
     * 发现方式
     */
    private String type;

    private Map<String,String> params;

    private Boolean isSimulator = false;

    private VehicleStatusDTO vehicleStatusDTO;
}
