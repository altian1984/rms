package com.dao.station;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoStationProxy")
public class StationProxy {

    @Id
    private String id;

    private Integer siteId;

    //站点code
    private String stationCode;

    //绑定的自定义任务
    //private List<String> customTaskCode;

    private List<StationProxyTask> stationProxyTasks;

    //站点模式类型(空满切换，工位，预分配。。。。)
    private StationProxyType stationProxyType;

    private String stationType;
}
