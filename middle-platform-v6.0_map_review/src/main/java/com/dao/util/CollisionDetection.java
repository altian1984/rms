package com.dao.util;

import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import org.springframework.util.CollectionUtils;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

public class CollisionDetection {

    private static Map<String, List<Area>> lockedAreaMap = new NullSafeConcurrentMap<>();

    public static void main(String[] args) {
        List<Shape> shapes = new ArrayList<>();

        // 添加矩形
        Rectangle rectangle1 = new Rectangle(10, 10, 20, 20);
        Rectangle rectangle2 = new Rectangle(15, 15, 30, 30);
        shapes.add(rectangle1);
        shapes.add(rectangle2);

        // 添加圆形
        Ellipse2D circle = new Ellipse2D.Double(950-500, 3600-500, 1000, 1000);
        shapes.add(circle);

        Ellipse2D circle1 = new Ellipse2D.Double(1900-500, 3600-500, 1000, 1000);
        shapes.add(circle);

        // 添加多边形
        Polygon polygon = new Polygon(new int[]{100, 150, 150, 100}, new int[]{100, 100, 150, 150}, 4);
        shapes.add(polygon);

        Polygon polygon1 = new Polygon(new int[]{10, 30, 30, 20, 20, 20}, new int[]{10, 10, 30, 30, 30, 10}, 6);
        shapes.add(polygon);
        Polygon polygon2 = new Polygon(new int[]{10, 15, 15, 10}, new int[]{25, 25, 30, 30}, 4);
        shapes.add(polygon);

        Polygon polygon3= new Polygon(new int[]{10, 25, 15, 10}, new int[]{25, 25, 30, 30}, 4);
        shapes.add(polygon);

        // 碰撞检查
//        for (int i = 0; i < shapes.size(); i++) {
//            for (int j = i + 1; j < shapes.size(); j++) {
//                boolean collision = checkCollision(shapes.get(i), shapes.get(j));
//                System.out.println("Collision between shape " + i + " and shape " + j + ": " + collision);
//            }
//        }

        Area area1 = new Area(polygon1);
        Area area3 = new Area(polygon3);
        long current = System.currentTimeMillis();
        boolean collision = false;
//        for (int i = 0; i < 1000000; i ++) {
            collision = circle.intersects(circle1.getBounds2D());
//        }
//        System.out.println("Collision between shape 1 and shape 2: " + collision + " Cost Time: " + (System.currentTimeMillis()-current));
        System.out.println("Collision between shape 1 and shape 3: " + collision + " Cost Time: " + (System.currentTimeMillis()-current));
    }

    public static boolean preLockVehiclePath(String vehicleUniqueId, List<OrderNode> orderNodes, Integer currentIndex) {
        if (null != currentIndex && 0 == currentIndex && !CollectionUtils.isEmpty(orderNodes) && orderNodes.size() > 1) {
            List<Area> areaList = new ArrayList<>();
            OrderNode orderNode = orderNodes.get(0);
            if (null != orderNode) {
                Map<LockLevel, LockCell> otherLevelTargetLock = orderNode.getOtherLevelTargetLock();
                if (null != otherLevelTargetLock) {
                    LockCell lockCell = otherLevelTargetLock.get(LockLevel.BODY);
                    if (null != lockCell && null != lockCell.getBoxType() && null != lockCell.getGeoModel()
                        && null != lockCell.getGeoModel().getDimension() && null != lockCell.getGeoModel().getPosition()) {
                        Dimension dimension = lockCell.getGeoModel().getDimension();
                        Position position = lockCell.getGeoModel().getPosition();
                        if (BoxType.Circle.equals(lockCell.getBoxType())) {
                            Ellipse2D circle = new Ellipse2D.Double(position.getX()-dimension.getRadius(), position.getY()-dimension.getRadius(), dimension.getRadius()*2, dimension.getRadius()*2);
                            Area area = new Area(circle);
                            areaList.add(area);
                        } else {
                            Rectangle rectangle1 = new Rectangle(position.getX(), position.getY(), 20, 20);
                            dimension.getFront();
                            dimension.getRear();
                            dimension.getRight();
                            dimension.getLeft();
                        }
                    }
                }
            }
            OrderNode orderNode1 = orderNodes.get(1);
            if (null != orderNode1) {
                Map<LockLevel, LockCell> otherLevelTargetLock = orderNode1.getOtherLevelTargetLock();
                if (null != otherLevelTargetLock) {
                    LockCell lockCell = otherLevelTargetLock.get(LockLevel.BODY);
                    if (null != lockCell && null != lockCell.getBoxType() && null != lockCell.getGeoModel()
                            && null != lockCell.getGeoModel().getDimension() && null != lockCell.getGeoModel().getPosition()) {
                        Dimension dimension = lockCell.getGeoModel().getDimension();
                        Position position = lockCell.getGeoModel().getPosition();
                        if (BoxType.Circle.equals(lockCell.getBoxType())) {
                            Ellipse2D circle = new Ellipse2D.Double(position.getX()-dimension.getRadius(), position.getY()-dimension.getRadius(), dimension.getRadius()*2, dimension.getRadius()*2);
                            Area area = new Area(circle);
                            areaList.add(area);
                        } else {
                            Rectangle rectangle1 = new Rectangle(position.getX(), position.getY(), 20, 20);
                            dimension.getFront();
                            dimension.getRear();
                            dimension.getRight();
                            dimension.getLeft();
                        }
                    }
                }
            }
            if (checkConflict(vehicleUniqueId, areaList)) {
                return false;
            } else {
                lockedAreaMap.put(vehicleUniqueId, areaList);
            }
        } else {
            if (currentIndex > 1 || null == orderNodes || orderNodes.size() == 1) {
                lockedAreaMap.remove(vehicleUniqueId);
            }
        }
        return true;
    }

    public static boolean checkCollision(Shape shape1, Shape shape2) {
        Area area1 = new Area(shape1);
        area1.intersect(new Area(shape2));
        return !area1.isEmpty();
    }

    public static boolean checkCollision(Area area1, Area area2) {
        area1.intersect(area2);
        return !area1.isEmpty();
    }

    public static boolean checkConflict(String vehicleUniqueId, List<Area> areas) {
        if (lockedAreaMap.isEmpty()) {
            return false;
        } else {
            for (Area area : areas) {
                Iterator<Map.Entry<String, List<Area>>> iterator = lockedAreaMap.entrySet().iterator();
                while (iterator.hasNext()) {
                    Map.Entry<String, List<Area>> entry = iterator.next();
                    if (vehicleUniqueId.equals(entry.getKey())) {
                        continue;
                    }
                    if (null != entry && null != entry.getValue()) {
                        Iterator<Area> it = entry.getValue().iterator();
                        while (it.hasNext()) {
                            Area lockArea = it.next();
                            area.intersect(lockArea);
                            if (!area.isEmpty()) {
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }
    }

}
