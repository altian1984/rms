package com.dao.statistic.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document("DaoVehicleLoadReport")
@CompoundIndexes({
        @CompoundIndex(name = "vehicleLoadIndex", def = "{siteId : 1, startTime : 1}")
})
public class VehicleLoadReport {
    private String id;

    private Integer siteId;

    private String vehicleCode;

    private String vehicleModel;

    //任务次数
    private long allTaskCounts;

    //自定义任务次数
    private Map<String,Integer> taskCounts;

    //任务距离
    private long taskDistance = 0;

    //状态时长
    private Map<VehicleStatus,Double> statusAllTime;

    //任务时长
    private Map<String,Double> taskAllTime;

    //动作负载
    private Map<String,Double> actionLoad;

    //期间 如 数据结构key '2022-01-18 24:00' 用作展示统计数据
    private String period;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;


}
