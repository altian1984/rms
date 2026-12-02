package com.dao.dto.msg;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author：wangrifeng
 * @date: 2020/4/2
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleRFIdDTO extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer currentCellId;

    private String taskId;

    private String rfId;

    private Integer RFIDStatus;

    private String RFIDOrigin;

    private String msgKey;

}
