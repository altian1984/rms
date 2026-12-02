package com.dao.traffic.lock;

import com.dao.dto.base.vda5050.OrderNode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BatchLockNode {

    private String areaCode;

    List<OrderNode> orderNodeList;

    public void addOrderNode(OrderNode orderNode){
        if(areaCode == null){
            areaCode = orderNode.getAreaCode();
        }
        if(orderNodeList == null){
            orderNodeList = new ArrayList<>();
        }
        orderNodeList.add(orderNode);
    }
}
