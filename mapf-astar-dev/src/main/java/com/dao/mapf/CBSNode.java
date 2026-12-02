package com.dao.mapf;

import com.dao.mapf.pojo.Agent;
import com.dao.mapf.pojo.PathLine;

import java.util.*;

public class CBSNode {
	private Map<Agent, List<PathLine>> pathsSolution;
	private CBSNode parent; //记录一下，方便拿父节点的约束。
	private List<PathLine> constrianedPath;//记录本次作为保留的车的路径，约束后面车不能和这个冲突
	private String constrianedAgentId;//保留车辆的ID，如果后面车辆对比的时候，是自己的话就忽略。注意后续对比的时候，要用临时内存记录是否已经判断过该constrianedAgentId
	//判断过，则跳过，车辆路径有变化了。否则要用deep copy来记录这个信息 （TODO 如果路径有变化了）
	double cost;
    Map<Agent, List<Integer>> paths;


	public  List<Integer> getPath(Agent agent){
		return paths.get(agent);
	}

	private CBSNode(CBSNode parent) {
		this.paths = new HashMap<>(parent.paths);
		this.parent = parent;
		this.cost = 0;
	}

	List<CBSNode> generateChildNodes(Agent agent) {
		List<Integer> path = paths.get(agent);
		List<CBSNode> childNodes = new ArrayList<>();

		for (int action : getPossibleActions(agent, path)) {
			CBSNode childNode = new CBSNode(this);
			childNode.paths.get(agent).add(action);
			childNode.cost = calculateCost();
			childNodes.add(childNode);
		}

		return childNodes;
	}

	private List<Integer> getPossibleActions(Agent agent, List<Integer> path) {
//		int x = agent.getStartX();
//		int y = agent.getStartY();
//
//		for (int action : path) {
//			if (action == 0) {
//				x++;
//			} else if (action == 1) {
//				y++;
//			} else if (action == 2) {
//				x--;
//			} else if (action == 3) {
//				y--;
//			}
//		}
//
//		List<Integer> possibleActions = new ArrayList<>();
//
//		if (x + 1 < numCols && grid[x + 1][y] != 0) {
//			possibleActions.add(0); // 向右移动
//		}
//		if (y + 1 < numRows && grid[x][y + 1] != 0) {
//			possibleActions.add(1); // 向下移动
//		}
//		if (x - 1 >= 0 && grid[x - 1][y] != 0) {
//			possibleActions.add(2); // 向左移动
//		}
//		if (y - 1 >= 0 && grid[x][y - 1] != 0) {
//			possibleActions.add(3); // 向上移动
//		}
//
//		return possibleActions;
		return null;
	}

	boolean isGoal() {
		for (List<Integer> path : paths.values()) {
			if (path.isEmpty()) {
				return false;
			}
		}
		return true;
	}

	boolean hasConflict(Agent agent) {
		List<Integer> path = paths.get(agent);

		for (Agent otherAgent : paths.keySet()) {
			if (otherAgent != agent) {
				List<Integer> otherPath = paths.get(otherAgent);
				if (!Collections.disjoint(path, otherPath)) {
					return true;
				}
			}
		}

		return false;
	}

	private boolean markConflictActions(Agent a, Agent b){
		//双层循环 对比所有动作形状，判断是否有碰撞。 O(m*n)复杂度  TODO 利用类似KMP算法，对数据排序等方式，实现线性复杂度
//		for(a.getPath()){
//			for(b.getPath()){
//
//			}
//		}
		return false;

	 }

	private int calculateCost() {
		int cost = 0;
		for (List<Integer> path : paths.values()) {
			cost += path.size();
		}
		return cost;
	}

	CBSNode getParent(Agent agent) {
		CBSNode parentNode = parent;

		while (parentNode != null && parentNode.paths.get(agent).isEmpty()) {
			parentNode = parentNode.parent;
		}

		return parentNode;
	}

	int getAction(Agent agent) {
		if (parent == null) {
			return -1; // 起始节点无动作
		}

		List<Integer> path = parent.paths.get(agent);
		List<Integer> newPath = paths.get(agent);

		if (newPath.size() <= path.size()) {
			return newPath.get(newPath.size() - 1);
		}

		return newPath.get(path.size());
	}
}