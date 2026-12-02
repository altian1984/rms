package com.dao.common.lock;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockStationValue {

    private String stationCode;

    //站点锁
    private List<String> taskOrderIds = new CopyOnWriteArrayList<>();

    //到达站点锁
    private List<String> arriveStationVehicles = new CopyOnWriteArrayList<>();
}
