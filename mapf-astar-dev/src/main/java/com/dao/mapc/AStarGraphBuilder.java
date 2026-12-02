package com.dao.mapc;

import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.mapc.AStarGraphDTO;
import com.dao.mapc.AStarShortestPath;
import com.dao.mapc.model.LaneData;
import com.dao.mapc.model.LineSourceData;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.LineType;
import com.dao.mapf.pojo.map.Point;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.Relation;
import com.dao.matrixMap.entity.ScopeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;
import io.vertx.core.json.JsonObject;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AStarGraphBuilder {

    @Getter
    private static Map<String, AStarGraphDTO> aStarGraphDTOMap;

    @Getter
    private static Map<String, List<LaneData>> laneDataListMap = new ConcurrentHashMap<>();

    private static Map<String, Map<String, Cell>> sitesCellsMap = new ConcurrentHashMap<>();

    private static Map<Integer, Integer> costMap = new HashMap();

    private static Boolean isHeavyBlockStoreCell = true;

    private static Integer heavyStoreCellCost = 100;

    private static List<String> preferHeavyStoreCells = null;

    public AStarGraphBuilder(){

    }
    public AStarGraphBuilder(Integer greenCost, Integer blueCost, Integer yellowCost, Integer redCost) {
        costMap.put(10, greenCost);
        costMap.put(20, blueCost);
        costMap.put(100, yellowCost);
        costMap.put(1000, redCost);
    }

    public AStarGraphBuilder(Integer greenCost, Integer blueCost, Integer yellowCost, Integer redCost, Boolean isHeavyBlockStoreCell, Integer heavyStoreCellCost, List<String> preferHeavyStoreCells) {
        costMap.put(10, greenCost);
        costMap.put(20, blueCost);
        costMap.put(100, yellowCost);
        costMap.put(1000, redCost);
        this.isHeavyBlockStoreCell = isHeavyBlockStoreCell;
        this.heavyStoreCellCost = heavyStoreCellCost;
        this.preferHeavyStoreCells = preferHeavyStoreCells;
    }

    /**
     * 创建用于计算空车路径的JGraph地图对象
     *
     * @param map
     * @return
     */
    public AStarShortestPath getGraphMap(MatrixMap map, String scopeCode, int emptyHighwayCoefficient, int turnCoefficient,
                                                      Integer agvDirection, Map<String, String> blockLines, Map<String, String> blockPoints,
                                                      Map<String, Double> stopCost, VehicleNoChangeDTO vehicleNoChangeDTO) {
        if (null == agvDirection) {
            agvDirection = -1;
        }

        GraphMap graphMap = null;
        AStarGraphDTO aStarGraphDTO = null;
        if (null != aStarGraphDTOMap) {
            aStarGraphDTO = aStarGraphDTOMap.get(map.getSiteId() + "_" + map.getId() + "_" + scopeCode);
        } else {
            aStarGraphDTOMap = new HashMap<>();
        }
        if (null != aStarGraphDTO && !aStarGraphDTO.getUpdateTime().isBefore(map.getLocalUpdateTime())) {
            graphMap = aStarGraphDTO.getGraphMap();
        } else {
            GraphMap baseGraph = getEmptyGraph(map, scopeCode, emptyHighwayCoefficient);
            aStarGraphDTO = new AStarGraphDTO();
            aStarGraphDTO.setGraphMap(baseGraph);
            aStarGraphDTO.setUpdateTime(LocalDateTime.now());
            aStarGraphDTOMap.put(map.getSiteId() + "_" + map.getId() + "_" + scopeCode, aStarGraphDTO);
            graphMap = aStarGraphDTO.getGraphMap();
            try {
                List<LaneData> laneDataList = AStarShortestPath.analysePointsInLane(graphMap);
                laneDataList.removeIf(laneData -> laneData.getPointIds().size() <= 3);
                laneDataListMap.put(map.getSiteId() + "_" + map.getId() + "_" + scopeCode, laneDataList);
            }
            catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }

//        long time = System.currentTimeMillis();
//
//        addExtraGraphEdge(graphEdgeDTOS, graphMap);
//
//        try {
//            Map<String, LineSourceData> lineSourceDataMap = new HashMap<>();
//            Gson gson = new Gson();
//            Map<String, Point> pointMap = graphMap.getPointMap();
//            Set<String> keySet = pointMap.keySet();
//            for (String key: keySet) {
//                Point point = pointMap.get(key);
//
//                Set<Line> inLines = point.getInLines();
//                Set<Line> outLines = point.getOutLines();
//
//                for (Line line: inLines) {
//                    String lineId = line.getId();
//                    Point source = new Point(line.getSource().getId(), line.getSource().getX(), line.getSource().getY());
//                    Point target = new Point(line.getTarget().getId(), line.getTarget().getX(), line.getTarget().getY());
//                    double cost = line.getCost();
//                    LineSourceData lineSourceData = new LineSourceData(lineId, source, target, cost);
//                    lineSourceDataMap.put(lineId, lineSourceData);
//                }
//                for (Line line: outLines) {
//                    String lineId = line.getId();
//                    Point source = new Point(line.getSource().getId(), line.getSource().getX(), line.getSource().getY());
//                    Point target = new Point(line.getTarget().getId(), line.getTarget().getX(), line.getTarget().getY());
//                    double cost = line.getCost();
//                    LineSourceData lineSourceData = new LineSourceData(lineId, source, target, cost);
//                    lineSourceDataMap.put(lineId, lineSourceData);
//                }
//            }
//
//            String jsonString = gson.toJson(lineSourceDataMap);
//            System.out.println(jsonString);
//        } catch (Exception e) {
//            System.out.println(e.getMessage());
//        }

        AStarShortestPath aStarShortestPath = new AStarShortestPath(graphMap, agvDirection, null, null, turnCoefficient,
                blockLines, blockPoints, stopCost, vehicleNoChangeDTO);
        String areaId = map.getSiteId() + "_" + map.getId() + "_" + scopeCode;
        if (laneDataListMap.containsKey(areaId)) {
            aStarShortestPath.setLaneDataList(laneDataListMap.get(areaId));
        }
        return aStarShortestPath;
    }

    /**
     * Add extra graph edge
     *
     * @param graphEdgeDTOS
     * @param graph
     */
//    private void addExtraGraphEdge(List<GraphEdgeDTO> graphEdgeDTOS, GraphMap graph) {
//        if (null != graphEdgeDTOS && graphEdgeDTOS.size() > 0) {
//            for (GraphEdgeDTO graphEdgeDTO : graphEdgeDTOS) {
//                Cell elevatorPathCell = graphEdgeDTO.getElevatorPathCell();
//                Cell innerPathCell = graphEdgeDTO.getInnerPathCell();
//                if (null != elevatorPathCell && null != innerPathCell) {
//                    graph.addLine(new Point(elevatorPathCell.getId().toString(), elevatorPathCell.getX(), elevatorPathCell.getY()),
//                            new Point(innerPathCell.getId().toString(), innerPathCell.getX(), innerPathCell.getY()),
//                            Double.valueOf(graphEdgeDTO.getCost()));
//                    graph.addLine(new Point(innerPathCell.getId().toString(), innerPathCell.getX(), innerPathCell.getY()),
//                            new Point(elevatorPathCell.getId().toString(), elevatorPathCell.getX(), elevatorPathCell.getY()),
//                            Double.valueOf(graphEdgeDTO.getCost()));
//                }
//            }
//        }
//    }

    /**
     * 创建用于计算空车路径的JGraph地图对象
     *
     * @param scopeCode
     * @return
     */
    public GraphMap getEmptyGraph(MatrixMap map, String scopeCode, int emptyHighwayCoefficient) {
        GraphMap graph = new GraphMap();

        Map<String, Cell> cells = map.getCellMap();

        List<Integer> storeCells = new ArrayList<>();
        List<Integer> blockCells = new ArrayList<>();
        if (null != map.getRouteMap()) {
            ScopeInfo scope = map.getRouteMap().get(scopeCode);
            if (null != scope) {
                Map<String, Relation> relations = scope.getRelationMap();
                if (null != relations) {
                    Iterator<Map.Entry<String, Relation>> relationIterator = relations.entrySet().iterator();
                    while (relationIterator.hasNext()) {
                        Integer cost = -1;
                        Map.Entry<String, Relation> relationEntry = relationIterator.next();
                        if (null == relationEntry) {
                            continue;
                        }
                        Relation relation = relationEntry.getValue();
                        if (null == relation) {
                            continue;
                        }
                        if (null != relation.getDisabled() && relation.getDisabled()) {
                            continue;
                        }
                        if (null != relation.getDistance()) {
                            cost = relation.getDistance() * costMap.get(relation.getCost());
                            if (blockCells != null && blockCells.contains(relation.getTarget())) {
                                continue;
                            }
                            if (blockCells != null && blockCells.contains(relation.getSource())) {
                                continue;
                            }
                            if (null != cost && cost.intValue() != -1) {
                                if (storeCells != null && storeCells.contains(relation.getTarget())) {
                                } else {
                                    cost = cost * emptyHighwayCoefficient;
                                }
                                Cell source = cells.get(String.valueOf(relation.getSource()));
                                Cell target = cells.get(String.valueOf(relation.getTarget()));
                                LineType lineType = LineType.STRAIGHT_LINE;
                                if ("StraightPath".equalsIgnoreCase(relation.getType())) {
                                    lineType = LineType.STRAIGHT_LINE;
                                } else if ("BezierPath".equalsIgnoreCase(relation.getType())) {
                                    lineType = LineType.BEZIER_LINE;
                                } else {
                                    lineType = LineType.STRAIGHT_LINE;
                                }
                                graph.addLine(new Point(source), new Point(target), Double.valueOf(cost),
                                        relation.getSourceAngle(), relation.getAngle(), relation.getRelationId(),
                                        lineType, relation.getAngleDeviation(), relation);
                            }
                        }
                    }
                }
            }
        }

        return graph;

    }
}
