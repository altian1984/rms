package com.dao.traffic.cbs.model;

import com.dao.mapc.model.LaneData;
import com.dao.mapc.type.LaneOrder;
import com.dao.traffic.PathActionTask;
import lombok.Data;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.Set;

/**
 * 通道推理基础数据
 * @author Jie.Tan
 * @date 2025/3/28 15:53
 */
@Data
@Nonnull
public class CBSLaneReasonBaseData {

    String laneId; // 通道ID
    LaneData laneData; // 通道推理基础数据

    Map<String, PathActionTask> pathActionTaskMap; // 路径任务集合

    Map<String, LaneOrder> taskLaneOrderMap; // 任务车道排序

}
