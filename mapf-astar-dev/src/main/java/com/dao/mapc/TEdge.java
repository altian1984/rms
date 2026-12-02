package com.dao.mapc;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author Jie.Tan
 * @date 2025/1/3 11:08
 */
@Data
@NoArgsConstructor
public class TEdge {
    String edgeId;
    Map<String, TimeInfo> timeInfoMap = new ConcurrentHashMap<>();

    public TEdge(String edgeId) {
        this.edgeId = edgeId;
    }

}
