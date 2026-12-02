package com.dao.model.path;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 堵车数据
 *
 * @author Jie.Tan
 * @date 2025/4/22 17:55
 */
@Data
@NoArgsConstructor
public class JamModel {

    // 必填
    private String vehicleUniqueId; // 小车唯一ID

    // 选填
    private int jamScore; // 分数
    private String locationId; // 小车当前位置ID
    private String nextLocationId; // 小车下一个位置ID

    private int taskPriority; // 任务优先级

    private int loadCount; // 小车当前装载数量

    public JamModel(String vehicleUniqueId, int jamScore) {
        this.vehicleUniqueId = vehicleUniqueId;
        this.jamScore = jamScore;
    }
}
