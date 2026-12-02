package com.dao.mapc.pymap;

import java.util.Arrays;

/**
 * 匈牙利算法类
 * @author Jie.Tan
 * @date 2025/3/11 17:40
 */
class HungarianAlgorithm3 {

    private static final int UNASSIGNED = -1;

    // 自定义类来表示增广路径
    static class AugmentingPath {
        int length;
        int[] pathRow;
        int[] pathCol;

        AugmentingPath(int length, int[] pathRow, int[] pathCol) {
            this.length = length;
            this.pathRow = pathRow;
            this.pathCol = pathCol;
        }
    }

    /**
     * 解决二分图的最小权匹配问题
     * @param costMatrix 代价矩阵，costMatrix[i][j] 表示第 i 个任务分配给第 j 个工人的代价
     * @return 一个数组，数组的索引表示任务编号，数组的值表示分配给该任务的工人编号
     */
    public static int[] solve(int[][] costMatrix) {
        int n = costMatrix.length;
        int m = costMatrix[0].length;

        // 步骤 1: 行归约
        for (int i = 0; i < n; i++) {
            int min = Integer.MAX_VALUE;
            for (int j = 0; j < m; j++) {
                if (costMatrix[i][j] < min) {
                    min = costMatrix[i][j];
                }
            }
            for (int j = 0; j < m; j++) {
                costMatrix[i][j] -= min;
            }
        }

        // 步骤 2: 列归约
        for (int j = 0; j < m; j++) {
            int min = Integer.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                if (costMatrix[i][j] < min) {
                    min = costMatrix[i][j];
                }
            }
            for (int i = 0; i < n; i++) {
                costMatrix[i][j] -= min;
            }
        }

        // 步骤 3: 标记独立零元素
        boolean[] rowCover = new boolean[n];
        boolean[] colCover = new boolean[m];
        int[][] starMatrix = new int[n][m];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                if (costMatrix[i][j] == 0 && !rowCover[i] && !colCover[j]) {
                    starMatrix[i][j] = 1;
                    rowCover[i] = true;
                    colCover[j] = true;
                }
            }
        }
        clearCovers(rowCover, colCover);

        // 步骤 4: 尝试找到完整的匹配
        while (true) {
            AugmentingPath path = findAugmentingPath(costMatrix, starMatrix, rowCover, colCover);
            if (path != null) {
                augmentPath(starMatrix, path);
                clearCovers(rowCover, colCover);
            } else {
                break;
            }
        }

        // 步骤 5: 提取匹配结果
        int[] assignment = new int[n];
        Arrays.fill(assignment, UNASSIGNED);
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < m; j++) {
                if (starMatrix[i][j] == 1) {
                    assignment[i] = j;
                    break;
                }
            }
        }
        return assignment;
    }

    /**
     * 清除行和列的覆盖标记
     * @param rowCover 行覆盖标记数组
     * @param colCover 列覆盖标记数组
     */
    private static void clearCovers(boolean[] rowCover, boolean[] colCover) {
        Arrays.fill(rowCover, false);
        Arrays.fill(colCover, false);
    }

    /**
     * 寻找增广路径
     * @param costMatrix 代价矩阵
     * @param starMatrix 标记矩阵
     * @param rowCover 行覆盖标记数组
     * @param colCover 列覆盖标记数组
     * @return 增广路径对象，如果没有找到则返回 null
     */
    private static AugmentingPath findAugmentingPath(int[][] costMatrix, int[][] starMatrix, boolean[] rowCover, boolean[] colCover) {
        int n = costMatrix.length;
        int m = costMatrix[0].length;
        int[] pathRow = new int[n + m];
        int[] pathCol = new int[n + m];
        int pathLen = 0;

        while (true) {
            int zeroRow = -1;
            int zeroCol = -1;
            for (int i = 0; i < n; i++) {
                if (!rowCover[i]) {
                    for (int j = 0; j < m; j++) {
                        if (!colCover[j] && costMatrix[i][j] == 0) {
                            zeroRow = i;
                            zeroCol = j;
                            break;
                        }
                    }
                    if (zeroRow != -1) {
                        break;
                    }
                }
            }

            if (zeroRow == -1) {
                int minVal = Integer.MAX_VALUE;
                for (int i = 0; i < n; i++) {
                    if (!rowCover[i]) {
                        for (int j = 0; j < m; j++) {
                            if (!colCover[j] && costMatrix[i][j] < minVal) {
                                minVal = costMatrix[i][j];
                            }
                        }
                    }
                }
                for (int i = 0; i < n; i++) {
                    if (!rowCover[i]) {
                        for (int j = 0; j < m; j++) {
                            costMatrix[i][j] -= minVal;
                        }
                    }
                }
                for (int j = 0; j < m; j++) {
                    if (colCover[j]) {
                        for (int i = 0; i < n; i++) {
                            costMatrix[i][j] += minVal;
                        }
                    }
                }
                continue;
            }

            rowCover[zeroRow] = true;
            int starCol = -1;
            for (int j = 0; j < m; j++) {
                if (starMatrix[zeroRow][j] == 1) {
                    starCol = j;
                    break;
                }
            }

            if (starCol == -1) {
                pathRow[pathLen] = zeroRow;
                pathCol[pathLen] = zeroCol;
                return new AugmentingPath(pathLen + 1, pathRow, pathCol);
            } else {
                pathRow[pathLen] = zeroRow;
                pathCol[pathLen] = zeroCol;
                pathLen++;
                pathRow[pathLen] = zeroRow;
                pathCol[pathLen] = starCol;
                pathLen++;
                colCover[starCol] = false;
            }
        }
    }

    /**
     * 增广路径操作，更新标记矩阵
     * @param starMatrix 标记矩阵
     * @param path 增广路径对象
     */
    private static void augmentPath(int[][] starMatrix, AugmentingPath path) {
        int pathLen = path.length;
        int[] pathRow = path.pathRow;
        int[] pathCol = path.pathCol;

        for (int i = 0; i < pathLen; i += 2) {
            starMatrix[pathRow[i]][pathCol[i]] = 1;
            if (i + 1 < pathLen) {
                starMatrix[pathRow[i + 1]][pathCol[i + 1]] = 0;
            }
        }
    }
}


