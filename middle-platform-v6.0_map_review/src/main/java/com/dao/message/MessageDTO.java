package com.dao.message;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.Data;

/**
 * @author：wangrifeng
 * @date: 2020/3/30
 */
@Data
public class MessageDTO {
    private String msgId;
    private VehicleBaseDTO baseDTO;
    private String exchange;
    private String key;
    private String msgType;
    private long timeStamp;
    private byte[] messageBody;
}
