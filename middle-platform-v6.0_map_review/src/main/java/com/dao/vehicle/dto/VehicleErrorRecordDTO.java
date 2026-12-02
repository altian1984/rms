package com.dao.vehicle.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.error.ErrorLevel;
import com.dao.vehicle.entity.VehicleErrorType;
import com.dao.vehicle.entity.VehicleErrorRecord;
import com.dao.util.DateUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Created by Theo Zhang on 2019/3/15.
 */
@Data
public class VehicleErrorRecordDTO {

    private String id;

    private Integer siteId;

    private String vehicleCode;

    private String vehicleType;

    private String vehicleModel;

    private String vehicleTypeName;

    private String errorName;

    private String errorContent;

    private String taskId;

    private String errorCode;//错误码

    private Integer errorStatus;//故障状态，0x00:已解除，0x01:未解除

    private Map<String,String> errData;//故障数据1

    private Integer step;

    private String vehicleErrorType;//小车错误类型，分软件错误和硬件错误

    private Integer count;//重复错误次数

    private String locationId;//点位

    /**
     * 错误级别
     */
    private ErrorLevel level;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime updateTime;//修改时间

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime solvedTime;//解除时间

    public static VehicleErrorRecordDTO parseDTO(VehicleErrorRecord errorRecord) {
        if (errorRecord == null) {
            return null;
        }
        VehicleErrorRecordDTO dto = new VehicleErrorRecordDTO();
        dto.setId(errorRecord.getId());
        dto.setSiteId(errorRecord.getSiteId());
        dto.setTaskId(errorRecord.getTaskId());
        dto.setVehicleCode(errorRecord.getVehicleCode());
        dto.setVehicleType(errorRecord.getVehicleType());
        dto.setVehicleModel(errorRecord.getVehicleModel());
        dto.setErrorName(errorRecord.getErrorName());
        dto.setErrorContent(errorRecord.getErrorContent());
        dto.setErrorCode(errorRecord.getErrorCode());
        dto.setLevel(errorRecord.getLevel());
        dto.setErrorStatus(errorRecord.getErrorStatus());
        dto.setErrData(errorRecord.getErrorData());
        dto.setStep(errorRecord.getStep());
        dto.setLocationId(errorRecord.getLocationId());
        if (null == errorRecord.getVehicleErrorType()) {
            errorRecord.setVehicleErrorType(VehicleErrorType.SOFTWARE_ERR0R);
        }
        dto.setVehicleErrorType(errorRecord.getVehicleErrorType().toString());
        dto.setCount(errorRecord.getCount());
        dto.setCreateTime(errorRecord.getCreateTime());
        dto.setUpdateTime(errorRecord.getUpdateTime());
        dto.setSolvedTime(errorRecord.getSolvedTime());
        dto.setVehicleTypeName(errorRecord.getVehicleTypeName());
        return dto;
    }
}
