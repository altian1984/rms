package com.dao.util;


import com.dao.collision3.Geometric.GeometricSys3;
import com.dao.collision3.model.Box3;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ActionType;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.GeoModel;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.lock.Point;
import com.dao.entity.lock.TFCell;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.vehicle.Vehicle;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.GlobalMemory;
import org.jetbrains.annotations.NotNull;
import org.springframework.util.CollectionUtils;

import java.util.*;

public class LockCellUtil {
    /**
     * 动作编辑锁格
     *
     * @param vehicleModel
     * @param orderNode
     * @return
     */
    public static void buildOrderNodeLockPoints(VehicleModel vehicleModel, OrderNode orderNode) {
        Dimension dimension = vehicleModel.getGeoModel().getDimension();


        List<Dimension> dimensions = new ArrayList<>();
        if(null != orderNode.getOtherLevelLock()){
            for(Map.Entry<LockLevel,LockCell> entry : orderNode.getOtherLevelLock().entrySet()){
                LockLevel lockLevel = entry.getKey();
                LockCell lockCell = entry.getValue();
                if(LockLevel.BODY.equals(lockLevel)){
                    continue;
                }
                Dimension lockDimension = lockCell.getGeoModel().getDimension();
                Dimension targetDimension = getDimension(lockDimension,(int)lockCell.getGeoModel().getAngle());
                dimensions.add(targetDimension);
            }
        }
        Dimension vehicleDimension = getDimension(dimension,orderNode.getAngle());
        dimensions.add(vehicleDimension);

        Dimension arriveLock = mergeDimension(dimensions);
        orderNode.setArriveLock(arriveLock);


        List<Dimension> leaves = new ArrayList<>();
        if (null != orderNode.getOtherLevelTargetLock()) {
            for(Map.Entry<LockLevel,LockCell> entry : orderNode.getOtherLevelTargetLock().entrySet()){
                LockLevel lockLevel = entry.getKey();
                LockCell lockCell = entry.getValue();
                if(LockLevel.BODY.equals(lockLevel)){
                    continue;
                }
                Dimension lockDimension = lockCell.getGeoModel().getDimension();
                Dimension targetDimension = getDimension(lockDimension,(int)lockCell.getGeoModel().getAngle());
                leaves.add(targetDimension);
            }
        }
        Dimension vehicleTargetDimension = getDimension(dimension,orderNode.getTargetAngle());
        leaves.add(vehicleTargetDimension);
        Dimension leaveLock = mergeDimension(leaves);
        orderNode.setLeaveLock(leaveLock);
    }

    public static Dimension mergeDimension(List<Dimension> dimensions){
        if(!CollectionUtils.isEmpty(dimensions)){
            Dimension dimension = new Dimension();
            int front = 0; // 前方
            int rear = 0; // 后方
            int right = 0; // 右方
            int left = 0; // 左方
            int radius = 0;
            for(Dimension result : dimensions){

                if(result.getRadius() != 0 && result.getFront() == 0 && result.getRear() == 0 && result.getLeft() == 0 && result.getRight() == 0){
                    //当前是圆形
                    if(radius < result.getRadius()){
                        radius = result.getRadius();
                    }
                }else{
                    if(front < result.getFront()){
                        front = result.getFront();
                    }
                    if(rear < result.getRear()){
                        rear = result.getRear();
                    }
                    if(right < result.getRight()){
                        right = result.getRight();
                    }
                    if(left < result.getLeft()){
                        left = result.getLeft();
                    }
                }
            }
            boolean circle = false;
            if(radius != 0){
                if(radius > front && radius > rear && radius > right && radius > left){
                    //就是圆形
                    dimension.setRadius(radius);
                    circle = true;
                } else {
                    if(radius > front){
                        front = radius;
                    }
                    if(radius > rear){
                        rear = radius;
                    }
                    if(radius > right){
                        right = radius;
                    }
                }

            }
            if(!circle){
                dimension.setFront(front);
                dimension.setRear(rear);
                dimension.setRight(right);
                dimension.setLeft(left);
            }
            return dimension;
        }
        return null;
    }
    
    public static Point[] buildLockCell(int x, int y, double angle, int front, int rear, int left, int right){
        Point[] pds = buildPoints(x, y, angle, front, rear, left, right);
        return mergePoints(pds, null);
    }

    public static Point[] buildPoints(int x, int y, double angle, int front, int rear, int left, int right){
        double radians = Math.toRadians(angle);
        Point[] pds = new Point[4];
        pds[0] = new Point(x + front * Math.cos(radians) - left * Math.sin(radians), y + front * Math.sin(radians) + left * Math.cos(radians));
        pds[1] = new Point(x + front * Math.cos(radians) + right * Math.sin(radians), y + front * Math.sin(radians) - right * Math.cos(radians));
        pds[2] = new Point(x - rear * Math.cos(radians) - right * Math.sin(radians + Math.PI ), y - rear * Math.sin(radians) - right * Math.cos(radians));
        pds[3] = new Point(x - rear * Math.cos(radians) + left * Math.sin(radians + Math.PI), y - rear * Math.sin(radians) + left * Math.cos(radians));
        return pds;
    }

    public static Point[] buildLockCell(int x, int y, LockCell lockCellFrock){
        if (null != lockCellFrock) {
            GeoModel geoModel = lockCellFrock.getGeoModel();
            if (null != geoModel && null != geoModel.getDimension()) {
                Dimension dimension = geoModel.getDimension();
                Point[] pds = buildPoints(x,y,geoModel.getAngle(),dimension.getFront(),dimension.getRear(),dimension.getLeft(),dimension.getRight());
                return mergePoints(pds, null);
            }
        }
        return null;
    }

    public static Point[] mergePoints(Point[] lastOrderNodePoints, Point[] orderNodePoints) {
        // 初始化最小值和最大值
        double minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
        double maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;

        // 遍历所有点，更新最小和最大值
        for (int i = 0; i < 4; i++) {
            Point lastOrderNodePoint = lastOrderNodePoints[i];
            minX = Math.min(minX, lastOrderNodePoint.x);
            Point orderNodePoint = null;
            if(null != orderNodePoints) {
                orderNodePoint = orderNodePoints[i];
            }
            if (null != orderNodePoint) {
                minX = Math.min(minX, orderNodePoint.x);
            }

            minY = Math.min(minY, lastOrderNodePoint.y);
            if(null != orderNodePoint) {
                minY = Math.min(minY, orderNodePoint.y);
            }

            maxX = Math.max(maxX, lastOrderNodePoint.x);
            if(null != orderNodePoint) {
                maxX = Math.max(maxX, orderNodePoint.x);
            }

            maxY = Math.max(maxY, lastOrderNodePoint.y);
            if(null != orderNodePoint) {
                maxY = Math.max(maxY, orderNodePoint.y);
            }
        }
//        new Point(maxX, maxY); // 右上角
//        new Point(maxX, minY); // 右下角
//        new Point(minX, minY); // 左下角
//        new Point(minX, maxY); // 左上角
        Point[] result = {new Point(maxX, maxY), new Point(maxX, minY), new Point(minX, minY), new Point(minX, maxY)};
        return result;
    }

    public static void main(String[] args) {
        int x = 11025;
        int y = -3675;
        int front = 400;
        int rear = 400;
        int left = 600;
        int right = 6725;
        int angle = 0;
        

        Point[] vehiclePoints = LockCellUtil.buildLockCell(x, y, angle, front, rear, left, right);
        for (Point point : vehiclePoints) {
            System.out.println(point.toString());
        }
        Dimension dimension = new Dimension();
        dimension.setFront(front);
        dimension.setRear(rear);
        dimension.setRight(right);
        dimension.setLeft(left);
        TFCell tfCell = buildPoints(x,y,dimension,angle);
        System.out.println(tfCell);
    }

    /**
     * 动作编辑锁格
     *
     * @param orderNode
     * @param vehicleAction
     * @return
     */
    public static void buildVehicleActionLockDimension(VehicleModel vehicleModel, OrderNode orderNode, VehicleAction vehicleAction) {
        if(!CollectionUtils.isEmpty(vehicleAction.getLockLevelMap())){
            List<Dimension> dimensions = new ArrayList<>();
            for(Map.Entry<LockLevel,LockCell> entry : vehicleAction.getLockLevelMap().entrySet()){
                LockCell lockCell = entry.getValue();
                Dimension dimension = null;
                if(ActionType.Turn.toString().equals(vehicleAction.getActionType()) || ActionType.LoadTurn.toString().equals(vehicleAction.getActionType())){
                    dimension = new Dimension();
                    dimension.setRadius(vehicleModel.getGeoModel().getDimension().getRadius());
                }else{
                    dimension = getDimension(lockCell.getGeoModel().getDimension(),(int)lockCell.getGeoModel().getAngle());
                }
                dimensions.add(dimension);
            }
            Dimension dimension = mergeDimension(dimensions);
            vehicleAction.setTfCell(dimension);
            buildOrderNodeLockPoints(vehicleModel,orderNode);
        }
    }

    @NotNull
    public static Dimension getDimension(Dimension dimension, int angle) {
        Dimension lockDimension;
        int          front        = dimension.getFront();
        int          rear         = dimension.getRear();
        int          left         = dimension.getLeft();
        int          right        = dimension.getRight();
        if (AngleUtil.checkAngle(angle,0,null)) {
            lockDimension = new Dimension(front, rear, left, right);
        } else if (AngleUtil.checkAngle(angle,90,null)) {
            lockDimension = new Dimension(right, left, front, rear);
        } else if (AngleUtil.checkAngle(angle,180,null)) {
            lockDimension = new Dimension(rear, front, right, left);
        }  else if (AngleUtil.checkAngle(angle,270,null)) {
            lockDimension = new Dimension(left, right, rear, front);
        } else {
            lockDimension = new Dimension(front, rear, left, right);
        }
        return lockDimension;
    }

    private static Dimension mergeDimension(Dimension lockDimension, LockCell lockCell) {
        int angle = (int) lockCell.getGeoModel().getAngle();
        Dimension dimension = getDimension(lockCell.getGeoModel().getDimension(), angle);
        int front = Math.max(lockDimension.getFront(), dimension.getFront());
        int rear = Math.max(lockDimension.getRear(), dimension.getRear());
        int left = Math.max(lockDimension.getLeft(), dimension.getLeft());
        int right = Math.max(lockDimension.getRight(), dimension.getRight());
        dimension = new Dimension(front, rear, left, right);
        return dimension;
    }

    //直线行走
    public static TFCell buildPoints(OrderNode startNode, OrderNode endNode){
        float startX = endNode.getNodePosition().getX();
        float startY = endNode.getNodePosition().getY();
        if(startNode != null){
            startX = startNode.getNodePosition().getX();
            startY = startNode.getNodePosition().getY();
        }
        float endX = endNode.getNodePosition().getX();
        float endY = endNode.getNodePosition().getY();
        Dimension dimension = endNode.getArriveLock();
        Dimension result = new Dimension();
        Integer angle = 0;
        if(startX == endX){
            //y轴移动
            result.setFront(dimension.getFront());
            result.setRear(dimension.getRear());
            if(endY > startY){
                result.setLeft(dimension.getLeft());
                result.setRight((int)(endY-startY+dimension.getRight()));
            }else{
                result.setRight(dimension.getRight());
                result.setLeft((int)(startY-endY+dimension.getLeft()));
            }
        }else if(startY == endY){
            //x轴移动
            result.setRight(dimension.getRight());
            result.setLeft(dimension.getLeft());
            if(endX > startX){
                result.setFront(dimension.getFront());
                result.setRear((int)(endX-startX+dimension.getRear()));
            }else{
                result.setRear(dimension.getRear());
                result.setFront((int)(startX-endX+dimension.getFront()));
            }
        }else{
            //斜线移动
            //todo
            angle = endNode.getAngle();
            float distance = Math.abs(startX - endX)
                    + Math.abs(startY - endY);

        }
        TFCell tfCell = buildPoints((int)endX,(int)endY,result,angle);
        tfCell.setDimension(result);
        tfCell.setOneNode(new Point(endX,endY));

        return tfCell;
    }



    //根据规格角度build锁格
    public static TFCell buildPoints(int x, int y, Dimension dimension, Integer angle){
        if (null != dimension) {
            TFCell tfCell;
            if(dimension.getRadius() != 0 && dimension.getFront() == 0 && dimension.getRear() == 0 && dimension.getLeft() == 0 && dimension.getRight() == 0){
                Point point = new Point(x,y);
                tfCell = new TFCell(point,dimension.getRadius());
            }else{
                int radiansAngle = 0;
                if(!is0Angle(angle)){
                    radiansAngle = angle;
                }
                Point[] pds = buildPoints(x,y,radiansAngle,dimension.getFront(),dimension.getRear(),dimension.getLeft(),dimension.getRight());
                tfCell = new TFCell(pds,radiansAngle);
            }
            return tfCell;
        }
        return null;
    }

    public static boolean is0Angle(Integer angle){
        return angle == null || AngleUtil.checkAngle(angle, 0, null) || AngleUtil.checkAngle(angle, 90, null) || AngleUtil.checkAngle(angle, 180, null) || AngleUtil.checkAngle(angle, 270, null);
    }

    public static Box3 buildBox(String deviceCode,List<Point> points){
        if(points != null){
            double[] x = new double[points.size()];
            double[] y = new double[points.size()];
            for(int i = 0;i < points.size();i++){
                Point point = points.get(i);
                x[i] = point.getX();
                y[i] = point.getY();
            }
            Box3 box3 =  new Box3(x,y);
            box3.getLockCell().setVehicleUniqueId(deviceCode);
            return box3;
        }
        return null;
    }
}
