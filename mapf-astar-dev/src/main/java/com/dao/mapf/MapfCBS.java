package com.dao.mapf;
import com.dao.entity.lock.LockCell;
import com.dao.mapf.inter.ActionBuilderInter;
import com.dao.mapf.inter.Configuration;
import com.dao.mapf.inter.Mapf;
import com.dao.mapf.pojo.Agent;
import com.dao.mapf.pojo.map.GraphMap;

import java.util.*;
public class MapfCBS implements Mapf {


	private int[][] grid; // 网格地图
	private int numRows; // 行数
	private int numCols; // 列数
	private List<Agent> agents; // 智能体列表
	private int[][] paths; // 路径数组

	MapfCBS(int[][] grid, List<Agent> agents, int numRows, int numCols) {
		this.grid = grid;
		this.agents = agents;
		this.numRows = numRows;
		this.numCols = numCols;
		this.paths = new int[agents.size()][];
	}

	public boolean solve() {
//		CBSNode root = new CBSNode(null);
//
//		PriorityQueue<CBSNode> openSet = new PriorityQueue<>((n1, n2) -> n1.cost - n2.cost);
		CBSNode root = null;//TODO
		PriorityQueue<CBSNode> openSet = null;//TODO
		openSet.add(root);

		while (!openSet.isEmpty()) {
			CBSNode currentNode = openSet.poll();

			if (currentNode.isGoal()) {
				constructPaths(currentNode);
				return true;
			}

			if (currentNode.cost < getBestCost(currentNode)) {
				Agent conflictAgent = getConflictAgent(currentNode);
				List<CBSNode> childNodes = currentNode.generateChildNodes(conflictAgent);

				for (CBSNode childNode : childNodes) {
					openSet.add(childNode);
				}
			}
		}

		return false; // 没有找到解决方案
	}

	private int getBestCost(CBSNode node) {
		int cost = 0;
		for (Agent agent : agents) {
			cost += getPathLength(node.getPath(agent));
		}
		return cost;
	}

	private Agent getConflictAgent(CBSNode node) {
		for (Agent agent : agents) {
			if (node.hasConflict(agent)) {
				return agent;
			}
		}
		return null;
	}

	private void constructPaths(CBSNode goalNode) {
		for (int i = 0; i < agents.size(); i++) {
			Agent agent = agents.get(i);
			CBSNode currentNode = goalNode;

			List<Integer> path = new ArrayList<>();
			while (currentNode != null) {
				path.add(0, currentNode.getAction(agent));
				currentNode = currentNode.getParent(agent);
			}

			paths[i] = new int[path.size()];
			for (int j = 0; j < path.size(); j++) {
				paths[i][j] = path.get(j);
			}
		}
	}

	private int getPathLength(List<Integer> path) {
		int length = 0;
		for (int action : path) {
			if (action % 2 == 0) {
				length++; // 直线移动
			} else {
				length += 2; // 对角线移动
			}
		}
		return length;
	}

	public int[][] getPaths() {
		return paths;
	}

	public static void main(String[] args) {
		int[][] grid = {
				{1, 1, 1, 1, 1},
				{1, 0, 1, 1, 1},
				{1, 1, 0, 1, 1},
				{1, 1, 1, 1, 1},
				{1, 1, 1, 1, 1}
		};

		List<Agent> agents = Arrays.asList(
				new Agent("0"),
				new Agent("1")
		);

		int numRows = grid.length;
		int numCols = grid[0].length;

		MapfCBS cbs = new MapfCBS(grid, agents, numRows, numCols);
		boolean solutionFound = cbs.solve();

		if (solutionFound) {
			int[][] paths = cbs.getPaths();
			for (int i = 0; i < paths.length; i++) {
				System.out.print("Agent " + i + " Path: ");
				for (int j = 0; j < paths[i].length; j++) {
					System.out.print(paths[i][j] + " ");
				}
				System.out.println();
			}
		} else {
			System.out.println("No solution found.");
		}
	}

	public void refresh(List<Agent> agentList, GraphMap graphMap, ActionBuilderInter actionBuilder, List<String> blockPointIDs, List<String> blockedLineIDs, Map<String, Double> pointExtraCost, Map<String, Double> lineExtraCost, List<LockCell> controlShapes, Configuration configuration) {


	}

	@Override
	public void refresh(List<Agent> agentList, ActionBuilderInter actionBuilder, List<String> blockPointIDs, List<String> blockedLineIDs, Map<String, Double> pointExtraCost, Map<String, Double> lineExtraCost, List<LockCell> controlShapes, Configuration configuration) {

	}
}

