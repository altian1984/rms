package com.dao.traffic;


import com.dao.common.StrategyEntity;
import com.dao.util.Constant;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/05/19
 */

@Data
@Document(collection = "DaoTrafficStrategy")
@Component("TrafficStrategy")
public class TrafficStrategy extends StrategyEntity {
    @Id
    private String id;

    /**
     * 当前的锁格策略类型-默认DEFAULT，可以从插件获取
     */
    private String trafficStrategyType = Constant.DEFAULT;

    //最大锁格距离
    private Integer maxLockDistance = 6000;

    //超时重算时间
    private Integer noChangeTimeout = 5000;

    //线路锁格
    boolean activeLockEdge = false;

    //急停距离
    int eStopDistance = 500;

    //避让锁格
    boolean activeGiveWayLock = false;

    //小车侧边安全距离
    Integer vehicleWidthOffset = 0;

    //驱赶空闲小车
    boolean driveAway = false;

    //检查圆形冲突
    String checkConflictWithCircle = "Skip";

    //取消任务时候完成当前已经下发的锁格路径
    boolean changeTaskWaitLock = false;

    //通道空车是否可以重算
    boolean canReExecuteInTunnel = false;

    //是否校验更换任务
    boolean checkChangeTask = false;

    //是否可以重算
    boolean canReExecute = false;
}
