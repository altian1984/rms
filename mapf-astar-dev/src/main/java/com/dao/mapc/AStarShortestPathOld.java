package com.dao.mapc;

import com.dao.collision3.model.Box3;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.msg.VehicleNoChangeDTO;
import com.dao.entity.geometry.GeoModel;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.mapc.arithmetic.Agent;
import com.dao.mapc.arithmetic.ConflictBasedSearch;
import com.dao.mapc.arithmetic.NodePoint;
import com.dao.mapc.model.*;
import com.dao.mapc.util.ListMerger;
import com.dao.mapc.util.MyUtil;
import com.dao.mapf.Heuristic;
import com.dao.mapf.inter.Action;
import com.dao.mapf.inter.ActionBuilderInter;
import com.dao.mapf.inter.Configuration;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Relation;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;
import org.jheaps.AddressableHeap;
import org.jheaps.tree.PairingHeap;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

public class AStarShortestPathOld {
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

    /**
     * -- GETTER --
     *  Returns how many nodes have been expanded in the A* search procedure in its last invocation.
     *  A node is expanded if it is removed from the open list.
     *
     * @return number of expanded nodes
     */
    // Counter which keeps track of the number of expanded nodes
	@Getter
    private int numberOfExpandedLines = 0;

	// Comparator for comparing doubles with tolerance
	private Comparator<Double> comparator;

	@Getter
	private GraphMap graphMap;

	@Getter
	private Point sourcePoint;

	@Getter
	private Point targetPoint;

	@Getter
	private double targetScore;

	@Getter
	private int robotStartAngle = 0;

	@Getter
	private ActionBuilderInter actionBuilderInter;

	@Getter
	private String taskStepId;

	@Getter
	private List<Action> agentRestriction;

	private double turnCoefficient = Configuration.TURN_COEFFICIENT;

	//计算路径时候看是否需要禁用线或者改变成本 key是id
	@Getter
	private Map<String, String> blockLines = new HashMap<>();

	@Getter
	private Map<String, String> blockPoints = new HashMap<>();

	private Map<String, Double> stopCost = new HashMap<>();

	@Getter
	@Setter
	private TMap tMap = new TMap();

	@Getter
	@Setter
	private Integer startTurnCost = 100; // 起点转弯的成本

	@Getter
	@Setter
	private List<LaneData> laneDataList = new ArrayList<>();

	@Getter
	private VehicleNoChangeDTO vehicleNoChangeDTO;

	@Getter
	private boolean isDynamicPathAlgorithm;

	@Getter
	private boolean dynamicallyAdjustCosts; // 动态调整成本

	@Getter
	@Setter
	private boolean newDynamicPathEffect = false; // 新的动态路径效果

	@Getter
	@Setter
	private DynamicPathCostModel dynamicPathCostModel = null;

	@Getter
	@Setter
	private double coefficientOfEmptyVehicleInStorage = 1.0;

	@Getter
	@Setter
	private double coefficientOfHeavyVehicleInStorage = 1.0;

	// 地图的存储点
	private Set<String> mapStorageLocationIds = new HashSet<>();

	public void resetStatus() {
		// 重置状态
		// 构造函数里面的状态不用重置
		this.openList = new PairingHeap();
		this.closedList = new HashSet<>();
		this.numberOfExpandedLines = 0;
		this.lineToHeapNodeMap = new HashMap<>();
		this.gScoreMap = new HashMap<>();
		this.resultPath = new HashMap<>();
		this.sourcePoint = null;
		this.targetPoint = null;
		this.targetScore = 0;
		this.agentRestriction = null;
	}

	//TODO Windowed Space Time A*
//TODO 单轮CBS 同一车辆寻路，可以重复使用A*么，可以加速么？
	/**
	 * Create a new instance of the A* shortest path algorithm.
	 * @param graphMap
	 * @param robotStartAngle
	 * @param actionBuilderInter 生成路径动作对象的工厂
	 * @param taskStepId
	 */
	public AStarShortestPathOld(GraphMap graphMap, int robotStartAngle, ActionBuilderInter actionBuilderInter, String taskStepId,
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
		if (null!= stopCost) {
			this.stopCost = stopCost;
		}
		this.vehicleNoChangeDTO = vehicleNoChangeDTO;

	}

	public AStarPathDTO getPath(Cell source, List<Cell> stations, Cell target, List<Action> agentRestriction) {
		if (stations == null || stations.isEmpty()) {
			return getPath(source, target, agentRestriction);
		} else {
			// 将站点一个个遍历，得到路径，然后合并
			List<AStarPathDTO> aStarPathDTOS = new ArrayList<>();
			LinkedList<Cell> allStations = new LinkedList<>(stations);
			allStations.addFirst(source);
			allStations.addLast(target);

			for (int index = 0; index < allStations.size() - 1; index++) {
				Cell start = allStations.get(index);
				Cell end = allStations.get(index + 1);
				AStarPathDTO aStarPathDTO = getPath(start, end, agentRestriction);
				aStarPathDTOS.add(aStarPathDTO);
				resetStatus();
            }

			List<Relation> relations = new ArrayList<>();
			List<String> pathLocationIds = new ArrayList<>();
			for (AStarPathDTO aStarPathDTO : aStarPathDTOS) {
				if (null == aStarPathDTO) {
					continue;
				}
				relations.addAll(aStarPathDTO.getRelations());
				if (!pathLocationIds.isEmpty()) {
					pathLocationIds.remove(pathLocationIds.size() - 1);
				}
				pathLocationIds.addAll(aStarPathDTO.getPathLocationIds());
			}
			return new AStarPathDTO(pathLocationIds, relations);
		}
	}

	public AStarPathDTO getPath(Cell source, Cell target, List<Action> agentRestriction, Boolean isHeavy) {
		String sourcePointId = source.getLocationId();
		String targetPointId = target.getLocationId();
		List<Line> lineList = getPath(sourcePointId, targetPointId , agentRestriction, isHeavy);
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

	public AStarPathDTO getPath(Cell source, Cell target, List<Action> agentRestriction) {
		return getPath(source, target, agentRestriction, null);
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
		return getPath(sourcePointId, targetPointId , agentRestriction, null);
	}

	public List<Line> getPath(String sourcePointId, String targetPointId ,List<Action> agentRestriction, Boolean isHeavy){
		Point sourcePoint = graphMap.findPoint(sourcePointId);
		if(sourcePoint == null) throw new IllegalArgumentException(
				"Source point not contained in the graph map!");

		this.sourcePoint = sourcePoint;
		Point targetPoint = graphMap.findPoint(targetPointId);
		if(targetPoint == null) throw new IllegalArgumentException(
				"Target point not contained in the graph map!");
		this.targetPoint = targetPoint;

		this.agentRestriction = agentRestriction;

		if (sourcePoint.equals(targetPoint)) {
			return null;
		}

		//先对起始点展开搜索
		expandSourcePoint(sourcePoint, isHeavy);

		do {
			if (numberOfExpandedLines > 300000) {
				boolean isBlockPointEmpty = CollectionUtils.isEmpty(this.blockPoints);
				boolean isBlockLineEmpty = CollectionUtils.isEmpty(this.blockLines);
				if (isBlockPointEmpty && isBlockLineEmpty) {
					return null;
				}
				throw new RuntimeException("路径算法拼接结果时，循环超过30万次，为了防止内存溢出，终止当前计算");
			}
			if (null == openList || openList.isEmpty()) {
				boolean isBlockPointEmpty = CollectionUtils.isEmpty(this.blockPoints);
				boolean isBlockLineEmpty = CollectionUtils.isEmpty(this.blockLines);
				if (isBlockPointEmpty && isBlockLineEmpty) {
					return null;
				}
				throw new RuntimeException("没有找到路径，openList为空");
			}
			AddressableHeap.Handle<Double, Line> currentNode = openList.deleteMin();

			// 已经遍历到达了终点，就开始build路径
			if (currentNode.getValue().getTarget().equals(targetPoint)) {
				// Build the path
				List<Line> lines = new ArrayList<>();
				lines.addAll(this.buildPath());
				return lines;
			}

			// We haven't reached the target point yet; expand the node
			expandLine(currentNode.getValue(), isHeavy);
			closedList.add(currentNode.getValue());

		} while (!openList.isEmpty());

		// No path exists from sourcePoint to targetPoint
		return null;
	}


	private void expandSourcePoint(Point sourcePoint, Boolean isHeavyVehicle){

		numberOfExpandedLines++;
		Set<Line> outLines = sourcePoint.getOutLines();
		for(Line nextLine : outLines){  //起始点没有之前的点，但是 要判断一下起始车辆的位姿，是否要转，来决定转弯成本。
			if (isBlockLine(nextLine)) {
				continue;
			}
			if(isCircularRangeWithinRange(robotStartAngle, nextLine.getStartDegreeRange(),
					nextLine.getEndDegreeRange(),nextLine.getAngleDeviation())){ //判断角度限制，过滤不符合的路线
//				AddressableHeap.Handle<Double, Line> heapNode = openList.insert(0.0, nextLine);
//				lineToHeapNodeMap.put(nextLine, heapNode);
//				gScoreMap.put(nextLine, 0.0);
				calScore(null, nextLine, isHeavyVehicle);
			}
		}
	}

	private void expandLine(Line currentLine, Boolean isHeavyVehicle){
		numberOfExpandedLines++;
		Set<Line> outLines = currentLine.getTarget().getOutLines();
//		Set<Line> inLines = currentLine.getTarget().getInLines();

		// TODO： 除了outlines分裂开的点位，还要增加自己当前点位。 当前点位增加时间

		//TODO filter 点
		//TODO 通过形状和时间step来判断是否可选，空间展开？
		for(Line nextLine : outLines){
			// 过滤被禁用的路线
			if (isBlockLine(nextLine)) {
				continue;
			}
			// 过滤不符合角度的路径
			boolean isInRange = isCircularRangeWithinRange(currentLine.getEndDegreeRange(), nextLine.getStartDegreeRange(),
					nextLine.getEndDegreeRange(),nextLine.getAngleDeviation());
			if(!isInRange){ //判断角度限制，过滤不符合的路线
				continue;
			}

			calScore(currentLine, nextLine, isHeavyVehicle);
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

	private void calScore(Line preLine ,Line nextLine, Boolean isHeavyVehicle){
		    //另外辆车的路径动作作为约束，来找不冲突的路径
		    if(agentRestriction != null){//TODO restriction要深拷贝来对比，因为并发在判断。
			  List<Action> actions = actionBuilderInter.build(taskStepId, preLine, nextLine);
		    }
		    Point currentPoint = nextLine.getSource(); //理论 nextLine的source = preLine的source
			Point nextPoint = nextLine.getTarget();

			double gScore = 0;
			boolean isPreLineNotNull = preLine != null;
			if (isPreLineNotNull) {
				if (gScoreMap.containsKey(preLine)) {
					gScore = gScoreMap.get(preLine);
				} else {
					// throw new RuntimeException("preLine 不存在，但是gScoreMap中存在，preLine=" + preLine);
					System.out.println("preLine 不存在，但是gScoreMap中存在，preLine=" + preLine);
				}
			}

//			double gScore = preLine == null ? 0 : gScoreMap.get(preLine);

			double nextLineCost = getLineCost(preLine, nextLine, isHeavyVehicle);
			double tentativeGScore = gScore + nextLineCost + calTurnCost(preLine, nextLine);
			double hScore = Heuristic.getCostEstimate(nextPoint, this.targetPoint);
			// f = g + h
			double fScore = tentativeGScore + hScore;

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
					lineToHeapNodeMap.get(nextLine).decreaseKey(fScore);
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

	private double getLineCost(Line preLine, Line nextLine, Boolean isHeavyVehicle) {

		double cost = nextLine.getCost();

		String sourceId = nextLine.getSource().getId();
		String targetId = nextLine.getTarget().getId();
		String edgeId = sourceId + "_" + targetId;

		// 重车在存储区域内，成本增加
		if (null != isHeavyVehicle) {
			if (mapStorageLocationIds.contains(nextLine.getTarget().getId()) || mapStorageLocationIds.contains(nextLine.getSource().getId())) {
				if (isHeavyVehicle) {
					cost = cost * coefficientOfHeavyVehicleInStorage;
				} else {
					cost = cost * coefficientOfEmptyVehicleInStorage;
				}
			}
		}

		// 停留成本
		if (!CollectionUtils.isEmpty(stopCost)) {
			if (stopCost.containsKey(nextLine.getTarget().getId())) {
				cost = cost + stopCost.get(nextLine.getTarget().getId());
			}
		}

		// 动态调整成本
//		if (dynamicallyAdjustCosts) {
//			// cost += this.tMap.getEdgeCost(edgeId, 0, 0); //TODO 计算路径的时候，无法预知经过时间
//			double coefficient = 0.0;
//			if (getNumberOfExpandedLines() < 5) {
//				coefficient = 1.0;
//			} else if(getNumberOfExpandedLines() < 15) {
//				coefficient = (15 - getNumberOfExpandedLines()) / 10.0f;
//			}
//			cost += this.tMap.getEdgeCountCost(edgeId) * (coefficient);
//			cost += this.tMap.getNodeInfoCost(targetId) * (coefficient);
//			cost += this.tMap.getHoldUpCost(targetId);
//		}

		// 新动态路径成本
//		if (newDynamicPathEffect && null != dynamicPathCostModel) { // 新动态路径
//			double dynamicPathCost = getNewDynamicPathCost(preLine, nextLine);
//			cost += dynamicPathCost;
//		}

//		cost += this.tMap.getStayCost(targetId); // 停留成本
//		try	{
//			boolean containsKey = this.tMap.nodeHeatUpdateTime.containsKey(targetId);
//			if (containsKey) {
//				long time = this.tMap.nodeHeatUpdateTime.get(targetId);
//				if (System.currentTimeMillis() - time < 1000 * 60) { // 热度值1分钟内有效
//					int heatOrDefault = this.tMap.nodeHeat.getOrDefault(targetId, 0);
//					cost += heatOrDefault;
//				}
//			}
//		} catch (Exception e) {
//			e.printStackTrace();
//		}

		if (null != vehicleNoChangeDTO && null != vehicleNoChangeDTO.getNextLocationId()) {
			if (nextLine.getSource().getId().equals(vehicleNoChangeDTO.getCurrentLocationId()) && nextLine.getTarget().getId().equals(vehicleNoChangeDTO.getNextLocationId())) {
				cost = cost * 20;
			}
		}

		return cost;
	}

	// 新动态路径
	private double getNewDynamicPathCost(Line preLine, Line nextLine) {
		double dynamicCost = 0;
		if (dynamicPathCostModel == null) {
			return dynamicCost;
		}

		try {
			// 只看规定范围内的点
			int currentPointCount = getCurrentPointCount();
			if (currentPointCount > dynamicPathCostModel.getViewFuturePathCount()) {
				return dynamicCost;
			}

			// 计算此路径的角度
			int nextLineAngle = calculateLineDegree(nextLine);

			// 1. 转弯成本，分起点和后续
			boolean isStartPoint = preLine == null;
			if (isStartPoint) { // 首点位，看是否转弯，转弯要增加成本。
				int angleDiff = Math.abs(nextLineAngle - this.robotStartAngle);
				boolean isSameDirection = angleDiff <= 45 || angleDiff >= 315;
				if (!isSameDirection) {
					dynamicCost += dynamicPathCostModel.getTurningCostAtStartPoint();
				}
			}
			else {
				int preLineAngle = calculateLineDegree(preLine);
				int angleDiff = Math.abs(nextLineAngle - preLineAngle);
				boolean isSameDirection = angleDiff <= 45 || angleDiff >= 315;
				if (!isSameDirection) {
					dynamicCost += dynamicPathCostModel.getTurningCostWhileMoving();
				}
			}

			String targetId = nextLine.getTarget().getId();
			// 2. 查此点位上有没有车辆
			DynamicPathCostModel.VehicleAndAngle vehicleBodyAndAngle = dynamicPathCostModel.getVehicleBodyLocationMap().get(targetId);
			if (null != vehicleBodyAndAngle) {
				int vehicleAngle = vehicleBodyAndAngle.getAngle();
				// 计算角度差, 并根据角度差计算冲突系数
				double conflictCoefficient = getConflictCoefficient(nextLineAngle, vehicleAngle);
				dynamicCost += dynamicPathCostModel.getBodyBlockCost() * conflictCoefficient;
			}

			// 3. 查此点位上有没有锁格
			DynamicPathCostModel.VehicleAndAngle lockVehicleAndAngle = dynamicPathCostModel.getVehicleLockLocationMap().get(targetId);
			if (null != lockVehicleAndAngle) {
				int lockVehicleAngle = lockVehicleAndAngle.getAngle();
				// 计算角度差, 并根据角度差计算冲突系数
				double conflictCoefficient = getConflictCoefficient(nextLineAngle, lockVehicleAngle);
				dynamicCost += dynamicPathCostModel.getLockBlockCost() * conflictCoefficient;
			}

			// 4. 查此点位上有没有车辆路径
			List<DynamicPathCostModel.VehicleAndAngle> vehicleAndAngles = dynamicPathCostModel.getVehiclePathLocationMap().get(targetId);
			if (null != vehicleAndAngles) {
				for (DynamicPathCostModel.VehicleAndAngle vehiclePathAndAngle : vehicleAndAngles) {
					int vehicleAngle = vehiclePathAndAngle.getAngle();
					// 计算角度差, 并根据角度差计算冲突系数
					double conflictCoefficient = getConflictCoefficient(nextLineAngle, vehicleAngle);
					dynamicCost += dynamicPathCostModel.getPathBlockCost() * conflictCoefficient;
				}
			}

		} catch (Exception ignore) { // 不影响路径计算

		}
		return dynamicCost;
	}

	private double getConflictCoefficient(Integer otherVehicleDirection, Integer vehicleDirection) {
		double conflictCoefficient = 0;
		int angleDiff = Math.abs(otherVehicleDirection - vehicleDirection);
		// 在0～45度和315～360度之间是同向
		if (angleDiff <= 45 || angleDiff >= 315) {
			conflictCoefficient = dynamicPathCostModel.getSameCostCoefficient();
		}
		// 在45～135度和225～315度之间是相交
		else if (angleDiff < 135 || angleDiff > 225) {
			conflictCoefficient = dynamicPathCostModel.getIntersectCostCoefficient();
		}
		// 在135～225度是相对
		else if (angleDiff > 135 && angleDiff < 225) {
			conflictCoefficient = dynamicPathCostModel.getOppositeCostCoefficient();
		}
		return conflictCoefficient;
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
		// System.out.println("Total cost: "+totalCost); //TODO 关闭统计打印
		return lineList;  //TODO 返回 选择的路径，当路径有多个，而且scoremap是否记录多个路线？
	}

	private int getCurrentPointCount(){
		int count = 0;
		Line v = null;
		for(Line line : targetPoint.getInLines()){
			if(resultPath.containsKey(line)){
				count++;
				v = resultPath.get(line);
				if(v != null){
					count++;
				}
				break;
			}
		}
		while (v!=null && !v.getSource().equals(sourcePoint)) {
			v = resultPath.get(v);
			count++;
		}
		return count;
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
		boolean isPreLineNull = preLine== null;
		if(preLine == null){
			//preLine为null，说明是起点，此时用小车的位姿角度对比下一个点要转的角度
			degree = Math.abs(calculateLineDegree(currentLine)-this.robotStartAngle);
		}else{
			degree = Math.abs(calculateLineDegree(currentLine)-calculateLineDegree(preLine));//求角度差
		}
		if(degree<=1) return 0;// TODO 1度 作为变量，认为1度也是直线，只是误差而已。不产生cost。
		if(degree>180) degree = 180-degree;

		if (isPreLineNull) {
			return startTurnCost;
		} else {
			return  (degree/90*0.4+1)* Configuration.TURN_COEFFICIENT; //转弯角度多影响4成。考虑到不能比启发函数小。
		}
	}

	// 将角度调整到 0 到 360 度之间
	private  double normalizeAngle(double angle) {
		angle = angle % 360;
		if (angle < 0) {
			angle += 360;
		}
		return angle;
	}

//	public WaitPointAndLines searchWaitPointAndLines(Point point) {
//
//		WaitPointAndLines waitPointAndLines = new WaitPointAndLines();
//		List<Line> linesToWaitePoint = new ArrayList<>();
//		String pointId = point.getId();
//		boolean isSingleLane = tMap.getSingleLaneNodeMap().containsKey(pointId);
//		if (isSingleLane) { // 在单通道
//			Line nextLineInLane = null;
//			do {
//				nextLineInLane = getNextLineInLane(point);
//				if (nextLineInLane != null) {
//					linesToWaitePoint.add(nextLineInLane);
//					point = nextLineInLane.getTarget();
//					waitPointAndLines.setPoint(point);
//				}
//			} while (nextLineInLane != null);
//		}
//		waitPointAndLines.setLines(linesToWaitePoint);
//		return waitPointAndLines;
//	}

	public List<Line> getLinesByPoints(List<Point> points) {
		List<Line> pathLines = new ArrayList<>();
		for (int i = 0; i < points.size() - 1; i++) {
			Point p = points.get(i);

			boolean isFindNextLine = false;
			Set<Line> lines = p.getOutLines();
			for (Line line: lines) {
				if (line.getTarget().equals(points.get(i+1))) {
					pathLines.add(line);
					isFindNextLine = true;
					break;
				}
			}
			if (!isFindNextLine) {  // 没有路
				return null;
			}
		}
		if (!pathLines.isEmpty()) {
			return pathLines;
		}
		return null;
	}

	// 堵路后，分2段寻路。 (TODO：这里暂时不考虑避让点的情况)
//	public WaitPointAndLines searchWaitPointAndLinesByLane(Point sPoint, Point tPoint) {
//		WaitPointAndLines waitPointAndLines = new WaitPointAndLines();
//		for (LaneData laneData : this.laneDataList) {
//			if (laneData.getPointIds().contains(sPoint.getId())) {
//				if (LaneOrder.UNORDERED.equals(laneData.getLaneOrder())) {
//					return null;
//				}
//				int index = laneData.getPointIds().indexOf(sPoint.getId());
//
//				String inPoint;
//				String outPointStr = null;
//				if (LaneOrder.ASCENDING.equals(laneData.getLaneOrder())) {
//					inPoint = laneData.getPointIds().getFirst();
//					outPointStr = laneData.getPointIds().getLast();
//
//				}
//				if (LaneOrder.DESCENDING.equals(laneData.getLaneOrder())) {
//					inPoint = laneData.getPointIds().getLast();
//					outPointStr = laneData.getPointIds().getFirst();
//				}
//
//				if (outPointStr == null) {
//					return null;
//				}
//
//				LinkedList<String> strings = MyUtil.getSubList(laneData.getPointIds(), sPoint.getId(), outPointStr);
//				List<Point> subPoints = strings.stream().map(s -> graphMap.findPoint(s)).collect(Collectors.toList());
//
//				// 在outPoint旁等待
//				Point outPoint = graphMap.findPoint(outPointStr);
//				Set<Line> lines = outPoint.getOutLines();
//				for (Line line: lines) {
//					Point nextPoint = line.getTarget();
//					boolean isNoUse = false;
//					if (!this.tMap.getNodeMap().containsKey(nextPoint.getId())) {
//						isNoUse = true;
//					} else {
//						// TODO: 识别占用的小车的ID和时间
//						TNode tNode = this.tMap.getNodeMap().get(nextPoint.getId());
//						if(tNode.getTimeInfoMap().values().isEmpty()) {
//							isNoUse = true;
//						}
//					}
//
//					if (isNoUse) {
//						if (CollectionUtils.isEmpty(subPoints)) {
//							return null;
//						}
//						subPoints.add(nextPoint);
//						waitPointAndLines.setLines(getLinesByPoints(subPoints));
//						waitPointAndLines.setPoint(nextPoint);
//						return waitPointAndLines;
//					}
//				}
//				break;
//			}
//		}
//		return waitPointAndLines;
//	}

//	public WaitPointAndLines searchWaitPointAndLines(Point point) {
//
//		WaitPointAndLines waitPointAndLines = new WaitPointAndLines();
//		List<Line> linesToWaitePoint = new ArrayList<>();
//	   	String pointId = point.getId();
//		boolean isSingleLane = tMap.getSingleLaneNodeMap().containsKey(pointId);
//		if (isSingleLane) { // 在单通道
//			// TODO: 检查单通道的方向
//			Line nextLineInLane = null;
//			do {
//				nextLineInLane = getNextLineInLane(point);
//				if (nextLineInLane != null) {
//					linesToWaitePoint.add(nextLineInLane);
//					point = nextLineInLane.getTarget();
//					waitPointAndLines.setPoint(point);
//				} else {
//					Line lineNotInLane = getNextLineNotInLane(point);
//					if (lineNotInLane != null) {
//						linesToWaitePoint.add(lineNotInLane);
//						point = lineNotInLane.getTarget();
//						waitPointAndLines.setPoint(point);
//					}
//				}
//			} while (nextLineInLane != null);
//		}
//		waitPointAndLines.setLines(linesToWaitePoint);
//		return waitPointAndLines;
//	}

//	private Line getNextLineInLane(Point point) {
//		String pointId = point.getId();
//		boolean isSingleLane = tMap.getSingleLaneNodeMap().containsKey(pointId);
//		if (isSingleLane) { // 在单通道
//			NodeState nodeState = tMap.getSingleLaneNodeMap().get(pointId);
//			String edgeId = nodeState.getEdgeId();
//			Set<Line> lines = point.getOutLines();
//
//			if (edgeId != null) {
//				for (Line line: lines) {
//					if (edgeId.equals(line.getId())) {
//						// String targetId = line.getTarget().getId();
//						return line;
//					}
//				}
//			} else {
//				List<String> targets = new ArrayList<>(); // 所有可行的目标点
//				List<String> noOccupyTargets = new ArrayList<>(); // 未占用的目标点
//				for (Line line: lines) {
//					String targetId = line.getTarget().getId();
//					targets.add(targetId);
//					if (!this.tMap.getNodeMapRead().containsKey(targetId)) {
//						noOccupyTargets.add(targetId);
//						return line;
//					}
//				}
//			}
//
//		}
//		return null;
//	}

//	private Line getNextLineNotInLane(Point point) {
//		Set<Line> lines = point.getOutLines();
//		for (Line line: lines) {
//			String targetId = line.getTarget().getId();
//			boolean isSingleLane = tMap.getSingleLaneNodeMap().containsKey(targetId);
//			if (!isSingleLane) {
//				return line;
//			}
//		}
//		return null;
//	}

	public static List<LaneData> analysePointsInLane(GraphMap map) {
		Set<Point> laneEndPointSet = new HashSet<>();
		Set<Point> laneInnerPointSet = new HashSet<>();
		Set<String> forkRoadPointSet = new HashSet<>();

		List<LaneData> laneDataList = new ArrayList<>();

		Map<String, Point> pointMap = map.getPointMap();
		for (Point point: pointMap.values()) {
			int size = point.getOutLines().size(); // 释出点位
			if (size == 1) {
				laneEndPointSet.add(point);
			}
			if (size == 2) {
				Set<Point> tmp = new HashSet<>();
				for(Line line: point.getInLines()) {
					tmp.add(line.getSource());
				}
				for(Line line: point.getOutLines()) {
					tmp.add(line.getTarget());
				}
				if (tmp.size() == 2) {
					laneInnerPointSet.addAll(tmp);
					LinkedList<String> tmpLanePointIds = new LinkedList<>();
					for (Point p: tmp) {
						tmpLanePointIds.add(p.getId());
					}
					tmpLanePointIds.add(1, point.getId());

					List<LaneData> changedLaneList = new ArrayList<>();
					boolean isFindLane = false;
					for (LaneData laneData: laneDataList) {
						boolean hasIntersection = !Collections.disjoint(laneData.getPointIds(), tmpLanePointIds);
						if (hasIntersection) {
							isFindLane = true;

							LinkedList<String> mergedList = null;
							LinkedList<String> list1 = laneData.getPointIds();

                            boolean contains2First = list1.contains(tmpLanePointIds.get(0));
							boolean contains2Last = list1.contains(tmpLanePointIds.get(tmpLanePointIds.size() - 1));
							if (contains2First) { // 包含2的第一个元素
								boolean contain1First = tmpLanePointIds.contains(list1.get(0)); // 2也包含1的第一个
								if (contain1First) {
									Collections.reverse(tmpLanePointIds);
									mergedList = ListMerger.mergeLists(list1, tmpLanePointIds, false);
								} else {
									mergedList = ListMerger.mergeLists(list1, tmpLanePointIds, true);
								}
							}
							else if (contains2Last) { // 包含2的最后一个
								boolean contain1Last = tmpLanePointIds.contains(list1.get(list1.size() - 1)); // 2也包含1的第一个
								if (contain1Last) {
									Collections.reverse(tmpLanePointIds);
									mergedList = ListMerger.mergeLists(list1, tmpLanePointIds, true);
								} else {
									mergedList = ListMerger.mergeLists(list1, tmpLanePointIds, false);
								}

							} else {
								// System.out.println("does not merge");
							}

							if (!CollectionUtils.isEmpty(mergedList)) {
								laneData.setPointIds(mergedList);
								changedLaneList.add(laneData);
							}
						}
					}

					// Merge
					if (changedLaneList.size() > 1) { // 和多个通道产生交集
						if (changedLaneList.size() == 2) { // 2个，把这两个通道合并
							changedLaneList.sort(Comparator.comparingInt(value -> value.getPointIds().size()));
							Collections.reverse(changedLaneList);

							LinkedList<String> list1 = changedLaneList.get(0).getPointIds();
							LinkedList<String> list2 = changedLaneList.get(1).getPointIds();

							LinkedList<String> mergedList = null;

							boolean contains2First = list1.contains(list2.get(0));
							boolean contains2Last = list1.contains(list2.get(list2.size() - 1));
							if (contains2First) { // 包含2的第一个元素
								boolean contain1First = list2.contains(list1.get(0)); // 2也包含1的第一个
								if (contain1First) {
									Collections.reverse(list2);
									mergedList = ListMerger.mergeLists(list1, list2, false);
								} else {
									mergedList = ListMerger.mergeLists(list1, list2, true);
								}
							}
							else if (contains2Last) { // 包含2的最后一个
								boolean contain1Last = list2.contains(list1.get(list1.size() - 1)); // 2也包含1的第一个
								if (contain1Last) {
									Collections.reverse(list2);
									mergedList = ListMerger.mergeLists(list1, list2, true);
								} else {
									mergedList = ListMerger.mergeLists(list1, list2, false);
								}
							}

							if (mergedList != null) {
								String targetId = changedLaneList.get(1).getLaneId();
								boolean removed = laneDataList.removeIf(v -> v.getLaneId().equals(targetId));
								if (removed) {
									System.out.println("removed: " + targetId);
								}
								changedLaneList.get(0).setPointIds(mergedList);
							}
						}
						else { // TODO 多个通道？ 暂时没想好怎么处理
							// System.out.println("multiple lane");
						}
					}

					if (!isFindLane) {
						LaneData laneData = new LaneData();
						laneData.setPointIds(tmpLanePointIds);
						laneData.setGraphmap(map);
						laneDataList.add(laneData);
					}
				}
			}
			if (size >= 3) { //
				forkRoadPointSet.add(point.getId());
			}
		}

		for(LaneData laneData: laneDataList) {
			for (int i = 1; i < laneData.getPointIds().size() - 1; i++) {
				String pointId = laneData.getPointIds().get(i);
				if (forkRoadPointSet.contains(pointId)) {
					laneData.getInnerForkPoint().add(pointId);
				}
			}

			Set<String> laneFirstInPoint = new HashSet<>();
			Set<String> laneFirstOutPoint = new HashSet<>();

			Set<String> laneLastInPoint = new HashSet<>();
			Set<String> laneLastOutPoint = new HashSet<>();

			String first = laneData.getPointIds().getFirst();
			String last = laneData.getPointIds().getLast();

			{
				Point firstPoint = map.getPointMap().get(first);
				for (Line line: firstPoint.getInLines()) {
					String sourceId = line.getSource().getId();
					if (!laneData.getPointIds().contains(sourceId)) {
						laneFirstInPoint.add(sourceId);
					}
				}
				for (Line line: firstPoint.getOutLines()) {
					String targetId = line.getTarget().getId();
					if (!laneData.getPointIds().contains(targetId)) {
						laneFirstOutPoint.add(targetId);
					}
				}
			}

			{
				Point lastPoint = map.getPointMap().get(last);
				for (Line line: lastPoint.getInLines()) {
					String sourceId = line.getSource().getId();
					if (!laneData.getPointIds().contains(sourceId)) {
						laneLastInPoint.add(sourceId);
					}
				}
				for (Line line: lastPoint.getOutLines()) {
					String targetId = line.getTarget().getId();
					if (!laneData.getPointIds().contains(targetId)) {
						laneLastOutPoint.add(targetId);
					}
				}
			}

			// 判断死胡同
			boolean isFirstEndPoint = (CollectionUtils.isEmpty(laneFirstOutPoint) && CollectionUtils.isEmpty(laneFirstInPoint));
			boolean isLastEndPoint = (CollectionUtils.isEmpty(laneLastOutPoint) && CollectionUtils.isEmpty(laneLastInPoint));
			if (isFirstEndPoint || isLastEndPoint) {
				laneData.setOneEndPoint(true);
				if (CollectionUtils.isEmpty(laneFirstOutPoint)) {
					laneData.setTheOnlyEndPoint(first);
					laneData.setTheOnlyEndOutPoint(last);
				}
				if (CollectionUtils.isEmpty(laneLastOutPoint)) {
					laneData.setTheOnlyEndPoint(last);
					laneData.setTheOnlyEndOutPoint(first);
				}
			}

			// 判断单向
			boolean isOneDirectionIn = CollectionUtils.isEmpty(laneFirstInPoint) || CollectionUtils.isEmpty(laneLastInPoint);
			boolean isOneDirectionOut = CollectionUtils.isEmpty(laneFirstOutPoint) || CollectionUtils.isEmpty(laneLastOutPoint);
			if (isOneDirectionIn && isOneDirectionOut) {
				boolean isFirstInAndLastOut = (!CollectionUtils.isEmpty(laneFirstInPoint)) && (!CollectionUtils.isEmpty(laneLastOutPoint));
				boolean isFirstOutAndLastIn = (!CollectionUtils.isEmpty(laneFirstOutPoint)) && (!CollectionUtils.isEmpty(laneLastInPoint));
				if (isFirstInAndLastOut || isFirstOutAndLastIn) {
					laneData.setOneDirection(true);
					if (isFirstInAndLastOut) {
						laneData.setOneDirectionIn(first);
						laneData.setOneDirectionOut(last);
					}
					if (isFirstOutAndLastIn) {
						laneData.setOneDirectionIn(last);
						laneData.setOneDirectionOut(first);
					}
				}
			}
		}

		// 判断通道避让点
		for(LaneData laneData: laneDataList) {
			LinkedList<String> laneDataPointIds = laneData.getPointIds();
			// 遍历所有的通道避让点, 找到所有的子段点位
			if (!laneData.getInnerForkPoint().isEmpty()) {
				List<List<String>> subSectionList = MyUtil.getSubSectionList(laneDataPointIds, new ArrayList<>(laneData.getInnerForkPoint()));
				laneData.setSubSectionPointIds(subSectionList);
			}


			for (String forkStr: laneData.getInnerForkPoint()) {
				Point point = map.getPointMap().get(forkStr);
				// 遍历所有的关联点
				Set<String> sourceSet = point.getInLines().stream().map(line -> line.getSource().getId()).collect(Collectors.toSet());
				Set<String> targetSet = point.getOutLines().stream().map(line -> line.getTarget().getId()).collect(Collectors.toSet());

				// 求交集。找到点 既能进入 & 退出 -> 可以作为停留点
				sourceSet.retainAll(targetSet);

				if (sourceSet.size() >= 3) {
					for (String s: sourceSet) {
						if (!laneData.getPointIds().contains(s)) { // 过滤通道内的点

							Set<String> leafPointIds = new HashSet<>();
							leafPointIds.add(s);

							Point relationPoint = map.getPointMap().get(s);

							int depth = 0;
							Set<String> nextLevelPointIds = getNextLevelPointIds(relationPoint, leafPointIds);
							while (!nextLevelPointIds.isEmpty()) {
								leafPointIds.addAll(nextLevelPointIds);
								nextLevelPointIds = getNextLevelPointIds(relationPoint, leafPointIds);
								depth++;
							}

							if (leafPointIds.size() > 1) {
								LaneLeafData laneLeafData = new LaneLeafData();
								laneLeafData.setLeafRootPoint(forkStr);
								laneLeafData.setLeafDepth(depth);
								laneLeafData.setLeafPointIds(new LinkedList<>(leafPointIds));
								laneData.getLaneLeafDataList().put(forkStr, laneLeafData);
								int rootIndex = laneData.getPointIds().indexOf(forkStr);
								laneLeafData.setLeafRootIndex(rootIndex);
							}
						}
					}
				}
			}
		}
		return laneDataList;
	}

	private static Set<String> getNextLevelPointIds(Point relationPoint, Set<String> existIds) {
		Set<String> currentLevelPointIds = new HashSet<>();
		Set<Line> lines = relationPoint.getOutLines();
		for (Line line: lines) {
			Point target = line.getTarget();
			String targetId = target.getId();
			if (!existIds.contains(targetId)) {
				currentLevelPointIds.add(targetId);
			}
		}
		return currentLevelPointIds;
	}

//	public AStarPathDTO getPathV2(Cell sourceCell, Cell targetCell, Map<String,List<OrderNode>> orderNodesMap, String agentId, GeoModel geoModel, double speed) {
//
//		List<Line> lineList = getPathV2(sourceCell.getLocationId(), targetCell.getLocationId(), orderNodesMap, agentId, geoModel, speed);
//		if (!CollectionUtils.isEmpty(lineList)) {
//			List<Relation> relations = new ArrayList<>();
//			List<String> pathLocationIds = new ArrayList<>();
//			int size = lineList.size();
//			int endIndex = size - 1;
//			for (int index = 0; index < size; index++) {
//				Line line = lineList.get(index);
//				if (null == line || null == line.getRef()) {
//					break;
//				}
//				Relation relation = (Relation) line.getRef();
//				relations.add(relation);
//				pathLocationIds.add(relation.getSource());
//				if (index == endIndex) {
//					pathLocationIds.add(relation.getTarget());
//				}
//			}
//			if (!CollectionUtils.isEmpty(relations)) {
//				return new AStarPathDTO(pathLocationIds, relations);
//			}
//		}
//		return null;
//	}

//	public List<Line> getPathV2(String sourcePointId, String targetPointId, Map<String,List<OrderNode>> orderNodesMap, String agentId, GeoModel geoModel, double speed){
//
//		Point sourcePoint = graphMap.findPoint(sourcePointId);
//		if(sourcePoint == null) throw new IllegalArgumentException( "Source point not contained in the graph map!");
//		this.sourcePoint = sourcePoint;
//		Point targetPoint = graphMap.findPoint(targetPointId);
//		if(targetPoint == null) throw new IllegalArgumentException( "Target point not contained in the graph map!");
//		this.targetPoint = targetPoint;
//
//		if (sourcePoint.equals(targetPoint)) {
//			return null;
//		}
//
//		// 初始化开放列表（按总成本排序）和封闭列表
//		PriorityQueue<AStarNode> localOpenList = new PriorityQueue<>();
//		Map<String, AStarNode> closedList = new HashMap<>();
//
//		// 初始节点：时间步 从0开始
//		double costEstimate = Heuristic.getCostEstimate(sourcePoint, targetPoint);
//		AStarNode startNode = new AStarNode(sourcePointId, sourcePoint, System.currentTimeMillis(), 0, costEstimate, null);
//		localOpenList.add(startNode);
//		closedList.put(getNodeKey(sourcePointId, 0), startNode);
//
//		int calcCount = 0;
//		while (!localOpenList.isEmpty()) {
//			if (calcCount > 300000) {
//				boolean isBlockPointEmpty = CollectionUtils.isEmpty(this.blockPoints);
//				boolean isBlockLineEmpty = CollectionUtils.isEmpty(this.blockLines);
//				if (isBlockPointEmpty && isBlockLineEmpty) {
//					return null;
//				}
//				throw new RuntimeException("路径算法拼接结果时，循环超过30万次，为了防止内存溢出，终止当前计算");
//			}
//			calcCount++;
//
//			AStarNode currentNode = localOpenList.poll();
//			// 到达目标点：生成完整路径
//			if (currentNode.getNodeId().equals(targetPointId)) {
//				return reconstructPath(currentNode);
//			}
//
//			String currentNodeNodeId = currentNode.getNodeId();
//			Point point = graphMap.getPointMap().get(currentNodeNodeId);
//
//			long newTime = currentNode.timeAt + 500;
//
//			// 记录其他路线的最小gScore
//			double minGScore = Double.MAX_VALUE;
//
//			// 生成所有可能的下一步移动（包括静止）
//			for (Line line: point.getOutLines()) {
//				Point nextPoint = line.getTarget();
//
//				// 计算新位置（允许静止）
//				int distance = Math.abs(nextPoint.getX() - point.getX()) + Math.abs(nextPoint.getY() - point.getY());
//
//				// 计算转弯时间
//				long turnTime = 0;
//				// 判断行驶到nextPoint，要不要转弯
//				if(currentNode.getParent() != null) {
//					boolean isTurn = !MyUtil.arePointsCollinear(currentNode.getParent().getPosition().getX(), currentNode.getParent().getPosition().getY(),
//							currentNode.getPosition().getX(), currentNode.getPosition().getY(),
//							nextPoint.getX(), nextPoint.getY());
//					if (isTurn) {
//						turnTime = 2500;
//					}
//				}
//
//				// 计算新节点的g值和h值
//				double newG = currentNode.g + distance;
//				double newH = Heuristic.heuristic(nextPoint, targetPoint);
//				newG += turnTime;
//
//				// 比较gScore，更新
//				minGScore = Math.min(minGScore, newG);
//
//				// 计算到达nextPoint的时间 = 离开当前点的时间 + 线长 / 速度
//				long arriveTime = (long) (currentNode.timeAt + distance / speed) + turnTime;
//				AStarNode newNode = new AStarNode(nextPoint.getId(), nextPoint, arriveTime, newG, newH, currentNode);
//				newNode.setLineFrom(line);
//				// 更新时间步长
//				newNode.setTimeStep(currentNode.getTimeStep() + 1);
//
//				// 检查是否在时间点的冲突
//				if (isConflictByOrderNodes(newNode, agentId, geoModel, orderNodesMap)) {
//					continue;
//				}
//
//				// 检查是否已在封闭列表中（相同位置和时间步）
//				String nodeKey = getNodeKey(nextPoint.getId(), newNode.getTimeStep());
//				AStarNode existingNode = closedList.get(nodeKey);
//
//				if (existingNode == null || newNode.f() < existingNode.f()) {
//					localOpenList.add(newNode);
//					closedList.put(nodeKey, newNode);
//				}
//			}
//
//			// 生成等待动作
//			{
//				double newG = currentNode.g + 100;
//				// 如果是在原地等待， gScore比最小的gScore小，那么gScore就等于最小的gScore再减10
//				if (minGScore != Double.MAX_VALUE) {
//					newG = currentNode.g + minGScore - 10;
//				}
//				double newH = Heuristic.heuristic(point, targetPoint);
//
//				// 遍历orderNodesMap
//				for (Map.Entry<String, List<OrderNode>> entry : orderNodesMap.entrySet()) {
//					String vehicleId = entry.getKey();
//					List<OrderNode> orderNodes = entry.getValue();
//					// 检查currentNode有没有占用其他车的路径, 额外增加成本
//					for (OrderNode orderNode: orderNodes) {
//						if (currentNode.getNodeId().equals(orderNode.getNodeId())) {
//							newG = currentNode.g + 3000;
//							break;
//						}
//					}
//				}
//
//				AStarNode waitNode = new AStarNode(currentNodeNodeId, sourcePoint, newTime, newG, newH, currentNode);
//				// 更新时间步长
//				waitNode.setTimeStep(currentNode.getTimeStep() + 1);
//
//				if (!isConflictByOrderNodes(waitNode, agentId, geoModel, orderNodesMap)) {
//					if (!closedList.containsValue(waitNode)) {
//						localOpenList.add(waitNode);
//					}
//				}
//			}
//
//		}
//		return null;
//	}

	/**
	 * 从终点节点回溯生成路径
	 */
//	private List<Line> reconstructPath(AStarNode node) {
//		LinkedList<Line> path = new LinkedList<>();
//		while (node != null) {
//			Line line = node.getLineFrom();
//			if (line != null) {
//				path.addFirst(line);
//			}
//			node = node.parent;
//		}
//		return path;
//	}

	/**
	 * 检查在时间t时刻，路径点位是否和已存在的路径重合
	 */
//	private boolean isConflictByTime(AStarNode aStarNode, long t, GeoModel geoModel, List<Action> agentRestriction) {
//		int x = aStarNode.getPosition().getX();
//		int y = aStarNode.getPosition().getY();
//
//		LockCell lockCell = new LockCell(geoModel.getDimension(), geoModel.getPosition(), geoModel.getAngle());
//		Box3 nodeBox3 = new Box3(lockCell);
//		nodeBox3.initVertexes();
//
//		// 检查点冲突
//		for (Action action: agentRestriction) {
//
//			// 先用时间来计算
//			if (t >= action.getStartTimeStep() && t <= action.getEndTimeStep()) {
//				LockCell actionLockShape = action.getLockShape();
//
//				Box3 box3 = new Box3(actionLockShape);
//				box3.initVertexes();
//
//				boolean intersect = LockUtils.isShapeIntersect(nodeBox3, box3);
//				if (intersect) {
//					return true;
//				}
//			}
//		}
//
//		return false;
//	}

	/**
	 * 检查在时间t时刻，路径点位是否和已存在的路径重合
	 */
//	private boolean isConflictByOrderNodes(AStarNode aStarNode, String vehicleId, GeoModel geoModel, Map<String,List<OrderNode>> orderNodesMap) {
//
//		LockCell lockCell = new LockCell(geoModel.getDimension(), new Position(aStarNode.getPosition().getX(), aStarNode.getPosition().getY()), (float) aStarNode.getAngle());
//		Box3 aStartNodeBox = new Box3(lockCell);
//		aStartNodeBox.initVertexes();
//		int aStartNodeTimeStep = aStarNode.getTimeStep();
//
//		boolean check = vehicleId.equals("S_2_simulated_latent_3") &&
//				aStarNode.getNodeId().equals("243") &&
//				aStarNode.getParent() != null &&
//				aStarNode.getParent().getNodeId().equals("244");
//		if (check) {
//			System.out.println("check");
//		}
//
//		for (Map.Entry<String, List<OrderNode>> entry: orderNodesMap.entrySet()) {
//			String agentId = entry.getKey();
//			if (StringUtils.equals(vehicleId, agentId)) {
//				continue;
//			}
//
//			List<OrderNode> orderNodes = entry.getValue();
//
//			// 检查点冲突
//			int step = 0;
//			for (OrderNode orderNode: orderNodes) {
//				if(step == aStartNodeTimeStep) {
//					// 计算aStarNode到oderNode的角度nextAngle, 然后转角度
//					Box3 box3 = getBoxByStartNode(aStarNode, geoModel, orderNode);
//					boolean intersect = LockUtils.isShapeIntersect(aStartNodeBox, box3);
//					if (intersect) {
//						return true;
//					}
//				}
//
////				long startTime = orderNode.getEstimatedStartTime();
////				long endTime = orderNode.getEstimatedEndTime();
////				if (t >= startTime && t <= endTime) {
////					// 计算aStarNode到oderNode的角度nextAngle, 然后转角度
////					Box3 box3 = getBoxByStartNode(aStarNode, geoModel, orderNode);
////					boolean intersect = LockUtils.isShapeIntersect(aStartNodeBox, box3);
////					if (intersect) {
////						return true;
////					}
////				}
//				step++;
//			}
//
//			if (check) {
//				System.out.println("check");
//			}
//
//			// 检查边冲突
//			AStarNode parent = aStarNode.getParent();
//			if (parent != null) {
//				int lineStartStep = parent.getTimeStep();
//
//                for (int i = 1; i < orderNodes.size(); i++) {
//					OrderNode orderNode = orderNodes.get(i);
//					OrderNode preOrderNode = orderNodes.get(i - 1);
//
//					// 先判断时间是否有交集
//					boolean hasTimeIntersection = lineStartStep == (i-1) && aStartNodeTimeStep == i;
//					if (hasTimeIntersection) {
//						// 再看线是否有交集
//						if (StringUtils.equals(parent.getNodeId(), orderNode.getNodeId()) && StringUtils.equals(aStarNode.getNodeId(), preOrderNode.getNodeId())) {
//							return true;
//						}
//					}
//				}
//
//
////				long lineStartTime = parent.getTimeAt();
////				long lineEndTime = aStarNode.getTimeAt();
////				// 检查路径中和此line有时间交集的
////				for (int i = 1; i < orderNodes.size(); i++) {
////					OrderNode orderNode = orderNodes.get(i);
////					OrderNode preOrderNode = orderNodes.get(i - 1);
////
////					long preOrderNodeEndTime = preOrderNode.getEstimatedEndTime();
////					long orderNodeStartTime = orderNode.getEstimatedStartTime();
////					// 先判断时间是否有交集
////					boolean hasTimeIntersection = hasTimeIntersection(lineStartTime, lineEndTime, preOrderNodeEndTime, orderNodeStartTime);
////					if (hasTimeIntersection) {
////						// 给出可读性的信息，debug用
////						String line = parent.getNodeId() + "->" + aStarNode.getNodeId();
////
////						String lineStartStr = MyUtil.convertTime(lineStartTime);
////						String lineEndStr = MyUtil.convertTime(lineEndTime);
////
////						String taskLine = preOrderNode.getNodeId() + "->" + orderNode.getNodeId();
////						String preOrderNodeEndStr = MyUtil.convertTime(preOrderNodeEndTime);
////						String orderNodeStartStr = MyUtil.convertTime(orderNodeStartTime);
////
////						if (StringUtils.equals(parent.getNodeId(), orderNode.getNodeId()) && StringUtils.equals(aStarNode.getNodeId(), preOrderNode.getNodeId())) {
////							return true;
////						}
////					}
////				}
//			}
//		}
//
//		return false;
//	}

	public Map<String, List<NodePoint>> conflictBasedSearch(List<Agent> agents) {
		ConflictBasedSearch conflictBasedSearch = new ConflictBasedSearch(graphMap, agents);
		Map<String, List<NodePoint>> solution = conflictBasedSearch.findSolution();
		return solution;
	}

	public Map<String, AStarPathDTO> conflictBasedSearchPathDTO(List<Agent> agents) {
		Map<String, List<NodePoint>> search = conflictBasedSearch(agents);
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

	private static Box3 getBoxByStartNode(AStarNode aStarNode, GeoModel geoModel, OrderNode orderNode) {
		double nextAngle = Math.atan2(orderNode.getNodePosition().getY() - aStarNode.getPosition().getY(), orderNode.getNodePosition().getX() - aStarNode.getPosition().getX());
		nextAngle = Math.toDegrees(nextAngle);

		// 获取orderNode的锁格
		LockCell nodeCell = new LockCell(geoModel.getDimension(),
				new Position(Math.round(orderNode.getNodePosition().getX()), Math.round(orderNode.getNodePosition().getY())),
(int) nextAngle);
		Box3 box3 = new Box3(nodeCell);
		return box3;
	}

	public static boolean hasTimeIntersection(long start1, long end1, long start2, long end2) {
		// 两个区间没有交集的情况
		if (end1 < start2 || end2 < start1) {
			return false;
		}
		return true;
	}

	private String getNodeKey(String nodeId, long time) {
		return nodeId + "," + time;
	}

	public void setDynamicPathAlgorithm(Boolean isDynamicPathAlgorithm) {
		this.isDynamicPathAlgorithm = isDynamicPathAlgorithm;
	}

	public void setDynamicallyAdjustCosts(Boolean dynamicallyAdjustCosts) {
		this.dynamicallyAdjustCosts = dynamicallyAdjustCosts;
	}

	public void setMapStorageLocationIds(Set<String> mapStorageLocationIds) {
		this.mapStorageLocationIds = mapStorageLocationIds;
	}

}