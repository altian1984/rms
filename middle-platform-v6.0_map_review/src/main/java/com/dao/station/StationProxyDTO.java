package com.dao.station;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StationProxyDTO {

    //站点模版类型
    private StationProxyType stationProxyType;

    private String stationCode;
}
