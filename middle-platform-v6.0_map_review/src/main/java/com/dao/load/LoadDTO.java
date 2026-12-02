package com.dao.load;

import com.dao.entity.load.Load;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoadDTO extends Load {

    /**
     * taskError-载具有任务锁但是任务不存在
     * noVehicle-载具没有储位锁也不再车上
     * loseLock-储位锁丢失
     * lockError-储位锁异常
     * noAngle-角度丢失
     * noLoadModel-载具规格丢失
     */
    private String loadStatus;
}
