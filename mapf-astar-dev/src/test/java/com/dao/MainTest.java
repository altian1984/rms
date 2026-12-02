package com.dao;

import com.dao.mapc.AStarShortestPath;
import com.dao.mapc.TMap;
import com.dao.mapc.arithmetic.Agent;
import com.dao.mapc.arithmetic.ConflictBasedSearch;
import com.dao.mapc.arithmetic.NodePoint;
import com.dao.mapc.model.NodeState;
import com.dao.mapc.pymap.Assigner;
import com.dao.mapc.pymap.Planner;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Relation;

import java.util.*;

/**
 * @author Jie.Tan
 * @date 2025/1/6 11:48
 */
public class MainTest {


    /**
     *      1(0,0)  -2.0->   2(2,0)
     *        |                |
     *       1.0              2.2
     *        V                V
     *      3(0,-4)  -3.0->   4(2,-4)
     *
     */

    public static void tset1() {
        GraphMap graphMap = new GraphMap();
        graphMap.addLine(new Point("1",0,0),new Point("2",2,0),2.0);
        graphMap.addLine(new Point("1",0,0),new Point("3",0,-4),1.0);
        graphMap.addLine(new Point("2",2,0),new Point("4",2,-4),2.2);
        graphMap.addLine(new Point("3",0,-4),new Point("4",2,-4),3.0);

        AStarShortestPath aStarShortestPath = new AStarShortestPath(graphMap,270,null, null, 0,null,null,null, null);
        TMap tMap = aStarShortestPath.getTMap();
//        tMap.testAddEdge("1", "1_3", 1, 2);
//        tMap.testAddEdge("1", "3_1", 1, 2);
        tMap.testAddEdge("1", "4_3", 1, 2);

        List<Line> path = aStarShortestPath.getPath("1","4",null);

        if(path!=null) {
            for (Line p : path) {
                System.out.print(p.getId() + " -> ");
            }
        }else{
            System.out.print(" 路径为原点 ");
        }
    }

    public static void test11() {
        GraphMap graphMap = TestData.getGraphMap();

        AStarShortestPath aStarShortestPath = new AStarShortestPath(graphMap,270,null, null, 0,null,null,null, null);

        List<Cell> stations = new ArrayList<>();
        Cell cell = new Cell();
        cell.setX(1000);
        cell.setY(1000);
        cell.setLocationId("258");
        stations.add(cell);

        Cell source = new Cell();
        source.setLocationId("141");

        Cell target = new Cell();
        target.setLocationId("151");

        AStarPathDTO aStarPathDTO = aStarShortestPath.getPath(source, null, target,null);
        List<String> path = aStarPathDTO.getPathLocationIds();

        if(path!=null) {
            for (String p : path) {
                System.out.print(p + " -> ");
            }
        }else{
            System.out.print(" 路径为原点 ");
        }
    }

    public static List<NodeState> getTestLaneData() {
        List<NodeState> nodeStates = new ArrayList<>();

        int start = 95;
        for (int i = 0; i < 7; i++) {
            String n = (start + i) + "";
            String edge = n + "_" + (start + i + 1);

            NodeState nodeState = new NodeState();
            nodeState.setOnSingleLane(true);
            nodeState.setNodeId(n);
            if (!edge.equals("101_102")) {
                nodeState.setEdgeId(edge);
            }
            nodeStates.add(nodeState);
        }

        return nodeStates;
    }

    public static void test2() {
        GraphMap graphMap = TestData.getGraphMap();

        Agent agent1 = new Agent("1", "94", "102");
        agent1.setStart(new com.dao.mapc.arithmetic.Point(3675, -7350));
        agent1.setGoal(new com.dao.mapc.arithmetic.Point(13475, -7350));

        Agent agent2 = new Agent("2", "97", "94");
        agent2.setStart(new com.dao.mapc.arithmetic.Point(8575, -7350));
        agent2.setGoal(new com.dao.mapc.arithmetic.Point(3675, -7350));

        ConflictBasedSearch conflictBasedSearch = new ConflictBasedSearch(graphMap, Arrays.asList(agent2, agent1));
        Map<String, List<NodePoint>> solution = conflictBasedSearch.findSolution();
        for (String agentId : solution.keySet()) {
            System.out.println("Agent " + agentId + " Path: " );
            for (NodePoint point : solution.get(agentId)) {
                System.out.println(point + " -> ");
            }
            System.out.println();
        }

    }

    public static void test22() {
        GraphMap graphMap = TestData.getGraphMap();

        Agent agent1 = new Agent("2", "163", "350");
        agent1.setStart(new com.dao.mapc.arithmetic.Point(26950, -3675));
        agent1.setGoal(new com.dao.mapc.arithmetic.Point(35525, -11025));

        Agent agent2 = new Agent("3", "193", "477");
        agent2.setStart(new com.dao.mapc.arithmetic.Point(26950, -4900));
        agent2.setGoal(new com.dao.mapc.arithmetic.Point(7350, -17150));

        ConflictBasedSearch conflictBasedSearch = new ConflictBasedSearch(graphMap, Arrays.asList(agent2, agent1));
        Map<String, List<NodePoint>> solution = conflictBasedSearch.findSolution();
        for (String agentId : solution.keySet()) {
            System.out.println("Agent " + agentId + " Path: " );
            for (NodePoint point : solution.get(agentId)) {
                System.out.println(point + " -> ");
            }
            System.out.println();
        }

    }

    public static void test3() {
        GraphMap graphMap = TestData.getGraphMap();

        com.dao.mapc.pymap.Agent agent1 = new com.dao.mapc.pymap.Agent("1", "94", "102");
//        Agent agent1 = new Agent("1", "94", "102");
        agent1.setStart(new com.dao.mapc.pymap.Point("94",3675, -7350));
        agent1.setGoal(new com.dao.mapc.pymap.Point("102",13475, -7350));
//
//        Agent agent2 = new Agent("2", "102", "94");
        com.dao.mapc.pymap.Agent agent2 = new com.dao.mapc.pymap.Agent("2", "102", "94");
        agent2.setGoal(new com.dao.mapc.pymap.Point("94",3675, -7350));
        agent2.setStart(new com.dao.mapc.pymap.Point("102",13475, -7350));

        List<com.dao.mapc.pymap.Agent> agents = new ArrayList<>();
        agents.add(agent1);
        agents.add(agent2);

        Planner planner = new Planner(graphMap, 1000, new ArrayList<>());

        // 准备起始位置和目标位置列表
//        List<com.dao.mapc.pymap.Point> starts = new ArrayList<>();
//
//        starts.add(new com.dao.mapc.pymap.Point("94",3675, -7350));
//        starts.add(new com.dao.mapc.pymap.Point("102",13475, -7350));
//
//        List<com.dao.mapc.pymap.Point> goals = new ArrayList<>();
//        goals.add(new com.dao.mapc.pymap.Point("94",3675, -7350));
//        goals.add(new com.dao.mapc.pymap.Point("102", 13475, -7350));



        // 定义 AssignmentFunction
//        Planner.AssignmentFunction assignmentFunction = new Planner.AssignmentFunction() {
//            @Override
//            public List<com.dao.mapc.pymap.Agent> assign(List<com.dao.mapc.pymap.Point> starts, List<com.dao.mapc.pymap.Point> goals) {
//                return Assigner.minCost(starts, goals);
//            }
//        };

        // 调用 plan 方法
//        int[][][] paths = planner.plan(agents,
//                10000, 50000, 4, true);
//
//        // 输出结果
//        if (paths.length > 0) {
//            System.out.println("Paths found:");
//            for (int i = 0; i < paths.length; i++) {
//                System.out.println("Agent " + i + " path:");
//                for (int j = 0; j < paths[i].length; j++) {
//                    System.out.println("(" + paths[i][j][0] + ", " + paths[i][j][1] + ")");
//                }
//            }
//        } else {
//            System.out.println("No paths found.");
//        }


    }

    public static void main(String[] args) {

        test11();
    }

}
