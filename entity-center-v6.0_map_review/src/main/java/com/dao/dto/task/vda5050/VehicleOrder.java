package com.dao.dto.task.vda5050;

import com.dao.dto.base.vda5050.ActionParameter;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2022/4/1 3:22 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehicleOrder {
    Integer headerId; // Header ID of the message. The headerId is defined per topic and incremented by 1 with each sent (but not necessarily received) message.
    String timestamp; // Timestamp (ISO 8601, UTC); YYYY-MM- DDTHH:mm:ss.ssZ (e.g.“2017-04- 15T11:40:03.12Z”)
    String version; // Version of the protocol [Major].[Minor].[Patch] (e.g. 1.3.2)
    String manufacturer; // Manufacturer of the Vehicle
    String serialNumber; // Serial number of the Vehicle
    String orderId;
    Integer orderUpdateId;
    String zoneSetId;

    List<OrderNode> nodes;
    List<OrderEdge> edges;

    /**
     * 获取VehicleOrder中小车要执行的路径信息
     *
     * @return
     */
    public String getOrderActionsDesc() {
        StringBuilder res = new StringBuilder();
        List<OrderNode> nodes = this.getNodes();
        List<OrderEdge> edges = this.getEdges();
        for (int index = 0; index < nodes.size(); index++) {
            OrderNode orderNode = nodes.get(index);
            OrderEdge orderEdge = null;
            if (!CollectionUtils.isEmpty(edges) && index < edges.size()) {
                orderEdge = edges.get(index);
            }
            if (!CollectionUtils.isEmpty(orderNode.getActions())) {
                res.append(orderNode.getNodeId()).append(getActionDesc(orderNode.getActions()));
            }
            if (null != orderEdge) {
                res.append(orderEdge.getEdgeId()).append(getActionDesc(orderEdge.getActions()));
            }
        }
        return res.toString();
    }

    public String getActionDesc(List<VehicleAction> actionList) {
        StringBuilder res = new StringBuilder();
        if (CollectionUtils.isEmpty(actionList)) {
            return "";
        }
        for (VehicleAction action : actionList) {
            if (!action.isReleased()) {
                res.append("-");
            }
            res.append(action.getActionId());
            if (!CollectionUtils.isEmpty(action.getActionParameters())) {
                res.append("(");
                List<ActionParameter> actionParameterList = action.getActionParameters();
                for (int i = 0; i < actionParameterList.size(); i++) {
                    ActionParameter actionParameter = actionParameterList.get(i);
                    res.append(actionParameter.getValue());
                    if (i != actionParameterList.size() - 1) {
                        res.append(" ");
                    }
                }
                res.append(")");
            }
            res.append(";");
        }
        return res.toString();
    }
}
