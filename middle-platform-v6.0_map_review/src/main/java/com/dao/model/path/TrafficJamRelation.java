package com.dao.model.path;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 路径拥堵 关系。
 * 锁格一轮结束后，要生成这个数据。
 *
 * @author Jie.Tan
 * @date 2025/4/22 17:47
 */
@Data
@NoArgsConstructor
public class TrafficJamRelation {

    Integer siteId; // siteId。

    String areaCode; // 区域编码

    // 路径拥堵 关系。 key: 小车ID，value: 拥堵数据列表。
    // 比如小车A被小车B堵了，那么就会有一条记录，key为A，value为B的拥堵数据，数据记录被谁阻挡了。
    Map<String, List<JamModel>> pathJamMap;

    boolean isSorted = false; // 是否已经排序。

    public TrafficJamRelation(Integer siteId, String areaCode) {
        this.siteId = siteId;
        this.areaCode = areaCode;
    }
}
