package com.dao.vehicle.dto;

import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleDetailDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer siteId;

    private String vehicleCode;

    private String vehicleModel;

    private String vehicleType;

    private Vehicle vehicle;

    private VehicleInfo vehicleInfo;

    private VehicleWorkStatusDTO vehicleWorkStatusDTO;

    private String taskId;

    private String vehicleTypeName; //返回给前段显示用

    private String vehicleModelName; //返回给前段显示用

    //属于哪个资源组（前端用）
    private List<String> groupNames;

    private List<String> supportLoadModels;//返回给前段显示用

    private List<String> supportMapIds;//返回给前段显示用

    public void setVehicleInfo(VehicleInfo vehicleInfo){
        this.vehicleInfo = vehicleInfo;
        if(vehicleInfo != null){
            if(siteId == null){
                siteId = vehicleInfo.getSiteId();
            }
            if(vehicleCode == null){
                vehicleCode = vehicleInfo.getVehicleCode();
            }
            if(vehicleModel == null){
                vehicleModel = vehicleInfo.getVehicleModel();
            }
            if(vehicleType == null){
                vehicleType = vehicleInfo.getVehicleType();
            }
        }
    }
}
