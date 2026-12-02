package com.dao.traffic.dto;

import com.dao.entity.lock.LockRes;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author：wangrifeng
 * @date: 2020/3/24
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskLockStatus implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 子任务ID
     */
    private String taskStepId;

    /**
     * 小车唯一ID
     */
    private String vehicleUniqueId;

    /**
     * 最新一次任务路径锁格失败OrderNode序号
     */
    private Integer sequenceId;

    /**
     * 最新一次任务路径锁格失败详情
     */
    private LockRes lockRes;

    /**
     * 小车执行中的路径终点(终点之后都是未锁格的路径)
     */
    private Integer ei;


}
