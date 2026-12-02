package com.dao.mapf.pojo;

import com.dao.entity.lock.LockCell;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Point;
import lombok.Data;

import java.util.List;

@Data
public class Agent {
	protected String id; //唯一ID 含类型code //信息字段
	protected GraphMap graphMap; //当前任务的Graph
	protected Point currentPoint;//信息字段
	protected Point targetPoint;//信息字段
	protected LockCell currentShape; //信息字段 //TODO  当没有路径的时候防止其他车碰撞他。currentPoint+currentShape  考虑 currentX currentY？ 比如SLAM车不在点上上线
	//信息字段//TODO 当前的车辆车头方向，当前执行的任务StepTaskID，，  当前是否临时停留
	protected Integer direction;
	protected int pathLastFinishedIndex= -1;// 当前小车已经执行到的路径点 //信息字段
	protected String stepTaskID;
	protected int currentPointStayTime= -1;//当前点停留时长 （有任务，时候，作为停留成本计算）

	protected List<PathLine> path; //当前生成的路径
	protected int pathLockedIndex = -1;// 锁定的路径，也就是可以下发的。
	protected int pathSentIndex = -1;// 已下发的路径（已经下发的就不可以自动重算和变更路径）
//	protected boolean isAllowedBack;//是否可以倒着走？ TODO 考虑倒着走的成本，有些车转弯也不会有成本，要在A*那边设置
	protected int priority;//路权  配置字段

	protected int minLockDistance = -1;//最小锁格距离，单位 mm   配置字段   （同时满足minLockPointQty）
	protected int minLockPointQty = -1;  //最小锁格数量  -1不限制   配置字段  （同时满足minLockDistance）

	protected int jamDetectionDistance = -1;//拥堵探测距离，单位 mm   配置字段   （同时满足jamDetectionPointQty）
	protected int jamDetectionPointQty = -1;  //拥堵探测距离点位数量  -1不限制   配置字段  （同时满足jamDetectionDistance）

	protected int deadLockSolveDistance = -1;//解死锁距离，单位 mm   配置字段   （同时满足deadLockSolvePointQty）
	protected int deadLockSolvePointQty = -1;  //解死锁距离点数量  -1不限制   配置字段  （同时满足deadLockSolveDistance）

	protected boolean isAllowedToGiveWay;//是否允许让路，比如就在某点上等待命令，是不允许让别人的。 配置字段

	protected int currentTimeStep;//当前已经完成到的步数  TODO 这个time step 理论只会在一轮计算中，有中间过程使用

	//对于休息车辆，让路方式有两种， 离开当前位置，再回来。 还有就是重新选择一个休息点，具体看算法策略


	private boolean reached;

	public Agent(String id) {
		this.id = id;
	}
}