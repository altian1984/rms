package com.dao.entity.lock;

import com.dao.entity.geometry.*;
import lombok.*;

import java.awt.geom.Point2D;
import java.io.Serializable;

/**
 * 锁格
 *
 * @author Jie.Tan
 * @date 2022/3/14 8:31 PM
 */
@Getter
@Setter
@EqualsAndHashCode(of = {"taskId","vehicleUniqueId","nodeId","edgeId","lockLevel","boxType"}, callSuper = false)
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class LockCell implements Serializable {

    private GeoModel geoModel;// 物理模型
    private float openAngle;
    private String vehicleUniqueId;
    private String uniqueId; //唯一ID
    private BoxType boxType = BoxType.Rectangle; //Box初始化时候的类型，可以为长方形，可以为圆形
    private LockLevel lockLevel;
    private String nodeId; // 节点ID;
    private Integer nodeSequence; // 节点序号
    private String navId; // 导航Id
    //private String cellId; //TODO 路径点位的唯一Id，用于区分是哪家的导航点位 这个也是A*build地图用到的点位ID
    private AnchorPoint anchorPoint; // 锚点
    private Point2D.Double[] nodes;
    private long updateTs;
    private String desc;
    private String edgeId; // 路径线Id
    private String taskId; // 任务Id
    private String locationId;
    private float t;
    private Boolean nextLock;

    public LockCell(Dimension dimension, Position position, float angle) {
        this.geoModel = new GeoModel(dimension, position, angle);
    }

    /**
     * 深拷贝方法
     *
     * @param originLockCell
     * @return
     */
    public LockCell copyLockCell(LockCell originLockCell) {
        LockCell lockCell = new LockCell();
        if (originLockCell.getGeoModel() != null) {
            GeoModel geoModel1 = new GeoModel();
            Dimension originDimension = originLockCell.getGeoModel().getDimension();
            if (originDimension != null) {
                Dimension dimension = new Dimension(originDimension.getFront(), originDimension.getRear(), originDimension.getLeft(),
                        originDimension.getRight(), originDimension.getRadius(), originDimension.getHeight());
                geoModel1.setDimension(dimension);
            }
            Position originPosition = originLockCell.getGeoModel().getPosition();
            if (originPosition != null) {
                Position position = new Position(originPosition.getX(), originPosition.getY(),
                        originPosition.getZ(), originPosition.getNX(), originPosition.getNY());
                geoModel1.setPosition(position);
            }
            geoModel1.setAngle(originLockCell.getGeoModel().getAngle());
            lockCell.setGeoModel(geoModel1);
        }
        lockCell.setOpenAngle(originLockCell.getOpenAngle());
        lockCell.setVehicleUniqueId(originLockCell.getVehicleUniqueId());
        lockCell.setUniqueId(originLockCell.getUniqueId());
        lockCell.setBoxType(originLockCell.getBoxType());
        lockCell.setLockLevel(originLockCell.getLockLevel());
        lockCell.setNodeId(originLockCell.getNodeId());
        lockCell.setNodeSequence(originLockCell.getNodeSequence());
        lockCell.setNavId(originLockCell.getNavId());
//        lockCell.setCellId(originLockCell.getCellId());
        lockCell.setAnchorPoint(originLockCell.getAnchorPoint());
        if (originLockCell.getNodes() != null) {
            Point2D.Double[] points = new Point2D.Double[originLockCell.getNodes().length];
            for (int i = 0; i < originLockCell.getNodes().length; i++) {
                Point2D.Double originNode = originLockCell.getNodes()[i];
                Point2D.Double point = new Point2D.Double(originNode.getX(), originNode.getY());
                points[i] = point;
            }
            lockCell.setNodes(points);
        }
        lockCell.setUpdateTs(originLockCell.getUpdateTs());
        lockCell.setDesc(originLockCell.getDesc());
        lockCell.setEdgeId(originLockCell.getEdgeId());
        lockCell.setTaskId(originLockCell.getTaskId());
        lockCell.setT(originLockCell.getT());
        return lockCell;
    }
}
