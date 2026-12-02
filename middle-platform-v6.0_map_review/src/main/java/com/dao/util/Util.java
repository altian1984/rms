package com.dao.util;

import com.codahale.metrics.SlidingTimeWindowReservoir;
import com.codahale.metrics.Timer;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.dto.base.vda5050.ActionParameter;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.model.VehicleModel;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.dao.common.BaseResult;
import com.dao.common.ResultCode;
import com.dao.config.LocalDateAdapter;
import com.dao.entity.load.Load;
import com.dao.dto.base.vda5050.ExecuteParam;
import com.dao.entity.action.ParamType;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.matrixMap.entity.Cell;
import com.dao.matrixMap.entity.Relation;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.GlobalMemory;
import com.dao.memory.ThreadType;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.task.entity.VehicleTask;
import com.google.gson.reflect.TypeToken;
import org.slf4j.event.Level;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;
import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class Util {

    //TODO 写到配置文件
    final static String SALT = "wju&2*2hsk)Y";

    public final static String Dao = "Dao";

    /**
     * 普通的对象格式化
     */
    public final static Gson GSON = new Gson();

    public final static String AMQ_TOPIC = "amq.topic";

    /**
     * 将localDateTime转换为特定格式
     */
    public final static Gson DATE_GSON = new GsonBuilder().setPrettyPrinting().registerTypeAdapter(LocalDateTime.class, new LocalDateAdapter()).create();

    /**
     * 将MQ消息转换为指定对象
     *
     * @param body
     * @param classOfT
     * @param <T>
     * @return
     */
    public static <T> T toObject(byte[] body, Class<T> classOfT) {
        if (body != null) {
            return GSON.fromJson(new String(body), classOfT);
        } else {
            return null;
        }
    }


    public static Object toObject(byte[] bytes) {
        Object obj = null;
        try {
            ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
            ObjectInputStream ois = new ObjectInputStream(bis);
            obj = ois.readObject();
            ois.close();
            bis.close();
        } catch (IOException ex) {
            ex.printStackTrace();
        } catch (ClassNotFoundException ex) {
            ex.printStackTrace();
        }
        return obj;
    }

    public static <T> T toObjectWithReflect(byte[] body, Type type) {
        if (body != null) {
            return GSON.fromJson(new String(body), type);
        } else {
            return null;
        }
    }

    public static boolean hasPermission(String salt, String token, int siteId) {
        if (token != null && token.equals(encrypt(salt + siteId, "SHA-1"))) {
            return true;
        } else {
            return false;
        }

    }

    public static String encrypt(String strSrc, String encName) {
        MessageDigest md = null;
        String strDes = null;
        byte[] bt = strSrc.getBytes();
        try {
            md = MessageDigest.getInstance(encName);
            md.update(bt);
            strDes = bytes2Hex(md.digest()); // to HexString
        } catch (NoSuchAlgorithmException e) {
            System.out.println("签名失败！");
            return null;
        }
        return strDes;
    }

    public static String bytes2Hex(byte[] bts) {
        String des = "";
        String tmp = null;
        for (int i = 0; i < bts.length; i++) {
            tmp = (Integer.toHexString(bts[i] & 0xFF));
            if (tmp.length() == 1) {
                des += "0";
            }
            des += tmp;
        }
        return des;
    }


    //序列化
    public static byte[] serialize(Object obj) {
        ObjectOutputStream obi = null;
        ByteArrayOutputStream bai = null;
        try {
            bai = new ByteArrayOutputStream();
            obi = new ObjectOutputStream(bai);
            obi.writeObject(obj);
            byte[] byt = bai.toByteArray();
            return byt;
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    //反序列化
    public static Object unserizlize(byte[] byt) {
        ObjectInputStream oii = null;
        ByteArrayInputStream bis = null;
        bis = new ByteArrayInputStream(byt);
        try {
            oii = new ObjectInputStream(bis);
            Object obj = oii.readObject();
            return obj;
        } catch (Exception e) {

            e.printStackTrace();
        }


        return null;
    }

    //数组合并
    public static String[] combineArray(String[] fistArray, String[] secondArray) {
        List<String> list = new ArrayList(Arrays.asList(fistArray));
        list.addAll(Arrays.asList(secondArray));
        String[] result = list.toArray(new String[list.size()]);
        return result;
    }

    //数组末位添加一个元素
    public static String[] addArrayElement(String[] array, String element) {
        List<String> list = new ArrayList(Arrays.asList(array));
        list.add(element);
        String[] result = list.toArray(new String[list.size()]);
        return result;
    }

    public static String getRCSPrefix(Integer siteId, String clusterIndex) {
        return "S" + siteId + "_" + clusterIndex;//注意这里是大写的S
    }

    public static String getPrefix(String vehicleType, String event) {
        return vehicleType+"_"+event;
    }

    public static String getUiQueue(String vehicleType) {
        String queue = vehicleType+"_ui_monitor_vehicle.";
        return queue;
    }

    public static String getMonitorPrefix(Integer siteId) {
        return "s" + siteId;//注意这里是小写的s
    }



    /**
     * 获取优先级和距离打分
     * @param priorityCoefficient
     * @param distanceCoefficient
     * @param priority
     * @return
     */
    public static double getPriorityAndDistanceScore(Long priorityCoefficient, Long distanceCoefficient, Integer priority, SysCell vehicleCell, SysCell targetCell){
        double score = 0;
        if(priority != null){
            score= priorityCoefficient*priority;
        }
        if(vehicleCell != null && targetCell != null){
            double chargeDistance = getDistance(vehicleCell, targetCell);
            score = score - distanceCoefficient*chargeDistance;
        }
        return score;
    }

    /**
     * 获取优先级和距离打分
     * @param priorityCoefficient
     * @param distanceCoefficient
     * @param priority
     * @return
     */
    public static double getPriorityScore(Long priorityCoefficient, Long distanceCoefficient, Integer priority, double distance){
        BigDecimal score = new BigDecimal(0);
        if(priority != null){
            score= BigDecimal.valueOf(priorityCoefficient).multiply(BigDecimal.valueOf(priority));
        }
        score = score.subtract(BigDecimal.valueOf(distanceCoefficient).multiply(BigDecimal.valueOf(distance)));
        return score.longValue();
    }

    public static double getDistance(SysCell centerCell,SysCell chargerCell){
        double distance;
        if (null == centerCell || null == chargerCell) {
            distance = 10000000;
        } else {
            Integer chargerX = chargerCell.getX();
            Integer chargerY = chargerCell.getY();
            distance = Math.abs(chargerX - centerCell.getX())
                    + Math.abs(chargerY - centerCell.getY());
            if(centerCell.getAreaCode() == null || chargerCell.getAreaCode() == null || !centerCell.getAreaCode().equals(chargerCell.getAreaCode())){
                distance = distance + 10000000;
            }
        }
        return distance;
    }

    /**
     * Get LogicId By CellId
     *
     * @param cellId
     * @return
     */
    public static int getLogicIdByCellId(int cellId, int logicMapRangeSize) {
        if (cellId >= 0) {
            return cellId / logicMapRangeSize;
        }
        return -1;
    }

    public static Integer getNeighborCellId(Integer currentCellId, Integer column, Integer row, Integer startIndex, Integer direction) {
        Integer targetCellId = null;
        if (null != currentCellId && null != column && null != row && null != direction) {
            //当前cell的上方cellId
            if (0 == direction.intValue() && (currentCellId - startIndex) > column) {
                targetCellId = currentCellId - column;
            }

            //当前cell的右方cellId
            if (90 == direction.intValue() && 0 != currentCellId % column) {
                targetCellId = currentCellId + 1;
            }

            //当前cell的下方cellId
            if (180 == direction.intValue() && (currentCellId + column) <= (startIndex + column * row)) {
                targetCellId = currentCellId + column;
            }

            //当前cell的左方cellId
            if (270 == direction.intValue() && 1 != currentCellId % column) {
                targetCellId = currentCellId - 1;
            }
        }
        return targetCellId;
    }


    /*public static Cell getCell(Integer locationId, Integer siteId) {
        if (null != MapService.sitesCellsMap) {
            Map<String, Cell> cellMap = MapService.sitesCellsMap.get(siteId);
            if (null != cellMap) {
                return cellMap.get(String.valueOf(locationId));
            }
        }
        return null;
    }*/

    public static Integer getDirection(Integer workStationDirection){
        if (Constant.WORKSTATION_ANGLE_UP.equals(workStationDirection)) {
            return Constant.WORKSTATION_DIRECTION_UP;
        } else if (Constant.WORKSTATION_ANGLE_RIGHT.equals(workStationDirection)) {
            return Constant.WORKSTATION_DIRECTION_RIGHT;
        } else if (Constant.WORKSTATION_ANGLE_DOWN.equals(workStationDirection)) {
            return Constant.WORKSTATION_DIRECTION_DOWN;
        } else if (Constant.WORKSTATION_ANGLE_LEFT.equals(workStationDirection)) {
            return Constant.WORKSTATION_DIRECTION_LEFT;
        } else {
            return null;
        }
    }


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

        if (Constant.WORKSTATION_ANGLE_RIGHT.equals(workStationAngle)) {
            podAngle = podAngle + Constant.POD_ANGLE_A;
        } else if (Constant.WORKSTATION_ANGLE_UP.equals(workStationAngle)) {
            if ((podAngle + Constant.POD_ANGLE_B) >= totalAngle) {
                podAngle = podAngle + Constant.POD_ANGLE_B - totalAngle;
            } else {
                podAngle = podAngle + Constant.POD_ANGLE_B;
            }
        } else if (Constant.WORKSTATION_ANGLE_LEFT.equals(workStationAngle)) {
            if ((podAngle + Constant.POD_ANGLE_C) >= totalAngle) {
                podAngle = podAngle + Constant.POD_ANGLE_C - totalAngle;
            } else {
                podAngle = podAngle + Constant.POD_ANGLE_C;
            }
        } else if (Constant.WORKSTATION_ANGLE_DOWN.equals(workStationAngle)) {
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
     * 生成rcsToken
     * @param args
     */
    public static void main(String[] args) {
//        int siteId = 8;
//        System.out.println(encrypt(SALT + siteId, "SHA-1"));
//        String a[] = {"A", "E", "I"};
//        String b[] = {"O", "U"};
//        System.out.println(Arrays.toString(combineArray(a, b)));
//        Integer podRadius = new Double(Math.sqrt(Math.pow(850 / 2, 2) + Math.pow(1250 / 2, 2))).intValue();
//        System.out.println(podRadius);

        System.out.println(getTimeString());
    }


    /**
     * 按指定正则解析需要的字符串
     *
     * @param p
     * @param targetString
     * @return
     */
    public static String parseValueFromString(Pattern p, String targetString) {
        if (p == null || targetString == null) return null;

        Matcher m = p.matcher(targetString);
        if (m.find() && m.groupCount() > 0) {
            return m.group(1);
        } else {
            return null;
        }
    }

    /**
     * 解析taskIdStepId返回其中的taskId
     *
     * @param taskIdStepId
     * @return
     */
    public static String parseTaskIdFromStepTaskId(String taskIdStepId) {
        if (taskIdStepId == null) {
            return null;
        }
        if (taskIdStepId.contains(Constant.HYPHEN)) {
            return taskIdStepId.split(Constant.HYPHEN)[0];
        }
        return taskIdStepId;
    }

    /**
     * 解析taskIdStepId返回其中的taskId
     *
     * @param taskIdStepId
     * @return
     */
    public static String[] parseTaskIdAndStepIdFromStepTaskId(String taskIdStepId) {
        if (taskIdStepId == null) {
            return null;
        }
        if (taskIdStepId.contains(Constant.HYPHEN)) {
            return taskIdStepId.split(Constant.HYPHEN);
        }
        return new String[]{taskIdStepId};
    }

    /**
     * 切割任务确认code
     *
     * @return
     */
    public static String[] parseTaskIdAndUUIdFromAckCode(String code) {
        if (code == null) {
            return null;
        }
        if (code.contains("#")) {
            return code.split("#");
        }
        return new String[]{code};
    }

    /**
     * 获取直角三角形斜边长度
     *
     * @param a
     * @param b
     * @return
     */
    public static Integer getBevelLength(Integer a, Integer b) {
        if (a == null || b == null) {
            return null;
        }
        Long round = Math.round(Math.sqrt(a * a + b * b));
        return round.intValue();
    }

    /**
     * 返回一个动作是否是慢动作
     *
     * @param action
     * @return
     */
    /*public static boolean isSlowAction(String action) {
        if (Action.Turn.getCode().equalsIgnoreCase(action)
                || Action.SameTurn.getCode().equalsIgnoreCase(action)
                || Action.ToteTurn.getCode().equalsIgnoreCase(action)
                || Action.frockTurn.getCode().equalsIgnoreCase(action)
                || Action.FrockToteTurn.getCode().equalsIgnoreCase(action)
                || Action.Up.getCode().equalsIgnoreCase(action)
                || Action.Down.getCode().equalsIgnoreCase(action)
                || Action.BlindUp.getCode().equalsIgnoreCase(action)
                || Action.BlindDown.getCode().equalsIgnoreCase(action)
                *//*|| Action.ToteVehicleFetchTote.getCode().equalsIgnoreCase(action)*//*
                || Action.ToteVehiclePutTote.getCode().equalsIgnoreCase(action)
                || Action.RackFetchTote.getCode().equalsIgnoreCase(action)
                || Action.RackPutTote.getCode().equalsIgnoreCase(action)) {
            return true;
        } else {
            return false;
        }
    }*/

    /**
     * 获取慢动作index
     * @param actions
     * @return
     */
    /*public static List<Integer> getSlowActionIndex(List<ActionDetail> actions){
        List<Integer> indexs = new ArrayList<>();
        for(int i = 0;i < actions.size();i++){
            ActionDetail actionDetail = actions.get(i);
            if(isSlowAction(actionDetail.getAction())){
                indexs.add(i);
            }
        }
        return indexs;
    }*/


    /**
     * 返回一个动作是否是行走作
     *
     * @param action
     * @return
     */
    /*public static boolean isMoveAction(String action) {
        if (Action.GoOneCell.getCode().equalsIgnoreCase(action)
                || Action.BackOneCell.getCode().equalsIgnoreCase(action)
                || Action.DirectGoOneCell.getCode().equalsIgnoreCase(action)
                || Action.DirectBackOneCell.getCode().equalsIgnoreCase(action)
                || Action.FOLLOW.getCode().equalsIgnoreCase(action)) {
            return true;
        } else {
            return false;
        }
    }*/

    /**
     * 拼接返回充电桩主键
     *
     * @param chargerAdapterType
     * @param chargerId
     * @return
     */
    public static String getChargerKey(String chargerAdapterType, String chargerId) {
        return "A_" + chargerAdapterType + "_C_" + chargerId;
    }

    /**
     * 获取模拟数据binCode列表
     *
     * @param binCodeCount
     * @return List<String>
     */
    public static List<String> generateToteCodes(int binCodeCount) {
        List<String> toteCodes = new ArrayList<>();
        for (int binCodeIndex = 1; binCodeIndex <= binCodeCount; binCodeIndex++) {
            // 0 代表前面补充0
            // 4 代表长度为4
            // d 代表参数为正数型
            String binCode = String.format("%08d", binCodeIndex);
            System.out.println("T" + binCode + "ABC"); // 0001
            toteCodes.add("T" + binCode + "ABC");
        }
        return toteCodes;
    }

    /**
     * 获取成功返回值
     *
     * @param o
     * @return
     */
    public static BaseResult getBaseResultSuccess(Object o) {
        return new BaseResult(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc(), o);
    }

    public static String getExceptionInfo(Exception e) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        e.printStackTrace(new PrintStream(baos));
        return baos.toString();
    }

    public static String getExceptionInfo(Throwable e) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        e.printStackTrace(new PrintStream(baos));
        return baos.toString();
    }

    public static String getFunctionOption(int functionOption){
        StringBuilder binaries = new StringBuilder(Integer.toBinaryString(functionOption));
        StringBuilder bi = new StringBuilder();
        if(binaries.length() < 16){
            for(int i = 0;i < 16-binaries.length();i++){
                bi.append("0");
            }
        }
        bi.append(binaries.toString());
        return bi.toString();
    }

    /**
     * 获取发送rcs消息的路由键
     *
     * @param siteId
     * @param clusterIndex
     * @param queueName
     * @return
     */
    public static String getRCSRoutKey(Integer siteId, String clusterIndex, String queueName) {
        //注意这里是大写的S
        return "S" + siteId + "_" + clusterIndex + "_" + queueName;
    }

    public static String getTunnelKey(Integer siteId, String scopeCode, String tunnelName){
        return "S"+siteId+"_"+scopeCode+"_"+tunnelName;
    }

    /**
     * list的addAll方法
     *
     * @param originalList
     * @param list
     * @return
     */
    public static <E> List<E> listAddAll(List<E> originalList, List<E> list) {
        if (originalList == null) {
            return null;
        }
        if (CollectionUtils.isEmpty(list)) {
            return originalList;
        }
        originalList.addAll(list);
        return originalList;
    }

    /**
     * map的putAll方法
     *
     * @param originalMap
     * @param map
     * @return
     */
    public static <K, V> Map<K, V> mapPutAll(Map<K, V> originalMap, Map<K, V> map) {
        if (originalMap == null) {
            return null;
        }
        if (CollectionUtils.isEmpty(map)) {
            return originalMap;
        }
        originalMap.putAll(map);
        return originalMap;
    }

    public static List<Cell> getPoint(BigDecimal nowCellX, BigDecimal nowCellY, BigDecimal nextCellX, BigDecimal nextCellY, Integer nowDirection, Integer resultDirection) {
        List<Cell> list = new ArrayList<>();
        BigDecimal cell1X = null;
        BigDecimal cell2X = null;
        BigDecimal cell3X = null;
        BigDecimal cell1Y = null;
        BigDecimal cell2Y = null;
        BigDecimal cell3Y = null;
        if (nowDirection % 90 != 0 && resultDirection % 90 == 0) {
            if (resultDirection == 0) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 2);
                BigDecimal y = computePoint(nowCellY, nextCellY, 4);
                if (nowCellX.compareTo(nextCellX) >= 0) {
                    cell1X = nextCellX.add(x);
                } else {
                    cell1X = nowCellX.add(x);
                }
                cell2X = nextCellX;
                cell3X = nextCellX;
                cell1Y = nowCellY.subtract(y);
                cell2Y = nowCellY.subtract(y).subtract(y);
                cell3Y = nowCellY.subtract(y).subtract(y).subtract(y);
            } else if (resultDirection == 90) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 4);
                BigDecimal y = computePoint(nowCellY, nextCellY, 2);
                cell1X = nowCellX.add(x);
                cell2X = nowCellX.add(x).add(x);
                cell3X = nowCellX.add(x).add(x).add(x);
                if (nowCellY.compareTo(nextCellY) >= 0) {
                    cell1Y = nextCellY.add(y);
                } else {
                    cell1Y = nowCellY.add(y);
                }
                cell2Y = nextCellY;
                cell3Y = nextCellY;
            } else if (resultDirection == 180) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 2);
                BigDecimal y = computePoint(nowCellY, nextCellY, 4);
                if (nowCellX.compareTo(nextCellX) >= 0) {
                    cell1X = nextCellX.add(x);
                } else {
                    cell1X = nowCellX.add(x);
                }
                cell2X = nextCellX;
                cell3X = nextCellX;
                cell1Y = nowCellY.add(y);
                cell2Y = nowCellY.add(y).add(y);
                cell3Y = nowCellY.add(y).add(y).add(y);
            } else if (resultDirection == 270) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 4);
                BigDecimal y = computePoint(nowCellY, nextCellY, 2);
                cell1X = nowCellX.subtract(x);
                cell2X = nowCellX.subtract(x).subtract(x);
                cell3X = nowCellX.subtract(x).add(x).subtract(x);
                if (nowCellY.compareTo(nextCellY) >= 0) {
                    cell1Y = nextCellY.add(y);
                } else {
                    cell1Y = nowCellY.add(y);
                }
                cell2Y = nextCellY;
                cell3Y = nextCellY;
            }
        } else if (nowDirection % 90 == 0 && resultDirection % 90 != 0) {
            if (nowDirection == 180) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 2);
                BigDecimal y = computePoint(nowCellY, nextCellY, 4);
                cell1X = nowCellX;
                cell2X = nowCellX;
                if (nowCellX.compareTo(nextCellX) >= 0) {
                    cell3X = nextCellX.add(x);
                } else {
                    cell3X = nowCellX.add(x);
                }
                cell1Y = nowCellY.add(y);
                cell2Y = nowCellY.add(y).add(y);
                cell3Y = nowCellY.add(y).add(y).add(y);
            } else if (nowDirection == 90) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 4);
                BigDecimal y = computePoint(nowCellY, nextCellY, 2);
                cell1X = nowCellX.add(x);
                cell2X = nowCellX.add(x).add(x);
                cell3X = nowCellX.add(x).add(x).add(x);
                cell1Y = nowCellY;
                cell2Y = nowCellY;
                if (nowCellY.compareTo(nextCellY) >= 0) {
                    cell3Y = nextCellY.add(y);
                } else {
                    cell3Y = nowCellY.add(y);
                }
            } else if (nowDirection == 0) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 2);
                BigDecimal y = computePoint(nowCellY, nextCellY, 4);
                cell1X = nowCellX;
                cell2X = nowCellX;
                if (nowCellX.compareTo(nextCellX) >= 0) {
                    cell3X = nextCellX.add(x);
                } else {
                    cell3X = nowCellX.add(x);
                }
                cell1Y = nowCellY.subtract(y);
                cell2Y = nowCellY.subtract(y).subtract(y);
                cell3Y = nowCellY.subtract(y).subtract(y).subtract(y);
            } else if (nowDirection == 270) {
                BigDecimal x = computePoint(nowCellX, nextCellX, 4);
                BigDecimal y = computePoint(nowCellY, nextCellY, 2);
                cell1X = nowCellX.subtract(x);
                cell2X = nowCellX.subtract(x).subtract(x);
                cell3X = nowCellX.subtract(x).subtract(x).subtract(x);
                cell1Y = nowCellY;
                cell2Y = nowCellY;
                if (nowCellY.compareTo(nextCellY) >= 0) {
                    cell3Y = nextCellY.add(y);
                } else {
                    cell3Y = nowCellY.add(y);
                }
            }
        } else if (nowDirection % 90 == 0 && resultDirection % 90 == 0) {
            BigDecimal x = computePoint(nowCellX, nextCellX, 2);
            BigDecimal y = computePoint(nowCellY, nextCellY, 2);
            if (nowDirection == 0) {
                cell1X = nowCellX;
                cell2X = nowCellX;
                if (nextCellX.compareTo(nowCellX) >= 0) {
                    cell3X = nowCellX.add(x);
                } else {
                    cell3X = nextCellX.add(x);
                }
                cell1Y = nowCellY.subtract(y);
                cell2Y = nextCellY;
                cell3Y = nextCellY;
            } else if (nowDirection == 270) {
                cell1X = nowCellX.subtract(x);
                cell2X = nextCellX;
                cell3X = nextCellX;
                cell1Y = nowCellY;
                cell2Y = nowCellY;
                if (nextCellY.compareTo(nowCellY) >= 0) {
                    cell3Y = nowCellY.add(y);
                } else {
                    cell3Y = nextCellY.add(y);
                }
            } else if (nowDirection == 90) {
                cell1X = nowCellX.add(x);
                cell2X = nextCellX;
                cell3X = nextCellX;
                cell1Y = nowCellY;
                cell2Y = nowCellY;
                if (nextCellY.compareTo(nowCellY) >= 0) {
                    cell3Y = nowCellY.add(y);
                } else {
                    cell3Y = nextCellY.add(y);
                }
            } else if (nowDirection == 180) {
                cell1X = nowCellX;
                cell2X = nowCellX;
                if (nextCellX.compareTo(nowCellX) >= 0) {
                    cell3X = nowCellX.add(x);
                } else {
                    cell3X = nextCellX.add(x);
                }
                cell1Y = nowCellY.add(y);
                cell2Y = nextCellY;
                cell3Y = nextCellY;
            }

        }
        Cell cell0 = new Cell();
        cell0.setX(nowCellX.intValue());
        cell0.setY(nowCellY.intValue());
        list.add(cell0);
        Cell cell1 = new Cell();
        cell1.setX(cell1X.intValue());
        cell1.setY(cell1Y.intValue());
        list.add(cell1);
        Cell cell2 = new Cell();
        cell2.setX(cell2X.intValue());
        cell2.setY(cell2Y.intValue());
        list.add(cell2);
        Cell cell3 = new Cell();
        cell3.setX(cell3X.intValue());
        cell3.setY(cell3Y.intValue());
        list.add(cell3);
        Cell cell4 = new Cell();
        cell4.setX(nextCellX.intValue());
        cell4.setY(nextCellY.intValue());
        list.add(cell4);

        return list;
    }

    private static BigDecimal computePoint(BigDecimal start, BigDecimal end, int param) {
        BigDecimal p = end.subtract(start);
        BigDecimal k = new BigDecimal(-1);
        if (p.doubleValue() < 0) {
            p = p.multiply(k);
        }
        p = p.divide(new BigDecimal(param), 2, RoundingMode.CEILING);
        return p;
    }

    /**
     * 根据角度获取方向
     *
     * @param angle
     * @return
     */
    public static Integer getDirectionByAngle(Integer angle) {
        if (angle == null) {
            return null;
        }
        if (angle == 0) {
            return 0;
        }
        if (angle == 90) {
            return 1;
        }
        if (angle == 180) {
            return 2;
        }
        if (angle == 270) {
            return 3;
        }
        return angle;
    }

    /**
     * 转弯优化
     *
     * @param pathActions
     */
    /*public static void turnOptimize(List<PathAction> pathActions, List<Integer> aisleCellIdList) {
        if (org.apache.commons.collections.CollectionUtils.isEmpty(pathActions) || pathActions.size() == 1) {
            return;
        }
        int var1 = -1;
        int var3 = -1;
        boolean iscontainAisleCellId = false;

        List<Integer> preCellId = new ArrayList<>();
        for (int i = 0; i < pathActions.size(); i++) {
            PathAction pathAction = pathActions.get(i);
            preCellId.add(pathAction.getLocationId());
            if (!pathAction.getRotateLockFlag()) {
                continue;
            }
            List<ActionDetail> actions = pathAction.getActions();
            boolean var6 = false;
            if (org.apache.commons.collections.CollectionUtils.isNotEmpty(actions)) {
                for (int j = 0; j < actions.size(); j++) {
                    if (com.mushiny.wcs.entity.Action.Turn.getCode().equals(actions.get(j).getAction())) {
                        Integer var4 = Integer.valueOf(actions.get(j).getParams().get(0));
                        if (var1 == -1) {
                            var1 = i;
                            var3 = var4;
                            iscontainAisleCellId = false;
                        } else {
                            if (Math.abs(var3 - var4) == 180) {
                                var6 = true;
                            } else {
                                var1 = i;
                                var3 = var4;
                                iscontainAisleCellId = false;
                            }
                        }
                        break;
                    }
                }
            }
//            if (var6 && !preCellId.contains(pathAction.getLocationId())) {
            if (var6 && !iscontainAisleCellId){
                ActionDetail var7 = null;
                String var8 = null;
                for (ActionDetail var9 : actions) {
                    if (var9.getAction().equals(com.mushiny.wcs.entity.Action.Turn.getCode())) {
                        var7 = var9;
                    } else if (var9.getAction().contains("A")) {
                        var8 = var9.getAction();
                    }
                }
                actions.remove(var7);
                pathAction.setRotateLockFlag(false);
                pathAction.setSlowActionFlag(false);
                for (int m = var1; m < i; m++) {
                    PathAction var10 = pathActions.get(m);
                    var10.setAngle(pathAction.getAngle());
                    for (ActionDetail var11 : var10.getActions()) {
                        if (var11.getAction().equals(com.mushiny.wcs.entity.Action.Turn.getCode())) {
                            var11.setAction(var7.getAction());
                            var11.setParams(var7.getParams());
                        } else if (var11.getAction().contains("A")) {
                            var11.setAction(var8);
                        }
                    }
                }
                var1 = -1;
            }
            if (!CollectionUtils.isEmpty(aisleCellIdList) && aisleCellIdList.contains(pathAction.getLocationId())){
                iscontainAisleCellId = true;
            }
        }
    }*/

    /**
     * list去重
     *
     * @param list
     * @param <T>
     * @return
     */
    public static <T> List<T> removeDuplicates(List<T> list) {
        List<T> newList = new ArrayList<T>();
        for (T element : list) {
            if (!newList.contains(element)) {
                newList.add(element);
            }
        }
        return newList;
    }

    public static boolean objectEqual(Object v1,Object v2){
        boolean flag = false;
        if(v1 == null && v2 == null){
            flag = true;
        }
        if(v1 != null && v1.equals(v2)){
            flag = true;
        }
        return flag;
    }

    /**
     * 获取小车与优先级和距离优先级打分
     * @param
     * @param
     * @param
     * @return
     */
    /*public static long getPriorityAndDistanceScore(Integer priorityCoefficient, Integer distanceCoefficient, Integer priority, Cell vehicleCell, Integer vehicleCellId, Cell targetCell){
        long score = 0;
        if(priority != null){
            score= priorityCoefficient.longValue() * priority.longValue();
        }

        Integer chargeDistance = getDistance(vehicleCell, targetCell, vehicleCellId, targetCell.getId());
        score = score - distanceCoefficient.longValue() * chargeDistance.longValue();
        return score;
    }

    private static Integer getDistance(Cell centerCell,Cell chargerCell,Integer center,Integer chargerCellId){
        Integer distance;
        if (null == centerCell || null == chargerCell) {
            distance = Math.abs(center - chargerCellId);
        } else {
            Integer chargerX = chargerCell.getX();
            Integer chargerY = chargerCell.getY();
            distance = Math.abs(chargerX - centerCell.getX())
                    + Math.abs(chargerY - centerCell.getY());
        }
        return distance;
    }*/

    public static String getThreadName(Integer siteId, ThreadType threadType){
        return "RMS_THREAD_"+threadType+"_S_"+siteId;
    }

    public static String getThreadName(Integer siteId, String threadType){
        return "RMS_THREAD_"+threadType+"_S_"+siteId;
    }

    public static String getThreadName(Integer siteId, ThreadType threadType,String others){
        return "RMS_THREAD_"+threadType+"_S_"+siteId+"_"+others;
    }

    public static String encryptPassword(String password) {
        return encrypt(SALT + password, "SHA-1");
    }

    public static Map<String,String> objectToMap(Object o){
        Map<String,String> map = new HashMap<>();
        Class<?> clazz = o.getClass();
        for(Field field : clazz.getDeclaredFields()){
            field.setAccessible(true);
            try {
                map.put(field.getName(),GSON.toJson(field.get(o)));
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }
        return map;
    }

    public static String getVehicleSitePath(Integer siteId,String vehicleCode,String adapterType, String classPath, Level level, String platform, String adapter, String hardware){
        String site = siteId==null?"global":"site"+siteId.toString();
        String projectName = getProjectName(classPath,platform,adapter,hardware);
        String path = site;
        if(adapter == null){
            adapter = "adapter";
        }
        if(hardware == null){
            hardware = "hardware";
        }
        if(projectName.contains(adapter)){
            path = path + File.separator + adapter+File.separator+projectName;
        }else if(projectName.contains(hardware)){
            path = path + File.separator + hardware+File.separator+projectName;
        }else{
            path = path + File.separator +projectName;
        }
        String levelLowerCase = level.toString().toLowerCase();
        //String timeZone = TimeZone.getDefault().getID().replace(File.separator,"-");
        String timeZoneId = "GMT+8";
        if(GlobalMemory.zoneId != null){
            if(GlobalMemory.zoneId > 0){
                timeZoneId = "GMT+"+GlobalMemory.zoneId;
            }else{
                timeZoneId = "GMT"+GlobalMemory.zoneId;
            }
        }
        if(Level.ERROR.equals(level)){
            path = path + File.separator + levelLowerCase + File.separator + levelLowerCase+"-"+adapterType+"-"+vehicleCode+"_%d{yyyy-MM-dd_HH}_"+timeZoneId;
        }else{
            path = path + File.separator + "%d{yyyy-MM-dd, aux}"+ File.separator + "%d{HH, aux}" + File.separator + levelLowerCase+"-"+adapterType+"-"+vehicleCode+"_%d{yyyy-MM-dd_HH}_"+timeZoneId;
        }
        return path;
    }

    public static String getAsyncVehicleSitePath(Integer siteId,String vehicleCode,String adapterType, String classPath, Level level, String platform, String adapter, String hardware){
        String site = siteId==null?"global":"site"+siteId.toString();
        if(adapter == null){
            adapter = "adapter";
        }
        if(hardware == null){
            hardware = "hardware";
        }
        String key = createId(site,vehicleCode,adapterType,classPath,level,platform,adapter,hardware);
        String path = GlobalMemory.logPaths.get(key);
        if(path != null){
            return path;
        }
        String projectName = getProjectName(classPath,platform,adapter,hardware);
        path = site;

        if(projectName.contains(adapter)){
            path = path + File.separator + adapter+File.separator+projectName;
        }else if(projectName.contains(hardware)){
            path = path + File.separator + hardware+File.separator+projectName;
        }else{
            path = path + File.separator +projectName;
        }
        String levelLowerCase = level.toString().toLowerCase();
        //String timeZone = TimeZone.getDefault().getID().replace(File.separator,"-");
        String timeZoneId = "GMT+8";
        if(GlobalMemory.zoneId != null){
            if(GlobalMemory.zoneId > 0){
                timeZoneId = "GMT+"+GlobalMemory.zoneId;
            }else{
                timeZoneId = "GMT"+GlobalMemory.zoneId;
            }
        }
        if(Level.ERROR.equals(level)){
            path = path + File.separator + levelLowerCase + File.separator +site+"-"+ levelLowerCase+"-"+adapterType+"-"+vehicleCode+"-"+timeZoneId;
        }else{
            path = path + File.separator + "%d{yyyy-MM-dd, aux}" + File.separator + "%d{HH, aux}" + File.separator +site+"-"+ levelLowerCase+"-"+adapterType+"-"+vehicleCode+"-"+timeZoneId;
        }
        GlobalMemory.logPaths.putIfAbsent(key,path);
        return path;
    }

    /**
     *
     * @param siteId
     * @return
     */
    public static String getSitePath(Integer siteId, String classPath, Level level, String platform, String adapter, String hardware){
        String site = siteId==null?"global":"site"+siteId.toString();
        String projectName = getProjectName(classPath,platform,adapter,hardware);
        String path = site;
        if(adapter == null){
            adapter = "adapter";
        }
        if(hardware == null){
            hardware = "hardware";
        }
        
        if(projectName.contains(adapter)){
            path = path + File.separator + adapter+File.separator+projectName;
        }else if(projectName.contains(hardware)){
            path = path + File.separator + hardware+File.separator+projectName;
        }else{
            path = path + File.separator +projectName;
        }
        String levelLowerCase = level.toString().toLowerCase();
        //String timeZone = TimeZone.getDefault().getID().replace(File.separator,"-");
        String timeZoneId = "GMT+8";
        if(GlobalMemory.zoneId != null){
            if(GlobalMemory.zoneId > 0){
                timeZoneId = "GMT+"+GlobalMemory.zoneId;
            }else{
                timeZoneId = "GMT"+GlobalMemory.zoneId;
            }
        }
        if(Level.ERROR.equals(level)){
            path = path + File.separator + levelLowerCase + File.separator + levelLowerCase+"-"+projectName+"_%d{yyyy-MM-dd_HH}_"+timeZoneId;
        }else{
            path = path + "/%d{yyyy-MM-dd, aux}/%d{HH, aux}/" + levelLowerCase+"-"+projectName+"_%d{yyyy-MM-dd_HH}_"+timeZoneId;
        }
        return path;
    }

    public static String getAsyncSitePath(Integer siteId, String classPath, Level level, String platform, String adapter, String hardware){
        String site = siteId==null?"global":"site"+siteId.toString();
        if(adapter == null){
            adapter = "adapter";
        }
        if(hardware == null){
            hardware = "hardware";
        }
        String key = createId(site,classPath,level,platform,adapter,hardware);
        String path = GlobalMemory.logPaths.get(key);
        if(path != null){
            return path;
        }
        String projectName = getProjectName(classPath,platform,adapter,hardware);
        path = site;

        if(projectName.contains(adapter)){
            path = path + File.separator + adapter+File.separator+projectName;
        }else if(projectName.contains(hardware)){
            path = path + File.separator + hardware+File.separator+projectName;
        }else{
            path = path + File.separator +projectName;
        }
        String levelLowerCase = level.toString().toLowerCase();
        //String timeZone = TimeZone.getDefault().getID().replace(File.separator,"-");
        String timeZoneId = "GMT+8";
        if(GlobalMemory.zoneId != null){
            if(GlobalMemory.zoneId > 0){
                timeZoneId = "GMT+"+GlobalMemory.zoneId;
            }else{
                timeZoneId = "GMT"+GlobalMemory.zoneId;
            }
        }
        if(Level.ERROR.equals(level)){
            path = path + File.separator + levelLowerCase + File.separator + site + "-" +  levelLowerCase+"-"+projectName+"-"+timeZoneId;
        }else{
            path = path + File.separator + "%d{yyyy-MM-dd, aux}"+ File.separator+"%d{HH, aux}" + File.separator + site + "-" +   levelLowerCase+"-"+projectName+"-"+timeZoneId;
        }
        GlobalMemory.logPaths.putIfAbsent(key,path);
        return path;
    }

    public static String getProjectName(String classPath,String platform,String adapter,String hardware){
        String name = "middle-platform";
        if(classPath == null){
            return name;
        }
        Class aClass = null;
        try {
            aClass = Class.forName(classPath);
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
        if(aClass != null){
            String path = aClass.getProtectionDomain().getCodeSource().getLocation().getPath();
            if(path != null){
                int i;
                if(path.contains("jar")){
                    i = path.lastIndexOf("jar");
                }else{
                    i = path.lastIndexOf("target");
                }
                path = path.substring(0,i-1);
                i = path.lastIndexOf("/")+1;
                path = path.substring(i);
                if(platform != null && path.contains(platform)){
                    name = platform;
                }else {
                    name = path;
                }
            }
        }
        if(name.contains("/")){
            name = name.substring(name.lastIndexOf("/"));
        }
        if(name.contains("middle-platform")){
            name = "middle-platform";
        }
        return name;
    }

    /**
     * 1 -site 2-type 3-code
     * @param params
     * @return
     */
    public static String createId(Object... params){
        if(params == null || params.length==0){
            return null;
        }
        StringBuilder id = new StringBuilder("S");
        for(Object param:params){
            if(param != null){
                id.append("_").append(param);
            }
        }
        return id.toString();
    }

    public static Integer regexSiteId(String id){
        if(id != null){
            int index = id.indexOf("_");
            String siteId = null;
            if(index >= 0){
                siteId = id.substring(index+1);
                index = siteId.indexOf("_");
                if(index >= 0){
                    siteId = siteId.substring(0,index);
                }
            }
            if(siteId != null && siteId.matches("-?\\d+(\\.\\d+)?")){
                return Integer.parseInt(siteId);
            }
        }
        return null;
    }

    /**
     * 执行脚本
     * @param expression
     * @param params
     * @return
     * @throws ScriptException
     */
    public static Object executeScript(String expression,Map<String,Object> params) throws ScriptException {
        if(expression == null){
            return null;
        }
        ScriptEngineManager scriptEngineManager = new ScriptEngineManager();
        ScriptEngine engine = scriptEngineManager.getEngineByName("JavaScript");
        expression = getExpression(expression,params);
        Object result = engine.eval(expression);
        if(result instanceof Boolean){
            return result;
        }else{
            return true;
        }
    }

    public static String getExpression(String expression,Map<String,Object> params){
        if(!CollectionUtils.isEmpty(params)){
            for(String paramKey : params.keySet()){
                String key = "@"+paramKey;
                int i = expression.indexOf(key);
                while (i != -1){
                    int j = i+key.length();
                    String next = expression.substring(j);
                    if(next.startsWith(">") || next.startsWith("<") || next.startsWith("=") || next.startsWith(".equals") || next.startsWith(";")){
                        String start = expression.substring(0,j);
                        expression = start.replace(key,"'"+params.get(paramKey)+"'")+expression.substring(j);
                        i = expression.indexOf(key);
                    }else{
                        String last = expression.substring(j);
                        i = last.indexOf(key);
                    }
                }
            }
        }
        while(expression.contains("@")){
            int index = expression.indexOf("@");
            if(index != -1){
                int paramIndex = index;
                for(int i = index+1;i < expression.length();i++){
                    String next = expression.substring(i-1,i);
                    if(next.startsWith(" ") || next.startsWith(">") || next.startsWith("<") || next.startsWith("=") || next.startsWith(".equals") || next.startsWith(";")){
                        paramIndex = i-1;
                        break;
                    }
                }
                String paramKey = expression.substring(index,paramIndex);
                if(!StringUtils.isEmpty(paramKey)){
                    expression = expression.replace(paramKey,"null");
                }
            }
        }
        return expression;
    }

    /**
     * 判断载具是否在系统中
     * @param loadId
     * @return
     */
    public static boolean checkLoadIsTrue(String loadId){
        return !StringUtils.isEmpty(loadId) && !loadId.equals("0") && !loadId.startsWith("#virtual");
    }

    public static String getJsonMessage(String path){
        StringBuilder stringBuilder = new StringBuilder();
        try {
            ClassPathResource classPathResource = new ClassPathResource(path);
            InputStreamReader inputStreamReader = new InputStreamReader(classPathResource.getInputStream(), "UTF-8");
            BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
            String tmp = null;
            while ((tmp = bufferedReader.readLine()) != null) {
                stringBuilder.append(tmp);
            }
            bufferedReader.close();
            return stringBuilder.toString();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public static double getPathDistance(List<Relation> relations){
        double distance = 0;
        if(!CollectionUtils.isEmpty(relations)){
            for(Relation relation : relations){
                if(relation != null && relation.getDistance() != null){
                    distance = distance + relation.getDistance();
                }
            }
        }
        return distance;
    }

    /**
     * 校验内存是否发生变化
     * @param vehicleInfo
     * @param dbVehicleInfo
     * @return
     */
    public static VehicleInfo vehicleInfoIsChange(VehicleInfo vehicleInfo,VehicleInfo dbVehicleInfo){
        VehicleInfo saveInfo = null;
        if(vehicleInfo != null && dbVehicleInfo != null){
            if(dbVehicleInfo.isEmergencyStop() != vehicleInfo.isEmergencyStop()){
                saveInfo = new VehicleInfo();
                saveInfo.setEmergencyStop(vehicleInfo.isEmergencyStop());
            }

            if(dbVehicleInfo.getAreaCode() != null && !dbVehicleInfo.getAreaCode().equals(vehicleInfo.getAreaCode())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setAreaCode(vehicleInfo.getAreaCode());
            }

            if(vehicleInfo.getAreaCode() != null && !vehicleInfo.getAreaCode().equals(dbVehicleInfo.getAreaCode())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setAreaCode(vehicleInfo.getAreaCode());
            }

            if(dbVehicleInfo.getCurrentLocationId() != null && !dbVehicleInfo.getCurrentLocationId().equals(vehicleInfo.getCurrentLocationId())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setCurrentLocationId(vehicleInfo.getCurrentLocationId());
            }

            if(vehicleInfo.getCurrentLocationId() != null && !vehicleInfo.getCurrentLocationId().equals(dbVehicleInfo.getCurrentLocationId())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setCurrentLocationId(vehicleInfo.getCurrentLocationId());
            }

            if(dbVehicleInfo.getCurrentNaviId() != null && !dbVehicleInfo.getCurrentNaviId().equals(vehicleInfo.getCurrentNaviId())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setCurrentNaviId(vehicleInfo.getCurrentNaviId());
            }

            if(vehicleInfo.getCurrentNaviId() != null && !vehicleInfo.getCurrentNaviId().equals(dbVehicleInfo.getCurrentNaviId())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setCurrentNaviId(vehicleInfo.getCurrentNaviId());
            }

            if(dbVehicleInfo.getX() != null && !dbVehicleInfo.getX().equals(vehicleInfo.getX())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setX(vehicleInfo.getX());
            }

            if(vehicleInfo.getX() != null && !vehicleInfo.getX().equals(dbVehicleInfo.getX())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setX(vehicleInfo.getX());
            }

            if(dbVehicleInfo.getY() != null && !dbVehicleInfo.getY().equals(vehicleInfo.getY())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setY(vehicleInfo.getY());
            }

            if(vehicleInfo.getY() != null && !vehicleInfo.getY().equals(dbVehicleInfo.getY())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setY(vehicleInfo.getY());
            }

            if(dbVehicleInfo.getBattery() != null && !dbVehicleInfo.getBattery().equals(vehicleInfo.getBattery())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setBattery(vehicleInfo.getBattery());
            }

            if(vehicleInfo.getBattery() != null && !vehicleInfo.getBattery().equals(dbVehicleInfo.getBattery())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setBattery(vehicleInfo.getBattery());
            }

            if(dbVehicleInfo.getBatteryVoltage() != null && !dbVehicleInfo.getBatteryVoltage().equals(vehicleInfo.getBatteryVoltage())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
            }

            if(vehicleInfo.getBatteryVoltage() != null && !vehicleInfo.getBatteryVoltage().equals(dbVehicleInfo.getBatteryVoltage())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setBatteryVoltage(vehicleInfo.getBatteryVoltage());
            }

            if(dbVehicleInfo.getBatteryTemperature() != null && !dbVehicleInfo.getBatteryTemperature().equals(vehicleInfo.getBatteryTemperature())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
            }

            if(vehicleInfo.getBatteryTemperature() != null && !vehicleInfo.getBatteryTemperature().equals(dbVehicleInfo.getBatteryTemperature())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setBatteryTemperature(vehicleInfo.getBatteryTemperature());
            }

            if(dbVehicleInfo.getDirection() != null && !dbVehicleInfo.getDirection().equals(vehicleInfo.getDirection())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setDirection(vehicleInfo.getDirection());
            }

            if(vehicleInfo.getDirection() != null && !vehicleInfo.getDirection().equals(dbVehicleInfo.getDirection())){
                if(saveInfo == null){
                    saveInfo = new VehicleInfo();
                }
                saveInfo.setDirection(vehicleInfo.getDirection());
            }

            List<Container> dbContainers = dbVehicleInfo.getContainers();
            List<Container> containers = vehicleInfo.getContainers();

            if(!CollectionUtils.isEmpty(dbContainers) && !CollectionUtils.isEmpty(containers)){
                boolean containerHasChange = false;
                for(Container container : dbContainers){
                    Container vl = vehicleInfo.getContainers().get(container.getIndex());
                    if((vl.getLoadCode() != null && !vl.getLoadCode().equals(container.getLoadCode())) || (container.getLoadCode() != null && !container.getLoadCode().equals(vl.getLoadCode()))){
                        containerHasChange =  true;
                        break;
                    }
                    if((vl.getLoadAngle() != null && !vl.getLoadAngle().equals(container.getLoadAngle())) || (container.getLoadAngle() != null && !container.getLoadAngle().equals(vl.getLoadAngle()))){
                        containerHasChange =  true;
                        break;

                    }
                }
                if(containerHasChange){
                    if(saveInfo == null){
                        saveInfo = new VehicleInfo();
                    }
                    saveInfo.setContainers(vehicleInfo.getContainers());
                }
            }
            if(saveInfo != null){
                saveInfo.setSiteId(vehicleInfo.getSiteId());
                saveInfo.setVehicleCode(vehicleInfo.getVehicleCode());
                saveInfo.setVehicleType(vehicleInfo.getVehicleType());
                saveInfo.setVehicleModel(vehicleInfo.getVehicleModel());
            }
        }
        return saveInfo;
    }

    /**
     * 校验内存是否发生变化
     * @param load
     * @param dbLoad
     * @return
     */
    public static boolean loadIsChange(Load load, Load dbLoad){
        if(load.getLocationId() != null && !load.getLocationId().equals(dbLoad.getLocationId())){
            return true;
        }
        if(dbLoad.getLocationId() != null && !dbLoad.getLocationId().equals(load.getLocationId())){
            return true;
        }

        if(load.getStorageUniqueId() != null && !load.getStorageUniqueId().equals(dbLoad.getStorageUniqueId())){
            return true;
        }
        if(dbLoad.getStorageUniqueId() != null && !dbLoad.getStorageUniqueId().equals(load.getStorageUniqueId())){
            return true;
        }

        if(load.getFullEfficiency() != null && !load.getFullEfficiency().equals(dbLoad.getFullEfficiency())){
            return true;
        }
        if(dbLoad.getFullEfficiency() != null && !dbLoad.getFullEfficiency().equals(load.getFullEfficiency())){
            return true;
        }

        if(load.getAngle() != null && !load.getAngle().equals(dbLoad.getAngle())){
            return true;
        }
        if(dbLoad.getAngle() != null && !dbLoad.getAngle().equals(load.getAngle())){
            return true;
        }

        if(load.getDisabled() != null && !load.getDisabled().equals(dbLoad.getDisabled())){
            return true;
        }
        if(dbLoad.getDisabled() != null && !dbLoad.getDisabled().equals(load.getDisabled())){
            return true;
        }

        if(load.getLoadSpecificationCode() != null && !load.getLoadSpecificationCode().equals(dbLoad.getLoadSpecificationCode())){
            return true;
        }
        if(dbLoad.getLoadSpecificationCode() != null && !dbLoad.getLoadSpecificationCode().equals(load.getLoadSpecificationCode())){
            return true;
        }

        if(load.getTemplate() != null && !load.getTemplate().equals(dbLoad.getTemplate())){
            return true;
        }
        if(dbLoad.getTemplate() != null && !dbLoad.getTemplate().equals(load.getTemplate())){
            return true;
        }
        return false;
    }

    public static boolean actionExecuteParam(ExecuteParam executeParam, Map<String,Object> params, String taskId, CommonSiteMemory commonSiteMemory){
        if(executeParam == null){
            return true;
        }
        Boolean hasLoad = executeParam.getHasLoad();
        boolean loadFlag = true;
        if(hasLoad != null){
            List<CustomLoadParam> customLoadParams = ReplaceUtil.getListValue(params.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.STORE));
            boolean vehicleLoads = true;
            if(CollectionUtils.isEmpty(customLoadParams)){
                vehicleLoads = false;
            }else{
                long count = customLoadParams.stream().filter(customLoadParam -> customLoadParam.getLoadCode() != null && !"0".equals(customLoadParam.getLoadCode())).count();
                if(count <= 0){
                    vehicleLoads = false;
                }
            }
            if(vehicleLoads != hasLoad){
                loadFlag = false;
            }
        }
        List<String> loadGroups = executeParam.getLoadGroups();
        boolean loadGroupFlag = true;
        if(!CollectionUtils.isEmpty(loadGroups)){
            List<CustomLoadParam> customLoadParams = ReplaceUtil.getListValue(params.get(ParamType.VEHICLE +Constant.HYPHEN+ParamType.STORE));
            if(CollectionUtils.isEmpty(customLoadParams)){
                loadGroupFlag = false;
            }else{
                List<String> loadUniqueIds = customLoadParams.stream().filter(customLoadParam -> customLoadParam.getLoadId() != null).map(CustomLoadParam::getLoadId).collect(Collectors.toList());
                List<String> loads = commonSiteMemory.getCustomGroupCodes(loadGroups);
                if(CollectionUtils.isEmpty(loadUniqueIds) || Collections.disjoint(loads,loadUniqueIds)){
                    loadGroupFlag = false;
                }
            }
        }
        List<String> customTaskCodes = executeParam.getCustomTaskCodes();
        boolean codeFlag = true;
        if(!CollectionUtils.isEmpty(customTaskCodes)){
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            if(!customTaskCodes.contains(vehicleTask.getCustomCode())){
                codeFlag = false;
            }
        }
        return loadFlag && loadGroupFlag && codeFlag;
    }

    public static boolean checkVehicleAndLoadHeight(VehicleModel vehicleModel, LockStoreCellValue lockStoreCellValue, CommonSiteMemory commonSiteMemory){
        String loadId = Util.createId(commonSiteMemory.getSiteId(),lockStoreCellValue.getLoadType(),lockStoreCellValue.getLoadCode());
        Load load = commonSiteMemory.getLoadById(loadId);
        if(load != null){
            LoadSpecification loadSpecification = commonSiteMemory.getLoadSpecification(load.getLoadSpecificationCode());
            if(loadSpecification != null && loadSpecification.getEmptyVehicleRun() != null && loadSpecification.getEmptyVehicleRun()){
                return vehicleModel.getSupportLoadModels() != null && vehicleModel.getSupportLoadModels().contains(loadSpecification.getCode());
            }
        }
        return false;
    }

    public static List<String> listAddDistinct(List<String> a,List<String> b){
        if(a == null){
            a = new ArrayList<>();
        }
        if(b != null){
            for(String p : b){
                if(!a.contains(p)){
                    a.add(p);
                }
            }
        }
        return a;
    }

    public static <T> T getMapAdditional(Map<String,Object> additional,String key,Object defaultValue){
        T value = null;
        if (additional != null && additional.get(Constant.dao) != null) {
            try {
                Type type = new TypeToken<Map<String, Object>>() {
                }.getType();
                Map<String, Object> dao = Util.GSON.fromJson(Util.GSON.toJson(additional.get(Constant.dao)), type);
                Object originalValue = dao.get(key);
                if(originalValue != null){
                    if (defaultValue instanceof Integer) {
                        if (originalValue instanceof Double) {
                            value = (T) new Integer(((Double) originalValue).intValue());
                        } else if (originalValue instanceof Integer) {
                            value = (T) originalValue;
                        }
                    } else if (defaultValue instanceof Double) {
                        if (originalValue instanceof Integer) {
                            value = (T) new Double(((Integer) originalValue).doubleValue());
                        } else if (originalValue instanceof Double) {
                            value = (T) originalValue;
                        }
                    } else {
                        value = (T) originalValue;
                    }
                }
            } catch (Exception e) {
                value = (T) defaultValue;
            }
        }
        if(value == null){
            value = (T) defaultValue;
        }
        return value;
    }

    public static void executeTime(Integer siteId,String name,Runnable runnable){
        Timer.Context context = null;
        if(System.currentTimeMillis() <= GlobalMemory.recordMetricsTime){
            String key = Util.createId(siteId,name);
            String timeKey = Util.createId(siteId,name,"time");
            GlobalMemory.metricRegistry.meter(key).mark();
            context = GlobalMemory.metricRegistry.timer(timeKey,()->new Timer(new SlidingTimeWindowReservoir(GlobalMemory.recordMetricsMin, TimeUnit.MINUTES))).time();
        }
        try {
            runnable.run();
        } finally {
            if(context != null){
                context.stop();
                context.close();
            }
        }

    }

    public static String createSystemActionKey(Integer siteId, VehicleAction vehicleAction){
        String key;
        if(vehicleAction.getVehicleUniqueId() != null){
            key = Util.createId(siteId,vehicleAction.getVehicleUniqueId(),vehicleAction.getActionType(),vehicleAction.getSequenceId());
        }else if(vehicleAction.getDeviceId() != null){
            key = Util.createId(siteId,vehicleAction.getDeviceId(),vehicleAction.getActionType(),vehicleAction.getSequenceId());
        }else if(!CollectionUtils.isEmpty(vehicleAction.getActionParameters())){
            StringBuilder id = new StringBuilder("S_").append(siteId);
            for(ActionParameter actionParameter : vehicleAction.getActionParameters()){
                id.append("_").append(actionParameter.getCode()).append(actionParameter.getValue());
            }
            key = id.toString();
        }else{
            key = vehicleAction.getActionType();
        }
        return key;
    }

    // 获取分钟:秒:毫秒。 00:00:000
    public static String getTimeString() {

        // 获取当前时间
        LocalTime now = LocalTime.now();

        // 定义格式：分钟:秒:毫秒（例如：15:30:456）
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("mm:ss:SSS");

        // 格式化时间
        String formattedTime = now.format(formatter);
        return formattedTime;
    }

}
