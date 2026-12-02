package com.dao.util.ctu;

import com.dao.entity.geometry.Dimension;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2025/7/11 16:42
 */
public class TaskPathTimeModel {

    String taskId; //任务id
    Dimension dimension; //车辆几何模型
    List<NodeTimeModel> nodeTimeModelList = new ArrayList<>(); //节点时间模型

    Map<Integer, Integer> nodeArriveTime = new HashMap<>(); //节点到达时间

    int totalTime; //总时间

    public TaskPathTimeModel() {
    }

    public TaskPathTimeModel(String taskId, Dimension dimension, List<NodeTimeModel> nodeTimeModelList) {
        this.taskId = taskId;
        this.dimension = dimension;
        this.nodeTimeModelList = nodeTimeModelList;
        initArriveTime();
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public Dimension getDimension() {
        return dimension;
    }

    public void setDimension(Dimension dimension) {
        this.dimension = dimension;
    }

    public List<NodeTimeModel> getNodeTimeModelList() {
        return nodeTimeModelList;
    }

    public void setNodeTimeModelList(List<NodeTimeModel> nodeTimeModelList) {
        this.nodeTimeModelList = nodeTimeModelList;
    }

    public void initArriveTime() {
        int arriveTime = 0;
        for (int i = 0; i < nodeTimeModelList.size(); i++) {
            NodeTimeModel nodeTimeModel = nodeTimeModelList.get(i);
            arriveTime += nodeTimeModel.getStayTime();
            totalTime += arriveTime + nodeTimeModel.getStayTime();
            nodeTimeModel.setArriveTime(arriveTime);
            nodeTimeModel.setLeaveTime(arriveTime + nodeTimeModel.getStayTime());

            if (i > 0) {
                nodeTimeModel.setPreNodeId(nodeTimeModelList.get(i - 1).getNodeId());
            }
            if (i < nodeTimeModelList.size() - 1) {
                nodeTimeModel.setNextNodeId(nodeTimeModelList.get(i + 1).getNodeId());
            }
            arriveTime++;
        }
    }

    public int getTotalTime() {
        return totalTime;
    }

    public NodeTimeModel getNodeTimeModelByTime(int t) {
        for (NodeTimeModel nodeTimeModel: nodeTimeModelList) {
            if (nodeTimeModel.getArriveTime() <= t && nodeTimeModel.getLeaveTime() >= t) {
                return nodeTimeModel;
            }
        }
        return null;
    }

}
