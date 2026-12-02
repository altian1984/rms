package com.dao.dto.msg;


import com.dao.dto.adapter.vehicle.VehicleBaseDTO;

import java.util.Map;

public class VehicleHeartBeatDTO extends VehicleBaseDTO {

    Integer lastAddressCodeID;

    private Map<String,Object> others;

    long msgDateTime;

    public Integer getLastAddressCodeID() {
        return lastAddressCodeID;
    }

    public void setLastAddressCodeID(Integer lastAddressCodeID) {
        this.lastAddressCodeID = lastAddressCodeID;
    }

    public long getMsgDateTime() {
        return msgDateTime;
    }

    public void setMsgDateTime(long msgDateTime) {
        this.msgDateTime = msgDateTime;
    }
}



