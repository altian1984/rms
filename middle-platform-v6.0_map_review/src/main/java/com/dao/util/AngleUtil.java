package com.dao.util;

/**
 * @author wangrifeng
 * @description: 获取pod或工作站的角度
 * @date 2020/06/01
 */
public class AngleUtil {

    /**
     * 判断小车方向和工作站方向是否垂直
     * @param stationDirection
     * @param vehicleDirection
     * @return
     */
    public static Boolean judgeStationDirectionAndVehicleDirection(Integer stationDirection, Integer vehicleDirection){
        if (stationDirection == null || vehicleDirection == null){
            return null;
        }
        Integer subtract = vehicleDirection - stationDirection;
        Integer result = null;
        if(subtract > 0){
            result = 360 - subtract;
        }else {
            result = 360 + subtract;
        }

        if (Constant.WORKSTATION_ANGLE_UP.equals(result) || Constant.WORKSTATION_ANGLE_DOWN.equals(result)){
            return true;
        }else {
            return false;
        }
    }

    /**
     *  判断一个数最接近数组中的某一个
     * @param intArray
     * @param number
     * @return
     */
    public static Integer getCloseNumber(Integer[] intArray,Integer number){
        int index = Math.abs(number-intArray[0]);
        int result = intArray[0];
        for (int i : intArray) {
            int abs = Math.abs(number-i);
            if(abs <= index){
                index = abs;
                result = i;
            }
        }
        return result;
    }

    /**
     * 判断小车在工作站左边还是右边
     * @param stationDirection
     * @param vehicleDirection
     * @return 0-左边，1-右边
     */
    public static Integer getStationDirectionWithVehicleStation(Integer stationDirection, Integer vehicleDirection){
        if (stationDirection == null || vehicleDirection == null){
            return null;
        }
        Integer subtract = null;
        if (Constant.WORKSTATION_ANGLE_UP.equals(stationDirection)){
            if (Constant.ANGLE_A.equals(vehicleDirection)){
                subtract = 0;
            } else if (Constant.ANGLE_C.equals(vehicleDirection)) {
                subtract = 1;
            }
        } else if (Constant.WORKSTATION_ANGLE_LEFT.equals(stationDirection)) {
            if (Constant.ANGLE_B.equals(vehicleDirection)){
                subtract = 0;
            } else if (Constant.ANGLE_D.equals(vehicleDirection)) {
                subtract = 1;
            }
        }else if (Constant.WORKSTATION_ANGLE_DOWN.equals(stationDirection)) {
            if (Constant.ANGLE_C.equals(vehicleDirection)){
                subtract = 0;
            } else if (Constant.ANGLE_A.equals(vehicleDirection)) {
                subtract = 1;
            }
        }else if (Constant.WORKSTATION_ANGLE_RIGHT.equals(stationDirection)) {
            if (Constant.ANGLE_D.equals(vehicleDirection)){
                subtract = 0;
            } else if (Constant.ANGLE_B.equals(vehicleDirection)) {
                subtract = 1;
            }
        }
        return subtract;
    }

    /**
     * 获取货架的角度
     *
     * @param direction
     * @return
     */
    public static Integer getPodAngleByDirection(Integer direction) {
        Integer angle = 0;
        if (direction == null) {
            return angle;
        }
        if (Constant.POD_DIRECTION_A.equals(direction)) {
            angle = Constant.POD_ANGLE_A;
        } else if (Constant.POD_DIRECTION_B.equals(direction)) {
            angle = Constant.POD_ANGLE_B;
        } else if (Constant.POD_DIRECTION_C.equals(direction)) {
            angle = Constant.POD_ANGLE_C;
        } else if (Constant.POD_DIRECTION_D.equals(direction)) {
            angle = Constant.POD_ANGLE_D;
        }
        return angle;
    }

    /**
     * 获取货架的方向
     *
     * @return
     */
    public static Integer getPodDirectionByAngle(Integer angle) {
        Integer direction = 0;
        if (angle == null) {
            return angle;
        }
        if (315 < angle || angle < 45) {
            direction = Constant.POD_DIRECTION_A;
        } else if (angle < 135) {
            direction = Constant.POD_DIRECTION_B;
        } else if (angle < 225) {
            direction = Constant.POD_DIRECTION_C;
        } else {
            direction = Constant.POD_DIRECTION_D;
        }
        return direction;
    }

    /**
     * 根据方向获取货架的旋转角度
     *
     * @param podDirection
     * @param workStationDirection
     * @return
     */
    public static Integer getLoadTurnTheta(Integer podDirection, Integer workStationDirection) {
        if (Constant.WORKSTATION_DIRECTION_UP.equals(workStationDirection)) {
            podDirection = podDirection + Constant.POD_DIRECTION_A;
        } else if (Constant.WORKSTATION_DIRECTION_RIGHT.equals(workStationDirection)) {
            if ((podDirection + Constant.POD_DIRECTION_B) > 3) {
                podDirection = podDirection + Constant.POD_DIRECTION_B - 4;
            } else {
                podDirection = podDirection + Constant.POD_DIRECTION_B;
            }
        } else if (Constant.WORKSTATION_DIRECTION_DOWN.equals(workStationDirection)) {
            if ((podDirection + Constant.POD_DIRECTION_C) > 3) {
                podDirection = podDirection + Constant.POD_DIRECTION_C - 4;
            } else {
                podDirection = podDirection + Constant.POD_DIRECTION_C;
            }
        } else if (Constant.WORKSTATION_DIRECTION_LEFT.equals(workStationDirection)) {
            if ((podDirection + Constant.POD_DIRECTION_D) > 3) {
                podDirection = podDirection + Constant.POD_DIRECTION_D - 4;
            } else {
                podDirection = podDirection + Constant.POD_DIRECTION_D;
            }
        } else {
            return null;
        }
        return podDirection;
    }

    /**
     * 根据角度获取货架的旋转角度
     *
     * @param podAngle
     * @param workStationAngle
     * @return
     */
    public static Integer getLoadTurnAngle(Integer podAngle, Integer workStationAngle) {

        if (podAngle == null || workStationAngle == null) {
            return null;
        }
        int totalAngle = 360;

        if (Constant.WORKSTATION_ANGLE_UP.equals(workStationAngle)) {
            podAngle = podAngle + Constant.POD_ANGLE_A;
        } else if (Constant.WORKSTATION_ANGLE_RIGHT.equals(workStationAngle)) {
            if ((podAngle + Constant.POD_ANGLE_B) >= totalAngle) {
                podAngle = podAngle + Constant.POD_ANGLE_B - totalAngle;
            } else {
                podAngle = podAngle + Constant.POD_ANGLE_B;
            }
        } else if (Constant.WORKSTATION_ANGLE_DOWN.equals(workStationAngle)) {
            if ((podAngle + Constant.POD_ANGLE_C) >= totalAngle) {
                podAngle = podAngle + Constant.POD_ANGLE_C - totalAngle;
            } else {
                podAngle = podAngle + Constant.POD_ANGLE_C;
            }
        } else if (Constant.WORKSTATION_ANGLE_LEFT.equals(workStationAngle)) {
            if ((podAngle + Constant.POD_ANGLE_D) >= totalAngle) {
                podAngle = podAngle + Constant.POD_ANGLE_D - totalAngle;
            } else {
                podAngle = podAngle + Constant.POD_ANGLE_D;
            }
        } else {
            return null;
        }
        return podAngle;
    }

    /**
     * 计算滚筒工作站在车的左侧还是右侧
     * @param vehicleAngle
     * @param workStationAngle
     * @return
     */
    public static Integer getRollerDirection(Integer vehicleAngle,Integer workStationAngle){
        if (vehicleAngle==null||workStationAngle==null){
            return null;
        }
        int subtract;
        if (Constant.WORKSTATION_ANGLE_UP.equals(workStationAngle)) {
            subtract = Constant.WORKSTATION_ANGLE_DOWN - vehicleAngle;
            subtract = 0 - subtract;
        }else if (Constant.WORKSTATION_ANGLE_RIGHT.equals(workStationAngle)){
            subtract = Constant.WORKSTATION_ANGLE_RIGHT - vehicleAngle;
        }else if (Constant.WORKSTATION_ANGLE_DOWN.equals(workStationAngle)){
            subtract = Constant.WORKSTATION_ANGLE_DOWN - vehicleAngle;
        }else if (Constant.WORKSTATION_ANGLE_LEFT.equals(workStationAngle)){
            subtract = Constant.WORKSTATION_ANGLE_RIGHT - vehicleAngle;
            subtract = 0 - subtract;
        }else {
            return null;
        }
        if (subtract==0){
            return null;
        }
        if (subtract>0){
            return 1;
        }else {
            return 0;
        }
    }

    /**
     * 根据工作站的方向获取角度
     *
     * @return
     */
    public static Integer getWorkStationAngle(Integer direction) {
        Integer angle = 0;
        if (direction == null) {
            return angle;
        }
        if (Constant.WORKSTATION_DIRECTION_UP.equals(direction)) {
            angle = Constant.WORKSTATION_ANGLE_UP;
        } else if (Constant.WORKSTATION_DIRECTION_DOWN.equals(direction)) {
            angle = Constant.WORKSTATION_ANGLE_DOWN;
        } else if (Constant.WORKSTATION_DIRECTION_RIGHT.equals(direction)) {
            angle = Constant.WORKSTATION_ANGLE_RIGHT;
        } else if (Constant.WORKSTATION_DIRECTION_LEFT.equals(direction)) {
            angle = Constant.WORKSTATION_ANGLE_LEFT;
        }
        return angle;
    }

    /**
     * 根据货架的角度和工作站的方向获取货架旋转角度
     *
     * @param podAngele
     * @param workStationDirection
     * @return
     */
    public static Integer getTurnAngleByDirection(Integer podAngele, Integer workStationDirection) {
        Integer workStationAngle = getWorkStationAngle(workStationDirection);
        return getLoadTurnAngle(podAngele, workStationAngle);
    }

    public static boolean checkAngle(Integer direction,Integer currentDirection){
        boolean flag = false;
        if(direction == 0 && (currentDirection <= 8 || currentDirection >= 352)){
            flag = true;
            return flag;
        }
        if(Math.abs(currentDirection-direction) <= 8){
            flag = true;
        }
        return flag;
    }

    public static boolean checkAngle(Integer direction,Integer currentDirection,Integer rightAngle){
        //偏差角度
        int rightAngleDiff = 3;
        if(rightAngle != null){
            rightAngleDiff = rightAngle;
        }
        boolean flag = false;
        if(direction == 0 && (currentDirection <= rightAngleDiff || currentDirection >= (360 - rightAngleDiff))){
            flag = true;
            return flag;
        }
        int num = Math.abs(currentDirection-direction);
        if(num >= 180){
            num = 360 - num;
        }
        if(num <= rightAngleDiff){
            flag = true;
        }
        return flag;
    }

}
