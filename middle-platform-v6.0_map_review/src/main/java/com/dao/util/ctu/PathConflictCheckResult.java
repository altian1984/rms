package com.dao.util.ctu;

import java.util.ArrayList;
import java.util.List;

/**
 * 路径冲突检查结果
 * @author Jie.Tan
 * @date 2025/7/11 18:02
 */
public class PathConflictCheckResult {

    private boolean isConflict; // 是否有冲突, true 有冲突，false 无冲突
    private int conflictCost = 0; // 冲突成本

    private List<String> conflictDetails = new ArrayList<>(); // 冲突详情

    public PathConflictCheckResult(boolean isConflict, int conflictCost) {

    }

    public PathConflictCheckResult() {
        this.isConflict = false;
        this.conflictCost = 0;
    }

    public boolean isConflict() {
        return isConflict;
    }

    public int getConflictCost() {
        return conflictCost;
    }

    public void setConflictCost(int conflictCost) {
        this.conflictCost = conflictCost;
    }

    public void setConflict(boolean conflict) {
        isConflict = conflict;
    }

    public List<String> getConflictDetails() {
        return conflictDetails;
    }

    public void setConflictDetails(List<String> conflictDetails) {
        this.conflictDetails = conflictDetails;
    }
}
