package com.dao.util;

/**
 * @author Jie.Tan
 * @date 2023/6/19 9:53 AM
 */
public class BitUtil {

    /**
     * & 预算
     * @param source
     * @param param
     * @return
     */
    public static int andOperation(int source, int param) {
        int res = source & param;
        return res;
    }

    /**
     * 右移
     * @param source
     * @param num
     * @return
     */
    public static int moveRightOperation(int source, int num) {
        int res = source >> num;
        return res;
    }

    /**
     * 先做 & 运算， 在做右移
     * @param source
     * @param param
     * @param num
     * @return
     */
    public static int andOperationAndMoveRightOperation(int source, int param, int num) {
        int res = source & param;
        res = res >> num;
        return res;
    }

}
