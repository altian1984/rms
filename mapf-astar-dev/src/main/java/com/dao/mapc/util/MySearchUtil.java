package com.dao.mapc.util;

import com.dao.mapc.arithmetic.Agent;
import com.dao.mapc.arithmetic.ConflictBasedSearch;
import com.dao.mapc.arithmetic.NodePoint;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Relation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Jie.Tan
 * @date 2025/3/31 11:43
 */
public class MySearchUtil {

    public static Map<String, List<NodePoint>> conflictBasedSearch(GraphMap graphMap, List<Agent> agents) {
        ConflictBasedSearch conflictBasedSearch = new ConflictBasedSearch(graphMap, agents);
        Map<String, List<NodePoint>> solution = conflictBasedSearch.findSolution();
        return solution;
    }

    public static Map<String, AStarPathDTO> conflictBasedSearchPathDTO(GraphMap graphMap, List<Agent> agents) {
        Map<String, List<NodePoint>> search = MySearchUtil.conflictBasedSearch(graphMap, agents);
        // 将search转换为Map<String, AStarPathDTO>
        Map<String, AStarPathDTO> result = new HashMap<>();
        for (Map.Entry<String, List<NodePoint>> entry : search.entrySet()) {
            List<NodePoint> nodePoints = entry.getValue();
            // 遍历nodePoints，将其转换为AStarPathDTO
            List<Relation> relations = new ArrayList<>();
            List<String> pathLocationIds = new ArrayList<>();
            for (NodePoint nodePoint : nodePoints) {
                pathLocationIds.add(nodePoint.getNodeId());
                Point point = graphMap.getPointMap().get(nodePoint.getNodeId());
                if (point != null) {
                    for (Line line : point.getOutLines()) {
                        // 校验line的目标点是否和下个NodePoint的nodeId一致
                        NodePoint nextNodePoint = nodePoints.get(nodePoints.indexOf(nodePoint) + 1);
                        if (!StringUtils.equals(line.getTarget().getId(), nextNodePoint.getNodeId())) {
                            continue;
                        }
                        // 校验line的ref是否为Relation
                        if (line.getRef() instanceof Relation) {
                            Relation relation = (Relation) line.getRef();
                            relations.add(relation);
                            break;
                        }
                    }
                }
            }
            if (!CollectionUtils.isEmpty(relations)) {
                result.put(entry.getKey(), new AStarPathDTO(pathLocationIds, relations));
            }
        }
        return result;
    }


}
