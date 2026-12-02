package com.dao.mapc;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2025/1/3 10:59
 */
@Data
@NoArgsConstructor
public class TimeInfo {

    String vId; // 使用者
    String taskId; // 任务ID
    long atTime; // 到达时间
    long leaveTime; // 离开时间

    public TimeInfo(String vId, long atTime, long leaveTime) {
        this.vId = vId;
        this.atTime = atTime;
        this.leaveTime = leaveTime;
    }
}
