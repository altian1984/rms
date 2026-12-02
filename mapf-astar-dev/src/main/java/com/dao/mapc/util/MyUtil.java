package com.dao.mapc.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * @author Jie.Tan
 * @date 2025/1/8 11:32
 */
public class MyUtil {

    public static String getOppositeEdgeId(String edgeId) {
        int underscoreIndex = edgeId.indexOf('_');

        if (underscoreIndex == -1) {
            return null;
        }

        String part1 = edgeId.substring(0, underscoreIndex);
        String part2 = edgeId.substring(underscoreIndex + 1);

        return part2 + "_" + part1;
    }

    public static String getNameBySiteAndArea(Integer siteId, String areaCode) {
        return "S" + siteId + "_" + "A" + areaCode;
    }

    public static LinkedList<String> getSubList(LinkedList<String> list, String middle, String end) {
        if (list == null || list.isEmpty() || middle == null || end == null) {
            return new LinkedList<>(); // 返回空链表
        }

        int middleIndex = list.indexOf(middle);
        int endIndex = list.indexOf(end);

        if (middleIndex == -1 || endIndex == -1) {
            return new LinkedList<>(); // 返回空链表
        }

        LinkedList<String> subList = new LinkedList<>();

        // 获取 middle 和 end 在链表中的实际位置
        int start = Math.min(middleIndex, endIndex);
        int finish = Math.max(middleIndex, endIndex);

        // 根据 middle 和 end 的实际位置，决定遍历方向
        if (list.indexOf(middle) <= list.indexOf(end)) {
            for (int i = start; i <= finish; i++) {
                subList.add(list.get(i));
            }
        } else {
            for (int i = finish; i >= start; i--) {
                subList.add(list.get(i));
            }
        }

        return subList;
    }

    public static List<Integer> getSideWayIndexes(List<String> list, List<String> middle) {
        List<Integer> indices = new ArrayList<>();
        for (String m : middle) {
            int index = list.indexOf(m);
            if (index!= -1) {
                indices.add(index);
            }
        }
        if (indices.isEmpty()) {
            return indices;
        }
        indices.sort(Integer::compareTo);
        return indices;
    }

    public static List<List<String>> getSubSectionList(List<String> list, List<String> middle) {
        List<List<String>> result = new ArrayList<>();
        List<Integer> indices = getSideWayIndexes(list, middle);
        middle.clear();

        int startIndex = 0;
        for (Integer i : indices) {
            List<String> subList;
            int endIndex = i;
            if (startIndex >= endIndex) {
                // System.out.println("startIndex >= endIndex");
            }
            subList = list.subList(startIndex, endIndex + 1);
            result.add(subList);
            startIndex = endIndex;
        }
        if (startIndex < list.size()-1) {
            List<String> subList = list.subList(startIndex, list.size());
            if (!subList.isEmpty()) {
                result.add(subList);
            }
        }
        return result;
    }

    // 判断三个点是否在一条直线上的方法
    public static boolean arePointsCollinear(int x1, int y1, int x2, int y2, int x3, int y3) {
        return (x2 - x1) * (y3 - y1) == (x3 - x1) * (y2 - y1);
    }

    // 将毫秒级的时间戳转换为人类可读的时间格式
    public static String convertTime(long timestamp) {
        // 将毫秒级时间戳转换为Instant对象
        Instant instant = Instant.ofEpochMilli(timestamp);

        // 将Instant对象转换为LocalDateTime对象，指定时区为系统默认时区
        LocalDateTime localDateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());

        // 定义时间格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        // 格式化时间
        return localDateTime.format(formatter);
    }

    public static void main(String[] args) {
        LinkedList<String> list = new LinkedList<>();
        list.add("A");
        list.add("B");
        list.add("C");
        list.add("D");
        list.add("E");
        list.add("F");
        list.add("G");
        list.add("H");
        list.add("I");
        list.add("J");

        List<String> middle = new ArrayList<>();
        middle.add("C");
        middle.add("F");
        middle.add("I");
        List<List<String>> result = getSubSectionList(list, middle);
        for (List<String> subList : result) {
            System.out.println(subList);
        }

    }

}
