package com.dao.mapc.util;

import java.util.*;

/**
 * @author Mireille
 * @date 2025 09
 */
public class PermutationUtil {

    public static <T> List<List<T>> permute(List<T> list) {
        List<List<T>> result = new ArrayList<>();
        backtrack(result, new ArrayList<>(), list, new boolean[list.size()]);
        return result;
    }

    private static <T> void backtrack(List<List<T>> result, List<T> temp, List<T> list, boolean[] used) {
        if (temp.size() == list.size()) {
            result.add(new ArrayList<>(temp));
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            if (used[i]) continue;
            used[i] = true;
            temp.add(list.get(i));
            backtrack(result, temp, list, used);
            temp.remove(temp.size() - 1);
            used[i] = false;
        }
    }

    public static void main(String[] args) {
        List<Integer> input = Arrays.asList(1, 2, 3);
        List<List<Integer>> result = permute(input);
        System.out.println("全排列: " + result);

        Collections.shuffle(result);
        System.out.println("打乱后的全排列: " + result);


    }

}
