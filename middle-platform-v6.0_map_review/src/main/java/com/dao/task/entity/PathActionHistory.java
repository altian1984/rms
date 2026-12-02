package com.dao.task.entity;

import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.msg.VehicleNoChangeDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PathActionHistory {

    private List<Map<Integer,Integer>> currentCellCount;

    private String executeLocation;

    private long timeStamp;

    //任务路径点位
    private List<OrderNode> orderNodes;//基准路径不会改变，判断需要分支路径，那么替换完后的路径发送给rcs

    //任务路径线
    private List<OrderEdge> orderEdges;//基准路径不会改变，判断需要分支路径，那么替换完后的路径发送给rcs
}
