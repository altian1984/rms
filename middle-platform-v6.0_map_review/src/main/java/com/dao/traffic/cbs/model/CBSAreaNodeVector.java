package com.dao.traffic.cbs.model;

import com.dao.mapc.model.NodeVector;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

/**
 * @author Jie.Tan
 * @date 2025/2/14 10:52
 */
@Data
@NoArgsConstructor
public class CBSAreaNodeVector {

    // 点位向量数据
    public Map<String, NodeVector> nodeVectorMap = new NullSafeConcurrentMap<>();
}
