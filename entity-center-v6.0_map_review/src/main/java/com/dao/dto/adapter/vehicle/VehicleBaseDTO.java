package com.dao.dto.adapter.vehicle;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.dto.base.BaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Vehicle基础dto
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class VehicleBaseDTO extends BaseDTO {
    /**
     * 小车id
     */
    @Program(code = "vehicleCode",name = "vehicleCode",desc = "小车编号")
    String vehicleCode;
    /**
     * adapter
     */
    String clusterIndex;
    /**
     * 验证token
     */
    String token;
    /**
     * 小车类型
     */
    @Program(code = "vehicleType",name = "vehicleType",desc = "小车类型")
    String vehicleType;

    @Program(code = "vehicleModel",name = "vehicleModel",desc = "小车规格")
    String vehicleModel;
    /**
     * 消息id
     */
    Long msgId;

    /**
     * 是否有任务-adapter
     */
    AdapterTaskStatus adapterTaskStatus;

    /**
     * 小车是否进入急停
     */
    @Program(code = "isEmergencyStop",name = "isEmergencyStop",desc = "小车是否进入急停",type = ProgramConstant.BOOLEAN)
    private boolean isEmergencyStop = false;

    private Map<String,Object> additional;
}
