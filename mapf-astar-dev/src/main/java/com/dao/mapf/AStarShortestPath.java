package com.dao.mapf;

import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.mapf.inter.Action;
import com.dao.mapf.inter.ActionBuilderInter;
import com.dao.mapf.inter.Configuration;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Relation;
import org.jheaps.AddressableHeap;
import org.jheaps.tree.PairingHeap;
import org.springframework.util.CollectionUtils;

import java.util.*;

public class AStarShortestPath{
	// List of open nodes
	private AddressableHeap<Double, Line> openList =  new PairingHeap();;
	private Map<Line, AddressableHeap.Handle<Double, Line>> lineToHeapNodeMap = new HashMap<>();

	// List of closed nodes
	private Set<Line> closedList = new HashSet<>();

	// Mapping of nodes to their g-scores (g(x)).
	private Map<Line, Double> gScoreMap = new HashMap<>();

	// Predecessor map: mapping of a node to a line that leads to its
	// predecessor on its shortest path towards the target point
	private Map<Line, Line> resultPath = new HashMap<>();

	// Counter which keeps track of the number of expanded nodes
	private int numberOfExpandedLines = 0;

	// Comparator for comparing doubles with tolerance
	private Comparator<Double> comparator;

	private GraphMap graphMap;

	private Point sourcePoint;

	private Point targetPoint;

	private double targetScore;

	private int robotStartAngle = 0;

	private ActionBuilderInter actionBuilderInter;

	private String taskStepId;

	private List<Action> agentRestriction;

	private double turnCoefficient = Configuration.TURN_COEFFICIENT;

	//计算路径时候看是否需要禁用线或者改变成本 key是id
	private Map<String, String> blockLines = new HashMap<>();

	private Map<String, String> blockPoints = new HashMap<>();

	private Map<String, Double> stopCost = new HashMap<>();

	private VehicleNoChangeDTO vehicleNoChangeDTO;

	//TODO Windowed Space Time A*
//TODO 单轮CBS 同一车辆寻路，可以重复使用A*么，可以加速么？
	/**
	 * Create a new instance of the A* shortest path algorithm.
	 * @param graphMap
	 * @param robotStartAngle
	 * @param actionBuilderInter 生成路径动作对象的工厂
	 * @param taskStepId
	 */
	public AStarShortestPath(GraphMap graphMap, int robotStartAngle, ActionBuilderInter actionBuilderInter, String taskStepId,
							 int turnCoefficient, Map<String, String> blockLines, Map<String, String> blockPoints, Map<String, Double> stopCost, VehicleNoChangeDTO vehicleNoChangeDTO){
		this.graphMap = graphMap;
		this.robotStartAngle = robotStartAngle;
		this.actionBuilderInter = actionBuilderInter;
		this.taskStepId = taskStepId;
		if (turnCoefficient >0) {
			this.turnCoefficient = turnCoefficient;
		}
		if (null != blockLines) {
			this.blockLines = blockLines;
		}
		if (null != blockPoints) {
			this.blockPoints = blockPoints;
		}
		this.stopCost = stopCost;
		this.vehicleNoChangeDTO = vehicleNoChangeDTO;
	}


	public AStarPathDTO getPath(Cell source, Cell target, List<Action> agentRestriction) {
		String sourcePointId = source.getLocationId();
		String targetPointId = target.getLocationId();
		List<Line> lineList = getPath(sourcePointId, targetPointId , agentRestriction);
		if (!CollectionUtils.isEmpty(lineList)) {
			List<Relation> relations = new ArrayList<>();
			List<String> pathLocationIds = new ArrayList<>();
			int size = lineList.size();
			int endIndex = size - 1;
			for (int index = 0; index < size; index++) {
				Line line = lineList.get(index);
				if (null == line || null == line.getRef()) {
					break;
				}
				Relation relation = (Relation) line.getRef();
				relations.add(relation);
				pathLocationIds.add(relation.getSource());
				if (index == endIndex) {
					pathLocationIds.add(relation.getTarget());
				}
			}
			if (!CollectionUtils.isEmpty(relations)) {
				return new AStarPathDTO(pathLocationIds, relations);
			}
		}
		return null;
	}

	/**
	 * Calculates (and returns) the shortest path from the sourcePointId to the targetPointId
	 *
	 * @param sourcePointId source point id
	 * @param targetPointId target point id
	 * @return the shortest path from sourcePointId to targetPointId
	 */
	/**
	 *Calculates (and returns) the shortest path from the sourcePointId to the targetPointId
	 * @param sourcePointId source point id
	 * @param targetPointId target point id
	 * @param agentRestriction 需要将某辆车的路径作为障碍物来计算路径
	 * @return  the shortest path from sourcePointId to targetPointId
	 */
	public List<Line> getPath(String sourcePointId, String targetPointId ,List<Action> agentRestriction){
		Point sourcePoint = graphMap.findPoint(sourcePointId);
		if(sourcePoint == null) throw new IllegalArgumentException(
				"Source point not contained in the graph map!");

		this.sourcePoint = sourcePoint;
		Point targetPoint = graphMap.findPoint(targetPointId);
		if(targetPoint == null) throw new IllegalArgumentException(
				"Target point not contained in the graph map!");
		this.targetPoint = targetPoint;

		this.agentRestriction =  agentRestriction;

		if (sourcePoint.equals(targetPoint)) {
			return null;
		}

		//先对起始点展开搜索
		expandSourcePoint(sourcePoint);

		do {
			if (numberOfExpandedLines > 300000) {
				throw new RuntimeException("路径算法拼接结果时，循环超过30万次，为了防止内存溢出，终止当前计算");
			}
			if (null == openList || openList.isEmpty()) {
				throw new RuntimeException("没有找到路径，openList为空");
			}
			AddressableHeap.Handle<Double, Line> currentNode = openList.deleteMin();
			lineToHeapNodeMap.remove(currentNode.getValue());
//			if (currentNode.getValue().getSource().equals(sourcePoint)) {
//				// 理论不会有起点，如果有就跳过
//				continue;
//			}
			// 已经遍历到达了终点，就开始build路径
			if (currentNode.getValue().getTarget().equals(targetPoint)) {
				// Build the path
				return this.buildPath();
			}

			// We haven't reached the target point yet; expand the node
			expandLine(currentNode.getValue());
			closedList.add(currentNode.getValue());
		} while (!openList.isEmpty());

		// No path exists from sourcePoint to targetPoint
		return null;
	}

	/**
	 * Returns how many nodes have been expanded in the A* search procedure in its last invocation.
	 * A node is expanded if it is removed from the open list.
	 *
	 * @return number of expanded nodes
	 */
	public int getNumberOfExpandedLines()
	{
		return numberOfExpandedLines;
	}

	private void expandSourcePoint(Point sourcePoint){
		numberOfExpandedLines++;
		Set<Line> outLines = sourcePoint.getOutLines();
		for(Line nextLine : outLines){  //起始点没有之前的点，但是 要判断一下起始车辆的位姿，是否要转，来决定转弯成本。
			if (isBlockLine(nextLine)) {
				continue;
			}
			if(isCircularRangeWithinRange(robotStartAngle,nextLine.getStartDegreeRange(),
					nextLine.getEndDegreeRange(),nextLine.getAngleDeviation())){ //判断角度限制，过滤不符合的路线
//				AddressableHeap.Handle<Double, Line> heapNode = openList.insert(0.0, nextLine);
//				lineToHeapNodeMap.put(nextLine, heapNode);
//				gScoreMap.put(nextLine, 0.0);
				calScore(null, nextLine);
			}
		}
	}

	private void expandLine(Line currentLine){
		numberOfExpandedLines++;
		Set<Line> outLines = currentLine.getTarget().getOutLines();
//		Set<Line> inLines = currentLine.getTarget().getInLines();

		//TODO filter 点
		//TODO 通过形状和时间step来判断是否可选，空间展开？
		for(Line nextLine : outLines){
			if (isBlockLine(nextLine)) {
				continue;
			}
			//TODO 获取最新变更的 cost
			//TODO filter 线
			if(isCircularRangeWithinRange(currentLine.getEndDegreeRange(),nextLine.getStartDegreeRange(),
					nextLine.getEndDegreeRange(),nextLine.getAngleDeviation())){ //判断角度限制，过滤不符合的路线
				calScore(currentLine, nextLine);
			}

		}

	}

	/**
	 * 判断前一个扇形角度范围是否在后一个范围内  TODO 单元测试是否正确
	 * @param robotStartAngle
	 * @param startDegreeRange
	 * @param endDegreeRange
	 * @param angleDeviation
	 * @return
	 */
	private boolean isCircularRangeWithinRange(int robotStartAngle, int startDegreeRange, int endDegreeRange, Integer angleDeviation) {
//		if (startAngle2 <= endAngle2) {
//			// 第二个扇形角度区间是顺时针的情况
//			return startAngle1 >= startAngle2 && endAngle1 <= endAngle2;
//		} else {
//			// 第二个扇形角度区间是逆时针的情况
//			return startAngle1 >= startAngle2 || endAngle1 <= endAngle2;
//		}
		//isCircularRangeWithinRange
		if (null != angleDeviation && startDegreeRange >= 0 && robotStartAngle >= 0) {
			if (robotStartAngle != startDegreeRange) {
				int abs = Math.abs(robotStartAngle - startDegreeRange);
				if (abs > angleDeviation && (360 - abs) > angleDeviation) {
					return false;
				}
			}
		}
		return true;
	}

	private boolean isBlockLine(Line nextLine) {
		// is block line
		if (null == nextLine || blockLines.containsKey(nextLine.getId())) {
			return true;
		}
		if (null != nextLine.getSource() && blockPoints.containsKey(nextLine.getSource().getId())) {
			return true;
		}
		if (null != nextLine.getTarget() && blockPoints.containsKey(nextLine.getTarget().getId())) {
			return true;
		}
		if (null != vehicleNoChangeDTO && null != vehicleNoChangeDTO.getIsBlockNextCell() && vehicleNoChangeDTO.getIsBlockNextCell()
				&& nextLine.getSource().getId().equals(String.valueOf(vehicleNoChangeDTO.getCurrentLocationId()))
				&& nextLine.getTarget().getId().equals(String.valueOf(vehicleNoChangeDTO.getNextLocationId()))) {
//		if (nextLine.getSource().getId().equals(String.valueOf(vehicleNoChangeDTO.getCurrentCellId()))
//				&& nextLine.getTarget().getId().equals(String.valueOf(vehicleNoChangeDTO.getNextCellId()))) {
			return true;
		}
		return false;
	}

	private void calScore(Line preLine ,Line nextLine){
		    //另外辆车的路径动作作为约束，来找不冲突的路径
		    if(agentRestriction != null){//TODO restriction要深拷贝来对比，因为并发在判断。
			  List<Action> actions = actionBuilderInter.build(taskStepId, preLine, nextLine);
		    }
		    Point currentPoint = nextLine.getSource(); //理论 nextLine的source = preLine的source
			Point nextPoint = nextLine.getTarget();


			double gScore = preLine ==null?0:gScoreMap.get(preLine);
			double nextLineCost = getLineCost(nextLine);
			double tentativeGScore = gScore + nextLineCost + calTurnCost(preLine,nextLine);
			double fScore =
					tentativeGScore + Heuristic.getCostEstimate(nextPoint, this.targetPoint);

			if (lineToHeapNodeMap.containsKey(nextLine)) { // We re-encountered a point. It's
				// either in the open or closed list.
				if (tentativeGScore >= gScoreMap.get(nextLine)) // Ignore path since it is
					// non-improving
					return;

				resultPath.put(nextLine, preLine); //记录最小成本时候点，对应的线
				gScoreMap.put(nextLine, tentativeGScore);

				if (closedList.contains(nextLine)) { // it's in the closed list. Move node back to
					// open list, since we discovered a shorter
					// path to this node
					closedList.remove(nextLine);
					openList.insert(fScore, lineToHeapNodeMap.get(nextLine).getValue());//TODO 为什么不直接用nextPoint？
				} else { // It's in the open list
					if (lineToHeapNodeMap.containsKey(nextLine)) {
						System.out.println("Decreasing key for line: " + nextLine);
						lineToHeapNodeMap.get(nextLine).decreaseKey(fScore);
					} else {
						System.out.println("Skipping decreaseKey for invalid node: " + nextLine);
					}
				}
			} else { // We've encountered a new point.
				//TODO 记录到达目标点的成本，取最低的
				if (null != targetPoint && targetPoint.equals(nextLine.getTarget())) {
					if (targetScore > 0) {
						 if(tentativeGScore > targetScore) {
						 	return;
						 } else {
							 targetScore = tentativeGScore;
						 }
					} else {
						targetScore = tentativeGScore;
					}
				}
				resultPath.put(nextLine, preLine);
				gScoreMap.put(nextLine, tentativeGScore);
				AddressableHeap.Handle<Double, Line> heapNode = openList.insert(fScore, nextLine);
				lineToHeapNodeMap.put(nextLine, heapNode);
			}
	}

	private double getLineCost(Line nextLine) {
		// TODO动态成本
		double cost = nextLine.getCost();
		if (stopCost.containsKey(nextLine.getTarget().getId())) {
			cost = cost + stopCost.get(nextLine.getTarget().getId());
		}
		if (null != vehicleNoChangeDTO && null != vehicleNoChangeDTO.getNextLocationId()) {
			if (nextLine.getSource().getId().equals(vehicleNoChangeDTO.getCurrentLocationId()) && nextLine.getTarget().getId().equals(vehicleNoChangeDTO.getNextLocationId())) {
				cost = cost * 20;
			}
		}
		return cost;
	}

	/**
	 * Builds the graph path
	 *
	 * @return the shortest path from startVertex to endVertex
	 */
	private List<Line> buildPath(){
		List<Line> lineList = new ArrayList<>();
		Line v = null;
		double totalCost = 0.0;
		for(Line line : targetPoint.getInLines()){
			if(resultPath.containsKey(line)){
				lineList.add(line);
				totalCost += line.getCost();
				v = resultPath.get(line);
				if(v != null){
					lineList.add(v);
					totalCost += v.getCost();
				}
				break;
			}

		}
		while (v!=null && !v.getSource().equals(sourcePoint)) {
			v = resultPath.get(v);
			totalCost += v.getCost();  //TODO 关闭统计
			lineList.add(v);
		}
		Collections.reverse(lineList);
		System.out.println("Total cost: "+totalCost); //TODO 关闭统计打印
		return lineList;  //TODO 返回 选择的路径，当路径有多个，而且scoremap是否记录多个路线？
	}


	/**
	 * 计算线两端点的角度方向（一般用于直线），返回0~360的正整数。采用标准数学坐标系（VDA5050  ISO 8855）。
	 *
	 * @param line
	 * @return
	 */
	private int calculateLineDegree(Line line){
		int angle = (int)Math.toDegrees(Math.atan2((line.getTarget().getY()-line.getSource().getY())
				,(line.getTarget().getX()-line.getSource().getX())));

		if(angle<0) angle += 360;
		return angle;
	}

  //TODO 如果支持双向行驶的车，在180度的时候，反而是可以不用转的，要按模式区分下。（双雷达版）
	private double calTurnCost(Line preLine, Line currentLine){
		int degree = 0;
		if(preLine == null){
			//preLine为null，说明是起点，此时用小车的位姿角度对比下一个点要转的角度
			degree = Math.abs(calculateLineDegree(currentLine)-this.robotStartAngle);
		}else{
			degree = Math.abs(calculateLineDegree(currentLine)-calculateLineDegree(preLine));//求角度差
		}
		if(degree<=1) return 0;// TODO 1度 作为变量，认为1度也是直线，只是误差而已。不产生cost。
		if(degree>180) degree = 180-degree;
		return   (degree/90*0.4+1)* Configuration.TURN_COEFFICIENT; //转弯角度多影响4成。考虑到不能比启发函数小。
	}

	// 将角度调整到 0 到 360 度之间
	private  double normalizeAngle(double angle) {
		angle = angle % 360;
		if (angle < 0) {
			angle += 360;
		}
		return angle;
	}
}