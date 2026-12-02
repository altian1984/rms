package com.dao.mapc.util;

import java.util.*;

/**
 * @author Jie.Tan
 * @date 2025/1/21 13:48
 */
public class ListMerger {

    public static <T> LinkedList<T> mergeLists(List<T> list1, List<T> list2) {
        // 用于存储合并结果
        LinkedList<T> mergedList = new LinkedList<>();
        // 用于跟踪已添加的元素，确保去重
        Set<T> seen = new HashSet<>();

        // 添加第一个列表的元素
        for (T item : list1) {
            if (seen.add(item)) { // 如果成功添加到集合，说明未重复
                mergedList.add(item);
            }
        }

        // 添加第二个列表的元素
        for (T item : list2) {
            if (seen.add(item)) { // 如果成功添加到集合，说明未重复
                mergedList.add(item);
            }
        }

        return mergedList;
    }

    public static <T> LinkedList<T> mergeLists(List<T> list1, List<T> list2, boolean isList1First) {
        // 用于存储合并结果
        LinkedList<T> mergedList = new LinkedList<>();
        // 用于跟踪已添加的元素，确保去重
        Set<T> seen = new HashSet<>();

        // 根据顺序先处理第一个列表
        List<T> firstList = isList1First ? list1 : list2;
        List<T> secondList = isList1First ? list2 : list1;

        // 添加第一个列表的元素
        for (T item : firstList) {
            if (seen.add(item)) { // 如果成功添加到集合，说明未重复
                mergedList.add(item);
            }
        }

        // 添加第二个列表的元素
        for (T item : secondList) {
            if (seen.add(item)) { // 如果成功添加到集合，说明未重复
                mergedList.add(item);
            }
        }

        return mergedList;
    }

    public static <T> String checkOverlapOrder(List<T> list1, List<T> list2) {
        int overlapStart1 = -1;
        int overlapStart2 = -1;

        // 找到第一个相同元素的位置
        for (int i = 0; i < list1.size(); i++) {
            T item = list1.get(i);
            if (list2.contains(item)) {
                overlapStart1 = i;
                overlapStart2 = list2.indexOf(item);
                break;
            }
        }

        // 如果没有重叠部分
        if (overlapStart1 == -1 || overlapStart2 == -1) {
            return "No overlap";
        }

        // 判断重叠部分是在前部分还是后部分
        if (overlapStart1 == 0 && overlapStart2 == 0) {
            return "Overlap at the beginning";
        } else if (overlapStart1 == list1.size() - (list2.size() - overlapStart2)) {
            return "Overlap at the end";
        } else {
            return "Overlap in the middle or irregular overlap";
        }
    }


    public static void main(String[] args) {
        // 示例数据
        List<String> list1 = Arrays.asList("c", "d", "e", "f");
        List<String> list2 = Arrays.asList("h", "g", "f");

        List<String> mergedList = new LinkedList<>();

        boolean contains2First = list1.contains(list2.get(0));
        boolean contains2Last = list1.contains(list2.get(list2.size() - 1));

        if (contains2First) { // 包含2的第一个元素
            boolean contain1First = list2.contains(list1.get(0)); // 2也包含1的第一个
            if (contain1First) {
                Collections.reverse(list2);
                mergedList = mergeLists(list1, list2, false);
            } else {
                mergedList = mergeLists(list1, list2, true);
            }
        }
        else if (contains2Last) { // 包含2的最后一个
            boolean contain1Last = list2.contains(list1.get(list1.size() - 1)); // 2也包含1的第一个
            if (contain1Last) {
                Collections.reverse(list2);
                mergedList = mergeLists(list1, list2, true);
            } else {
                mergedList = mergeLists(list1, list2, false);
            }

        } else {
            System.out.println("does not merge");
        }
        // 输出结果
        System.out.println("Merged List: " + mergedList);
    }

}
