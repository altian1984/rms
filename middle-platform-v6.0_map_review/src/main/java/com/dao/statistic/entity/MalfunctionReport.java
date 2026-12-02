package com.dao.statistic.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Document(collection = "DaoMalfunctionReport")
@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "MalfunctionStatisticIndexs", def = "{siteId : 1, period : 1, createTime : -1, agvId : 1, robotType : 1}")
        })
public class MalfunctionReport {
    private static final long serialVersionUID = 1L;
    @Id
    private String id;

    private Integer siteId;
    //小车
    private String vehicleCode;
    //期间 如 数据结构key '2022-01-18 24:00' 用作展示统计数据
    private String period;
    //小车类型
    private String vehicleType;
    //记录故障类型和次数 key errorCode，value 次数
    private Map<String,Integer> errorCodeMap;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime queryTime;
}
