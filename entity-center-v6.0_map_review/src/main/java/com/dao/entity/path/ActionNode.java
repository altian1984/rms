package com.dao.entity.path;

import com.dao.entity.action.ActionType;
import com.dao.entity.lock.LockLevel;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2022/3/11 5:16 PM
 */
@Data
@NoArgsConstructor
public class ActionNode {

    ActionType actionTypeCode;
    String actionName; // 动作节点名称，锁格系统只做记录和返回
    Integer actionIndex; // 动作节点下标，锁格系统只做记录和返回
    boolean isTurnAction = false; // 是否需要旋转？需要旋转则去会判断到底是哪个锁格需要旋转。不需要旋转则跳过锁格判断
    boolean isUpDownAction = false; // 是否需要顶升 - 目前顶升空间不大，建议放到下面继续开发
    Integer priority = 0; // 优先级，同样优先级的动作可以一起做

    LockLevel level; // 需要旋转的层级。
    Integer sourceAngle; // 在点位的起始角度
    Integer targetAngle; // 在点位的目标角度

    List<String> params; // 动作参数-adapter

    public ActionNode(String actionName, Integer actionIndex, boolean hasTurnAction, LockLevel level) {
        this.actionName = actionName;
        this.actionIndex = actionIndex;
        this.isTurnAction = hasTurnAction;
    }
}