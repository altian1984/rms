package com.dao.mapf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConflictDetection {

	private Map<String,List<String>> adjList;

	int size;

	public ConflictDetection(int size) {
		this.size = size;
		adjList = new HashMap<>();
		for (int i = 0; i < size; i++) {
			adjList.put(i+"", new ArrayList<>(size));
		}
	}

	public void addDependency(String agentId, String depAgentId) {
		adjList.get(agentId).add(depAgentId);
	}

	public boolean hasCycle() {
		boolean[] visited = new boolean[size];
		boolean[] visiting = new boolean[size];

		for (int i = 0; i < size; i++) {
			if (!visited[i] && hasCycleUtil(i, visited, visiting)) {
				return true;
			}
		}

		return false;
	}

	private boolean hasCycleUtil(int node, boolean[] visited, boolean[] visiting) {
		visiting[node] = true;

		for (String neighbor : adjList.get(node)) {
			if (visiting[new Integer(neighbor)]) {
				return true;
			}
			if (!visited[new Integer(neighbor)] && hasCycleUtil(new Integer(neighbor), visited, visiting)) {
				return true;
			}
		}

		visiting[node] = false;
		visited[node] = true;

		return false;
	}
}

//	public static void main(String[] args) {
//		DirectedGraph graph = new DirectedGraph(4);
//		graph.addEdge(0, 1);
//		graph.addEdge(1, 2);
//		graph.addEdge(2, 3);
//		graph.addEdge(3, 1);
//
//		boolean hasCycle = graph.hasCycle();
//		System.out.println("Does the graph have a cycle? " + hasCycle);


