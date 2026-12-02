package com.dao.traffic.cbs.util;

import com.dao.dto.base.vda5050.ActionState;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.mapc.model.NodeState;
import com.dao.mapc.type.LaneOrder;
import com.dao.traffic.PathActionTask;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author Jie.Tan
 * @date 2025/2/13 15:55
 */
public class CBSUtil {

    public static boolean areIntegersEqual(Integer num1, Integer num2) {
//        if (num1 == null && num2 == null) {
//            return true;
//        }
        if (num1 == null || num2 == null) {
            return false;
        }
        return num1.equals(num2);
    }

    public static NodeState getNodeState(String nodeId, String nextNodeId) {
        NodeState nodeState = new NodeState();
        nodeState.setOnSingleLane(true);
        nodeState.setNodeId(nodeId);
        if (nextNodeId != null) {
            String edge = nodeId + "-" + nextNodeId;
            nodeState.setEdgeId(edge);
        }
        return nodeState;
    }

    public static LaneOrder checkOrder(List<String> list, String str1, String str2) {
        int index1 = -1;
        int index2 = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).equals(str1)) {
                index1 = i;
            }
            if (list.get(i).equals(str2)) {
                index2 = i;
            }
        }
        if (index1!= -1 && index2!= -1) {
            if (index1 < index2) {
                return LaneOrder.ASCENDING;
            } else {
                return LaneOrder.DESCENDING;
            }
        } else {
            return LaneOrder.UNORDERED;
        }
    }

    public static String getAreaIdByPathAction(PathActionTask pathActionTask) {

        return pathActionTask.getSiteId() + "_" + pathActionTask.getMatrixMapId() + "_" + pathActionTask.getMapScopeCode();
    }

    /**
     * Checks if two lists of strings are equal.
     * Two lists are considered equal if they are both null, or if they have the same size and
     * all corresponding elements are equal.
     *
     * @param list1 the first list of strings to compare
     * @param list2 the second list of strings to compare
     * @return true if the lists are equal, false otherwise
     */
    public static boolean areListsEqual(List<String> list1, List<String> list2) {
        if (list1 == null && list2 == null) {
            return true;
        }

        if (list1 == null || list2 == null || list1.size() != list2.size()) {
            return false;
        }

        for (int i = 0; i < list1.size(); i++) {
            if (!Objects.equals(list1.get(i), list2.get(i))) { // 使用Objects.equals处理null值
                return false;
            }
        }

        return true;
    }

    /**
     * Filters the list of OrderNode objects to find the running nodes.
     * A node is considered a running node if it is either the current node or it has been released,
     * and it is not in the FINISHED action state (except for the current node).
     *
     * @param orderNodes    the list of OrderNode objects to be filtered
     * @param currentNodeId the ID of the current node
     * @return a list of running OrderNode objects
     */
    public static List<OrderNode> getRunningNodes(List<OrderNode> orderNodes, String currentNodeId) {
        // Initialize a new list to store the running nodes
        List<OrderNode> runningNodes = new ArrayList<>();

        // Iterate through each OrderNode in the input list
        for (OrderNode orderNode: orderNodes) {
            // Check if the action state of the node is FINISHED
            boolean isFinish = ActionState.FINISHED.equals(orderNode.getActionState());
            // Check if the node has been released
            boolean isReleased = orderNode.isReleased();
            // Check if the node ID matches the current node ID
            boolean isCurrentNode = StringUtils.equals(orderNode.getNodeId(), currentNodeId);

            // Skip the node if it is in the FINISHED state and not the current node
            if (isFinish && (!isCurrentNode)) {
                continue;
            }

            // Add the node to the running nodes list if it is the current node or has been released
            if (isCurrentNode || isReleased) {
                runningNodes.add(orderNode);
            }
        }

        // Return the list of running nodes
        return runningNodes;
    }
}
