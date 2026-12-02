package com.dao.dto.adapter.vehicle;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2022/4/18 3:59 PM
 */
@Data
@NoArgsConstructor
public class AdapterHeartbeatDTO {

    String adapterTypeId; //适配器类型
    List<String> supportVehicles;
    Map<String, String> otherInfo;

    Long timestamp; // 时间戳
    int siteId; // 小车所在site
    String clusterIndex; // 集群
}
