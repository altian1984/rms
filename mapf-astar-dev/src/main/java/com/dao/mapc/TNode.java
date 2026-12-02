package com.dao.mapc;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 到点时间
 * @author Jie.Tan
 * @date 2025/1/3 11:02
 */
@Data
public class TNode {
    String nodeId; // 1 节点ID

    Map<String, TimeInfo> timeInfoMap = new HashMap<>();

    public TNode(String nodeId) {
        this.nodeId = nodeId;
    }
}
