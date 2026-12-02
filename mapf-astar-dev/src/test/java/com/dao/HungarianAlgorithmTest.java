package com.dao;

import com.dao.mapc.pymap.HungarianAlgorithm;


/**
 * @author Jie.Tan
 * @date 2025/3/12 16:49
 */
public class HungarianAlgorithmTest {


    public void testHungarianAlgorithm() {
        double[][] costMatrix = {
                {1, 2, 3},
                {4, 5, 6},
                {7, 8, 9}
        };

        HungarianAlgorithm algorithm = new HungarianAlgorithm(costMatrix);
        int[] result = algorithm.execute();

        assert(result!=null);
        assert(result.length == costMatrix.length);
    }


    public void testIrregularCostMatrix() {
        double[][] irregularCostMatrix = {
                {1, 2},
                {3, 4, 5}
        };

        try {
            // 尝试创建 HungarianAlgorithm 实例
            new HungarianAlgorithm(irregularCostMatrix);
            // 如果没有抛出异常，手动抛出 AssertionError 来表示测试失败
            throw new AssertionError("Expected an IllegalArgumentException to be thrown");
        } catch (IllegalArgumentException e) {
            // 捕获到 IllegalArgumentException 异常，测试通过
            // 这里可以添加更多的断言来验证异常信息等
        }
    }


    public void testInfiniteCost() {
        double[][] costMatrixWithInfinite = {
                {1, Double.POSITIVE_INFINITY},
                {3, 4}
        };

        try {
            // 尝试创建 HungarianAlgorithm 实例
            new HungarianAlgorithm(costMatrixWithInfinite);
            // 如果没有抛出异常，手动抛出 AssertionError 来表示测试失败
            throw new AssertionError("Expected an IllegalArgumentException to be thrown");
        } catch (IllegalArgumentException e) {
            // 捕获到 IllegalArgumentException 异常，测试通过
            // 这里可以添加更多的断言来验证异常信息等
        }

    }


    public void testNaNCost() {
        double[][] costMatrixWithNaN = {
                {1, Double.NaN},
                {3, 4}
        };

        try {
            // 尝试创建 HungarianAlgorithm 实例
            new HungarianAlgorithm(costMatrixWithNaN);
            // 如果没有抛出异常，手动抛出 AssertionError 来表示测试失败
            throw new AssertionError("Expected an IllegalArgumentException to be thrown");
        } catch (IllegalArgumentException e) {
            // 捕获到 IllegalArgumentException 异常，测试通过
            // 这里可以添加更多的断言来验证异常信息等
        }

    }

    public static void main(String[] args) {
        HungarianAlgorithmTest test = new HungarianAlgorithmTest();
        test.testHungarianAlgorithm();
        test.testIrregularCostMatrix();
        test.testInfiniteCost();
        test.testNaNCost();
    }
}
