package com.dao.vehicle.dto;




import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.alert.entity.AlertItemLevel;
import com.dao.entity.vehicle.status.ErrorStatus;
import com.dao.entity.vehicle.status.OnlineStatus;
import com.dao.task.entity.VehicleWaitTask;
import com.dao.util.DateUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Document(collection = "DaoVehicleStatus")
public class VehicleWorkStatusDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    private Integer siteId;
    private VehicleStatus vehicleStatus;
    private ErrorStatus errorStatus;
    private OnlineStatus onlineStatus;
    private String vehicleCode;
    private long timeStamp;

    private String vehicleType;
    private String vehicleModel;

    private Boolean isManualCharge;

//    Boolean isLockedTempCell;
    //等待条件
    private VehicleWaitTask vehicleWaitTask;
    //小车告警等级 用于前端页面推送 是否有告警感叹号
    private AlertItemLevel alertItemLevel;

    private Integer chargeTimesSinceLastFullCharge = 0;
    //是否高温状态
    private Boolean isHighTemperature;

    public VehicleWorkStatusDTO(VehicleStatus vehicleStatus, String vehicleCode, long timeStamp, String vehicleType, String vehicleModel) {
        this.vehicleStatus = vehicleStatus;
        this.vehicleCode = vehicleCode;
        this.timeStamp = timeStamp;
        this.vehicleType = vehicleType;
        this.vehicleModel = vehicleModel;
    }

    public VehicleWorkStatusDTO(VehicleStatus vehicleStatus, String vehicleCode, String vehicleType,String vehicleModel) {
        this.vehicleStatus = vehicleStatus;
        this.vehicleCode = vehicleCode;
        this.vehicleType = vehicleType;
        this.vehicleModel = vehicleModel;
    }

    public VehicleWorkStatusDTO  copyVehicleWorkStatusDTO(VehicleWorkStatusDTO originDto) {
        VehicleWorkStatusDTO vehicleWorkStatusDTO = new VehicleWorkStatusDTO();
        vehicleWorkStatusDTO.setId(originDto.getId());
        vehicleWorkStatusDTO.setSiteId(originDto.getSiteId());
        vehicleWorkStatusDTO.setVehicleStatus(originDto.getVehicleStatus());
        vehicleWorkStatusDTO.setErrorStatus(originDto.getErrorStatus());
        vehicleWorkStatusDTO.setOnlineStatus(originDto.getOnlineStatus());
        vehicleWorkStatusDTO.setVehicleCode(originDto.getVehicleCode());
        vehicleWorkStatusDTO.setTimeStamp(originDto.getTimeStamp());
        vehicleWorkStatusDTO.setVehicleType(originDto.getVehicleType());
        vehicleWorkStatusDTO.setVehicleModel(originDto.getVehicleModel());
        vehicleWorkStatusDTO.setIsManualCharge(originDto.getIsManualCharge());
        vehicleWorkStatusDTO.setVehicleWaitTask(originDto.getVehicleWaitTask());
        vehicleWorkStatusDTO.setAlertItemLevel(originDto.getAlertItemLevel());
        vehicleWorkStatusDTO.setChargeTimesSinceLastFullCharge(originDto.getChargeTimesSinceLastFullCharge());
        vehicleWorkStatusDTO.setIsHighTemperature(originDto.getIsHighTemperature());

        return vehicleWorkStatusDTO;
    }
}
