package com.dao.entity.path;

import com.dao.entity.action.ActionType;
import com.dao.entity.lock.LockLevel;
import lombok.Data;

import java.util.LinkedList;
import java.util.List;

/**
 * 路径节点
 * @author Jie.Tan
 * @date 2022/2/16 8:09 PM
 */
@Data
public class PathNode {

    public Integer x; // 节点坐标x
    public Integer y; // 节点坐标y
    Integer pathIndex; // 节点index
    List<ActionNode> actionNodeList;

    public PathNode(Integer x, Integer y,Integer pathIndex) {
        this.x = x;
        this.y = y;
        this.pathIndex = pathIndex;
        this.actionNodeList = new LinkedList<>();
    }

    public PathNode(Integer x, Integer y,Integer pathIndex, List<ActionNode> actionNodeList) {
        this.x = x;
        this.y = y;
        this.pathIndex = pathIndex;
        this.actionNodeList = actionNodeList;
    }

    public PathNode() {

    }

    /**
     * 添加真实动作
     *
     * @param action
     * @param params
     */
    public void addAction(ActionType actionTypeCode, String action, LockLevel lockLevel, Integer sourceDirection, Integer targetDirection, List<String> params) {
        addAction(actionTypeCode,action, lockLevel, sourceDirection, targetDirection, params,false);
    }

    public void addAction(ActionType actionTypeCode, String action, LockLevel lockLevel, Integer sourceDirection, Integer targetDirection, List<String> params, boolean isTurn){
        if(actionNodeList == null){
            actionNodeList = new LinkedList<>();
        }
        ActionNode actionNode = new ActionNode();
        actionNode.setActionTypeCode(actionTypeCode);
        actionNode.setLevel(lockLevel);
        actionNode.setSourceAngle(sourceDirection);
        actionNode.setTargetAngle(targetDirection);
        actionNode.setParams(params);
        actionNode.setActionName(action);
        actionNode.setTurnAction(isTurn);
        actionNode.setActionIndex(actionNodeList.size());
        actionNodeList.add(actionNode);
    }


}
