package com.dao.util.time;

import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.traffic.PathActionTask;

/**
 * @author Mireille
 * @date 2025 07
 */
public class TimeUtil {

    /**
     * 计算一个任务的总预估时间（包含所有节点和边的完整预估时长）
     *
     * @param pathActionTask 指定的任务
     * @return 任务的总预估时间，单位为毫秒
     */
    public static long calculateTaskTotalTime(PathActionTask pathActionTask) {
        long totalTime = 0;

        // 累加所有节点的预估时间（转换为毫秒）
        for (OrderNode orderNode : pathActionTask.getOrderNodes()) {
            totalTime += (long) (orderNode.getEstimatedCost() * 1000);
        }

        // 累加所有边的预估时间（转换为毫秒）
        for (OrderEdge orderEdge : pathActionTask.getOrderEdges()) {
            totalTime += (long) (orderEdge.getEstimatedCost() * 1000);
        }

        return totalTime;
    }

    /**
     * 计算一个任务的剩余时间。
     *
     * @param pathActionTask 指定的任务
     * @return 任务的剩余时间，单位为毫秒。如果任务已经结束，返回 0。
     */
    public static long calculateTaskRemainingTime(PathActionTask pathActionTask) {

        long totalRemainingTime = 0;

        // 遍历pathActionTask的节点OrderNode，从ActionState为非FINISHED开始. 将未完成的节点时间累积计算
        for (OrderNode orderNode : pathActionTask.getOrderNodes()) {
            if (orderNode.getActionState() != ActionState.FINISHED) {

                // 预估消耗时间
                long estimatedCost = (long) (orderNode.getEstimatedCost() * 1000);
                // 减去当前点已经完成动作消耗的时间
                for (VehicleAction action: orderNode.getActions()) {
                    if (action.getActionState() == ActionState.FINISHED) {
                        estimatedCost -= (long) (action.getEstimatedCost() * 1000);
                    }
                }
                totalRemainingTime += estimatedCost;
            }
        }

        // 遍历pathActionTask的节点OrderEdge，从ActionState为非FINISHED开始. 将未完成的节点时间累积计算
        for (OrderEdge orderEdge : pathActionTask.getOrderEdges()) {
            if (orderEdge.getActionState() != ActionState.FINISHED) {

                // 预估消耗时间
                long estimatedCost = (long) (orderEdge.getEstimatedCost() * 1000);
                // 减去当前线已经完成动作消耗的时间
                for (VehicleAction action: orderEdge.getActions()) {
                    if (action.getActionState() == ActionState.FINISHED) {
                        estimatedCost -= (long) (action.getEstimatedCost() * 1000);
                    }
                }
                totalRemainingTime += estimatedCost;
            }
        }

        // 如果所有节点都已完成，返回0
        return totalRemainingTime;
    }


}
