package com.dao.entity.path;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 路径动作
 * @author rifeng.wang
 * @date 2022/2/16 8:09 PM
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PathAction implements Serializable {
    private static final long serialVersionUID = 1L;

    private Integer cellId;

    /**
     * 是否包含慢动作
     */
    private Boolean slowActionFlag = false;

    /**
     * 红外交汇点
     */
    private Boolean infraredFlag = false;

    /**
     * 是否Nochange事件点
     */
    private Boolean noChangeCellFlag = true;

    /**
     * 斜线跑flag
     */
    private Boolean obliqueLineFlag;

    /**
     * 事件，锁格暂停，等待点协议，等等非小车真实动作
     */
    private Map<String, ActionNode> cellEventAction;


    /**
     * 逻辑区ID
     */
    private Integer logicId;

    /**
     * 锁格信息
     */
    private PathNode pathNode;

    /**
     * 添加事件动作
     *
     * @param action
     * @param params
     */
    public void addEventAction(String action, List<String> params) {
        if (this.cellEventAction==null){
            cellEventAction = new HashMap<>(3);
        }
        if (Event.Event.getCode().equals(action)){
            ActionNode actionDetail = cellEventAction.get(Event.Event.getCode());
            if (actionDetail!=null){
                List<String> actionParams = new ArrayList<>(actionDetail.getParams());
                actionDetail.setParams(actionParams);

                String eventTypes = actionParams.get(0);
                actionParams.remove(0);
                eventTypes = eventTypes + "-" + params.get(0);
                actionParams.add(0,eventTypes);
                return;
            }
        }
        ActionNode actionDetail = new ActionNode();
        actionDetail.setActionName(action);
        actionDetail.setParams(params);
        cellEventAction.put(action, actionDetail);
    }
}
