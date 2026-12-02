package com.dao.traffic.cbs.model;

import com.dao.dto.base.vda5050.OrderNode;
import lombok.Data;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2025/3/6 10:49
 */
@Data
public class CBSTrafficJamResult {

    int code; // 0：不拥堵，1：拥堵
    int totalTrafficJamCost; // 总的堵车成本
    int score; // 最终得分
    List<String> nodeIds; // 节点id

    OrderNode orderNode;
    OrderNode nextOrderNode;

    public CBSTrafficJamResult() {

    }
}
