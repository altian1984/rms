package com.dao.task.entity;

import com.dao.util.Constant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskBaseStrategyValue {
    /**
     * 当前的任务策略类型-默认DEFAULT，可以从插件获取
     */
    private String taskStrategyType = Constant.DEFAULT;

    /**
     * 使用相同楼层资源
     */
    private boolean useSameArea = true;

    /**
     * 驱赶空闲车辆
     */
    private boolean driverAway = true;

    /**
     * 停车任务驱赶空闲车辆
     */
    private boolean restDriverAway = false;

    /**
     * 目标点锁是否锁面积锁
     */
    private boolean lockTargetArea = true;

    /**
     * 储位锁是否锁面积锁
     */
    private boolean lockStorageArea = true;

    /**
     * 优先级系数
     */
    private Long priorityCoefficient = 1000000L;

    /**
     * 任务创建时常系数
     */
    private Long createTimeCoefficient = 1L;

    /**
     * 是否使用工作中的小车
     */
    private boolean useWorkingVehicle = false;

    /**
     * 使用工作中的小车系数
     */
    private Long waitVehicleTimeCoefficient = 1000L;

    /**
     * 等待使用工作中的小车时间(s)
     */
    private Long waitVehicleOutTime = 35L;

    /**
     * 是否计算小车电量
     */
    private boolean needComputeVehicleBattery = true;

    /**
     * 小车电量使用系数
     */
    private Long batteryCoefficient = 20L;

    /**
     * 小车当前点取载具系数
     */
    private Long fetchCoefficient = 0L;

    /**
     * 是否使用回停车区的小车
     */
    private boolean useRestVehicle = false;

    /**
     * 是否强制使用分数最高的小车
     */
    private boolean useLastVehicle = true;

    /**
     * 小车尝试回休息区间隔时间(s)
     */
    private Long restIntervalTime = 1000000000L;

    /**
     * 距离系数
     */
    private Long distanceCoefficient = 10000L;

    /**
     * 排序方式-priority/createTime/score/parser
     */
    private String sortType;

    /**
     * 距离是否算出路径
     */
    private boolean computePath = false;

    /**
     * js
     */
    private String parser;
}
